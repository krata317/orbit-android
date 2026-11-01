package com.krata.orbit.data.repository

import com.krata.orbit.data.local.dao.HabitDao
import com.krata.orbit.data.local.entity.HabitCompletionEntity
import com.krata.orbit.data.local.entity.HabitMilestoneEntity
import com.krata.orbit.data.local.toEntity
import com.krata.orbit.data.local.toModel
import com.krata.orbit.data.model.HABIT_MILESTONES
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.HabitMilestone
import com.krata.orbit.data.model.MilestoneCelebration
import com.krata.orbit.domain.HabitSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class HabitRepository(
    private val dao: HabitDao,
    private val notifier: DataChangeNotifier = DataChangeNotifier.NoOp
) {

    fun observeHabits(): Flow<List<Habit>> =
        combine(dao.observeHabits(), dao.observeCompletions()) { habits, completions ->
            val byHabit = completions.groupBy { it.habitId }
            habits.map { entity ->
                val dates = byHabit[entity.id]
                    .orEmpty()
                    .mapTo(mutableSetOf()) { LocalDate.ofEpochDay(it.dateEpochDay) }
                entity.toModel(dates)
            }
        }

    suspend fun find(id: Long): Habit? {
        val entity = dao.findById(id) ?: return null
        val dates = dao.completionsFor(id).mapTo(mutableSetOf()) { LocalDate.ofEpochDay(it.dateEpochDay) }
        return entity.toModel(dates)
    }

    /**
     * Milestones for one habit. Existing installs created before milestones existed are back-filled
     * from their completion history on first read, so achievement dates are accurate rather than
     * starting from zero.
     */
    fun observeMilestones(habitId: Long): Flow<List<HabitMilestone>> = flow {
        find(habitId)?.let { backfillMilestones(it) }
        emitAll(
            dao.observeMilestones(habitId).map { rows ->
                rows.map { HabitMilestone(days = it.days, achievedOn = LocalDate.ofEpochDay(it.achievedOnEpochDay)) }
            }
        )
    }

    suspend fun add(habit: Habit): Long {
        require(habit.name.isNotBlank()) { "Habit name must not be blank" }
        val id = dao.insert(habit.toEntity(existingId = 0L))
        notifier.onDataChanged()
        return id
    }

    suspend fun update(habit: Habit) {
        require(habit.name.isNotBlank()) { "Habit name must not be blank" }
        dao.update(habit.toEntity())
        notifier.onDataChanged()
    }

    /**
     * Ticks or un-ticks [date]. The all-time best streak is recalculated from full history so it
     * stays correct even when the user edits older days.
     *
     * Returns a [MilestoneCelebration] when this action unlocked a milestone that had not been
     * recorded before. Returning it (instead of emitting an event) keeps the decision in one place
     * and makes it impossible to celebrate the same threshold twice.
     */
    suspend fun setCompleted(habit: Habit, date: LocalDate, completed: Boolean): MilestoneCelebration? {
        val epochDay = date.toEpochDay()
        if (completed) {
            dao.insertCompletion(HabitCompletionEntity(habit.id, epochDay))
        } else {
            dao.deleteCompletion(habit.id, epochDay)
        }

        val allDates = dao.completionsFor(habit.id)
            .mapTo(mutableSetOf()) { LocalDate.ofEpochDay(it.dateEpochDay) }
        val updated = habit.copy(completedDates = allDates)

        val best = HabitSchedule.bestStreak(updated)
        if (best > habit.bestStreak) {
            dao.setBestStreak(habit.id, best)
        }

        val celebration = recordNewMilestones(updated, completedOn = if (completed) date else null)
        notifier.onDataChanged()
        return celebration
    }

    suspend fun toggle(habit: Habit, date: LocalDate): MilestoneCelebration? =
        setCompleted(habit, date, !habit.isCompletedOn(date))

    suspend fun delete(habit: Habit) {
        dao.delete(habit.toEntity())
        notifier.onDataChanged()
    }

    /** Bulk deletion; completions and milestone rows are removed by the foreign-key cascade. */
    suspend fun deleteMany(ids: Collection<Long>): Int {
        if (ids.isEmpty()) return 0
        val removed = dao.deleteByIds(ids.toList())
        if (removed > 0) notifier.onDataChanged()
        return removed
    }

    /**
     * Inserts any milestone the history proves was reached but which has no row yet, and returns a
     * celebration for the highest one achieved on [completedOn] (null when nothing new happened).
     */
    private suspend fun recordNewMilestones(habit: Habit, completedOn: LocalDate?): MilestoneCelebration? {
        val recorded = dao.milestonesFor(habit.id).mapTo(mutableSetOf()) { it.days }
        val computed = HabitSchedule.milestoneDates(habit, HABIT_MILESTONES)
        val newlyReached = computed.filterKeys { it !in recorded }
        if (newlyReached.isEmpty()) return null

        dao.insertMilestones(
            newlyReached.map { (days, achievedOn) ->
                HabitMilestoneEntity(habit.id, days, achievedOn.toEpochDay())
            }
        )

        if (completedOn == null) return null
        val achievedNow = newlyReached.filterValues { it == completedOn }.keys.maxOrNull() ?: return null
        return MilestoneCelebration(habitId = habit.id, habitName = habit.name, days = achievedNow)
    }

    /** Silent back-fill used when reading milestones; never notifies listeners. */
    private suspend fun backfillMilestones(habit: Habit) {
        val recorded = dao.milestonesFor(habit.id).mapTo(mutableSetOf()) { it.days }
        val computed = HabitSchedule.milestoneDates(habit, HABIT_MILESTONES)
        val missing = computed.filterKeys { it !in recorded }
        if (missing.isEmpty()) return
        dao.insertMilestones(
            missing.map { (days, achievedOn) -> HabitMilestoneEntity(habit.id, days, achievedOn.toEpochDay()) }
        )
    }
}
