package com.krata.orbit.domain

import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.HabitFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitScheduleTest {

    private val today = LocalDate.of(2026, 3, 15) // Sunday

    private fun dailyHabit(completed: Set<LocalDate>) = Habit(
        id = 1L,
        name = "Read",
        frequency = HabitFrequency.DAILY,
        createdAt = LocalDate.of(2026, 1, 1),
        completedDates = completed
    )

    private fun weeklyHabit(weekday: Int, completed: Set<LocalDate>) = Habit(
        id = 2L,
        name = "Run",
        frequency = HabitFrequency.WEEKLY,
        weekday = weekday,
        createdAt = LocalDate.of(2026, 1, 1),
        completedDates = completed
    )

    @Test
    fun `daily habit is scheduled every day after creation`() {
        val habit = dailyHabit(emptySet())
        assertTrue(HabitSchedule.isScheduled(habit, today))
        assertTrue(HabitSchedule.isScheduled(habit, LocalDate.of(2026, 1, 2)))
        assertFalse(HabitSchedule.isScheduled(habit, LocalDate.of(2025, 12, 31)))
    }

    @Test
    fun `weekly habit is scheduled only on its weekday`() {
        val habit = weeklyHabit(weekday = 1, completed = emptySet()) // Monday
        assertTrue(HabitSchedule.isScheduled(habit, LocalDate.of(2026, 3, 9)))
        assertFalse(HabitSchedule.isScheduled(habit, today))
    }

    @Test
    fun `monthly habit clamps days beyond the month length`() {
        val habit = Habit(
            id = 3L,
            name = "Rent",
            frequency = HabitFrequency.MONTHLY,
            monthDays = listOf(31),
            createdAt = LocalDate.of(2026, 1, 1)
        )
        assertTrue(HabitSchedule.isScheduled(habit, LocalDate.of(2026, 2, 28)))
    }

    @Test
    fun `streak counts consecutive completed days ending today`() {
        val habit = dailyHabit(
            setOf(today, today.minusDays(1), today.minusDays(2))
        )
        assertEquals(3, HabitSchedule.currentStreak(habit, today))
    }

    @Test
    fun `streak survives a day that is not yet ticked`() {
        val habit = dailyHabit(setOf(today.minusDays(1), today.minusDays(2)))
        assertEquals(2, HabitSchedule.currentStreak(habit, today))
    }

    @Test
    fun `streak breaks on a missed day`() {
        val habit = dailyHabit(
            setOf(today, today.minusDays(1), today.minusDays(3))
        )
        assertEquals(2, HabitSchedule.currentStreak(habit, today))
    }

    @Test
    fun `weekly streak counts consecutive scheduled weeks`() {
        // Sundays: 15, 8, 1 March 2026.
        val habit = weeklyHabit(
            weekday = 7,
            completed = setOf(
                LocalDate.of(2026, 3, 15),
                LocalDate.of(2026, 3, 8),
                LocalDate.of(2026, 3, 1)
            )
        )
        assertEquals(3, HabitSchedule.currentStreak(habit, today))
    }

    @Test
    fun `weekly streak ignores completions on unscheduled days`() {
        val habit = weeklyHabit(
            weekday = 7,
            completed = setOf(LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 12))
        )
        assertEquals(0, HabitSchedule.currentStreak(habit, today))
    }

    @Test
    fun `best streak finds the longest historical run`() {
        val habit = dailyHabit(
            setOf(
                today.minusDays(20), today.minusDays(19), today.minusDays(18),
                today.minusDays(17), today.minusDays(16),
                today
            )
        )
        assertEquals(5, HabitSchedule.bestStreak(habit))
    }

    @Test
    fun `consistency reports the share of scheduled days completed`() {
        val habit = dailyHabit(setOf(today, today.minusDays(1), today.minusDays(2)))
        val ratio = HabitSchedule.consistency(habit, today, days = 30)
        assertEquals(3f / 30f, ratio, 0.001f)
    }
}
