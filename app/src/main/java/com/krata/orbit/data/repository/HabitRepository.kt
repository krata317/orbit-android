package com.krata.orbit.data.repository

import com.krata.orbit.data.local.dao.HabitDao
import com.krata.orbit.data.local.entity.HabitCompletionEntity
import com.krata.orbit.data.local.toEntity
import com.krata.orbit.data.local.toModel
import com.krata.orbit.data.model.Habit
import com.krata.orbit.domain.HabitSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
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
     */
    suspend fun setCompleted(habit: Habit, date: LocalDate, completed: Boolean) {
        val epochDay = date.toEpochDay()
        if (completed) {
            dao.insertCompletion(HabitCompletionEntity(habit.id, epochDay))
        } else {
            dao.deleteCompletion(habit.id, epochDay)
        }

        val allDates = dao.completionsFor(habit.id)
            .mapTo(mutableSetOf()) { LocalDate.ofEpochDay(it.dateEpochDay) }
        val best = HabitSchedule.bestStreak(habit.copy(completedDates = allDates))
        if (best > habit.bestStreak) {
            dao.setBestStreak(habit.id, best)
        }
        notifier.onDataChanged()
    }

    suspend fun toggle(habit: Habit, date: LocalDate) =
        setCompleted(habit, date, !habit.isCompletedOn(date))

    suspend fun delete(habit: Habit) {
        dao.delete(habit.toEntity())
        notifier.onDataChanged()
    }
}
