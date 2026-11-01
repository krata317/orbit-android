package com.krata.orbit.domain

import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.HabitFrequency
import java.time.LocalDate
import java.time.YearMonth

/**
 * Schedule and streak maths for habits.
 *
 * A habit is "scheduled" on certain days depending on its frequency. A streak counts how many
 * consecutive scheduled days were completed, walking backwards from today. Today itself is never
 * counted as a broken streak — if a habit is due today but not yet done, the streak reported is the
 * one carried over from the previous scheduled day.
 */
object HabitSchedule {

    /** How far back streak calculation will look. Two years of daily completions. */
    private const val MAX_LOOKBACK_DAYS = 730L

    fun isScheduled(habit: Habit, date: LocalDate): Boolean {
        if (date.isBefore(habit.createdAt)) return false
        return when (habit.frequency) {
            HabitFrequency.DAILY -> true
            HabitFrequency.WEEKLY -> {
                val target = habit.weekday.takeIf { it in 1..7 } ?: habit.createdAt.dayOfWeek.value
                date.dayOfWeek.value == target
            }
            HabitFrequency.MONTHLY -> {
                val days = habit.monthDays.ifEmpty { listOf(habit.createdAt.dayOfMonth) }
                val effective = days.map { minOf(it, YearMonth.from(date).lengthOfMonth()) }.toSet()
                date.dayOfMonth in effective
            }
        }
    }

    /** The most recent scheduled date on or before [date]. */
    private fun lastScheduledOnOrBefore(habit: Habit, date: LocalDate): LocalDate? {
        var cursor = date
        var guard = 0
        while (guard <= MAX_LOOKBACK_DAYS.toInt()) {
            if (isScheduled(habit, cursor)) return cursor
            cursor = cursor.minusDays(1)
            guard++
        }
        return null
    }

    /**
     * Consecutive completed scheduled days, counting backwards from the latest scheduled day that
     * has already passed (today included only when it is complete).
     */
    fun currentStreak(habit: Habit, today: LocalDate): Int {
        var cursor = lastScheduledOnOrBefore(habit, today) ?: return 0

        // A habit that is due today but not yet ticked keeps yesterday's streak alive.
        if (cursor == today && !habit.isCompletedOn(cursor)) {
            cursor = previousScheduled(habit, cursor) ?: return 0
        }

        var streak = 0
        var guard = 0
        while (guard <= MAX_LOOKBACK_DAYS.toInt()) {
            if (!habit.isCompletedOn(cursor)) break
            streak++
            cursor = previousScheduled(habit, cursor) ?: break
            guard++
        }
        return streak
    }

    private fun previousScheduled(habit: Habit, date: LocalDate): LocalDate? {
        var cursor = date.minusDays(1)
        var guard = 0
        while (guard <= MAX_LOOKBACK_DAYS.toInt()) {
            if (isScheduled(habit, cursor)) return cursor
            cursor = cursor.minusDays(1)
            guard++
        }
        return null
    }

    /** Number of scheduled days inside the trailing [days] window that were completed. */
    fun consistency(habit: Habit, today: LocalDate, days: Long = 30L): Float {
        var scheduled = 0
        var completed = 0
        for (offset in 0 until days) {
            val date = today.minusDays(offset)
            if (!isScheduled(habit, date)) continue
            scheduled++
            if (habit.isCompletedOn(date)) completed++
        }
        return if (scheduled == 0) 0f else completed.toFloat() / scheduled.toFloat()
    }

    /** Longest run of consecutive scheduled completions in the habit's full history. */
    fun bestStreak(habit: Habit): Int {
        val completed = habit.completedDates.filter { isScheduled(habit, it) }.sorted()
        if (completed.isEmpty()) return 0
        var best = 1
        var run = 1
        for (index in 1 until completed.size) {
            val previous = completed[index - 1]
            val current = completed[index]
            run = if (previousScheduled(habit, current) == previous) run + 1 else 1
            if (run > best) best = run
        }
        return best
    }

    /**
     * For each milestone in [milestones] that the habit has ever reached, the date the streak first
     * hit that number. Walking the history once keeps this consistent with [bestStreak]: a milestone
     * exists exactly when some run reached it.
     */
    fun milestoneDates(habit: Habit, milestones: List<Int>): Map<Int, LocalDate> {
        val completed = habit.completedDates.filter { isScheduled(habit, it) }.sorted()
        if (completed.isEmpty()) return emptyMap()

        val reached = LinkedHashMap<Int, LocalDate>()
        var run = 0
        var previous: LocalDate? = null
        for (date in completed) {
            run = if (previous != null && previousScheduled(habit, date) == previous) run + 1 else 1
            milestones.firstOrNull { it == run }?.let { reached.putIfAbsent(it, date) }
            previous = date
        }
        return reached
    }

    fun describe(habit: Habit): String = when (habit.frequency) {
        HabitFrequency.DAILY -> "Every day"
        HabitFrequency.WEEKLY -> {
            val target = habit.weekday.takeIf { it in 1..7 } ?: habit.createdAt.dayOfWeek.value
            "Every ${targetDayName(target)}"
        }
        HabitFrequency.MONTHLY -> {
            val days = habit.monthDays.filter { it in 1..31 }.distinct().sorted()
            if (days.isEmpty()) "Every month" else "Monthly on ${days.joinToString(", ")}"
        }
    }

    private fun targetDayName(isoWeekday: Int): String =
        java.time.DayOfWeek.of(isoWeekday).name.lowercase().replaceFirstChar { it.uppercase() }
}
