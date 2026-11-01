package com.krata.orbit.domain

import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.Recurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class RecurrenceEngineTest {

    private fun event(
        occurrence: LocalDateTime,
        recurrence: Recurrence = Recurrence.NONE,
        weekday: Int = -1,
        monthDays: List<Int> = emptyList()
    ) = Event(
        id = 1L,
        title = "Test",
        occurrence = occurrence,
        recurrence = recurrence,
        weekday = weekday,
        monthDays = monthDays,
        seriesStart = occurrence
    )

    @Test
    fun `daily recurrence advances one day and keeps the time`() {
        val start = LocalDateTime.of(2026, 3, 10, 9, 30)
        val next = RecurrenceEngine.next(start, Recurrence.DAILY, -1, emptyList())
        assertEquals(LocalDateTime.of(2026, 3, 11, 9, 30), next)
    }

    @Test
    fun `weekly recurrence lands on the requested weekday`() {
        // 2026-03-10 is a Tuesday; ask for the following Monday.
        val start = LocalDateTime.of(2026, 3, 10, 18, 0)
        val next = RecurrenceEngine.next(start, Recurrence.WEEKLY, 1, emptyList())
        assertEquals(LocalDateTime.of(2026, 3, 16, 18, 0), next)
        assertEquals(java.time.DayOfWeek.MONDAY, next.dayOfWeek)
    }

    @Test
    fun `weekly recurrence never returns the same day`() {
        val start = LocalDateTime.of(2026, 3, 9, 8, 0) // Monday
        val next = RecurrenceEngine.next(start, Recurrence.WEEKLY, 1, emptyList())
        assertEquals(LocalDateTime.of(2026, 3, 16, 8, 0), next)
    }

    @Test
    fun `monthly recurrence moves to the next listed day in the same month`() {
        val start = LocalDateTime.of(2026, 3, 5, 10, 0)
        val next = RecurrenceEngine.next(start, Recurrence.MONTHLY, -1, listOf(5, 20))
        assertEquals(LocalDateTime.of(2026, 3, 20, 10, 0), next)
    }

    @Test
    fun `monthly recurrence rolls into the next month after the last day`() {
        val start = LocalDateTime.of(2026, 3, 20, 10, 0)
        val next = RecurrenceEngine.next(start, Recurrence.MONTHLY, -1, listOf(5, 20))
        assertEquals(LocalDateTime.of(2026, 4, 5, 10, 0), next)
    }

    @Test
    fun `monthly recurrence clamps days that do not exist in short months`() {
        val start = LocalDateTime.of(2026, 1, 31, 12, 0)
        val next = RecurrenceEngine.next(start, Recurrence.MONTHLY, -1, listOf(31))
        // February 2026 has 28 days, so the 31st clamps to the 28th.
        assertEquals(LocalDateTime.of(2026, 2, 28, 12, 0), next)
    }

    @Test
    fun `advanceToNow skips every missed occurrence`() {
        val start = LocalDateTime.of(2026, 1, 1, 7, 0)
        val event = event(start, Recurrence.DAILY)
        val now = LocalDateTime.of(2026, 1, 10, 7, 30)
        val advanced = RecurrenceEngine.advanceToNow(event, now)
        // The 10th is still running at 07:30, so it stays the current occurrence.
        assertEquals(LocalDateTime.of(2026, 1, 10, 7, 0), advanced)
    }

    @Test
    fun `advanceToNow moves on once the occurrence has finished`() {
        val start = LocalDateTime.of(2026, 1, 1, 7, 0)
        val event = event(start, Recurrence.DAILY)
        val now = LocalDateTime.of(2026, 1, 10, 9, 0)
        val advanced = RecurrenceEngine.advanceToNow(event, now)
        assertEquals(LocalDateTime.of(2026, 1, 11, 7, 0), advanced)
    }

    @Test
    fun `advanceToNow leaves one-off events untouched`() {
        val start = LocalDateTime.of(2026, 1, 1, 7, 0)
        val event = event(start)
        val advanced = RecurrenceEngine.advanceToNow(event, LocalDateTime.of(2026, 6, 1, 0, 0))
        assertEquals(start, advanced)
    }

    @Test
    fun `rrule is null for one-off events`() {
        assertEquals(null, RecurrenceEngine.rrule(Recurrence.NONE, -1, emptyList(), LocalDateTime.now()))
    }

    @Test
    fun `rrule encodes weekly and monthly rules`() {
        val start = LocalDateTime.of(2026, 3, 10, 9, 0)
        assertEquals(
            "FREQ=WEEKLY;BYDAY=TU",
            RecurrenceEngine.rrule(Recurrence.WEEKLY, 2, emptyList(), start)
        )
        assertEquals(
            "FREQ=MONTHLY;BYMONTHDAY=1,15",
            RecurrenceEngine.rrule(Recurrence.MONTHLY, -1, listOf(15, 1), start)
        )
        assertEquals("FREQ=DAILY", RecurrenceEngine.rrule(Recurrence.DAILY, -1, emptyList(), start))
    }

    @Test
    fun `describe reports readable schedules`() {
        assertEquals("Every day", RecurrenceEngine.describe(event(LocalDateTime.now(), Recurrence.DAILY)))
        assertEquals(
            "Every Monday",
            RecurrenceEngine.describe(event(LocalDateTime.now(), Recurrence.WEEKLY, weekday = 1))
        )
        assertEquals(
            "Monthly on 1st, 15th",
            RecurrenceEngine.describe(
                event(LocalDateTime.now(), Recurrence.MONTHLY, monthDays = listOf(1, 15))
            )
        )
    }
}
