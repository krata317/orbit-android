package com.krata.orbit.domain

import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.Recurrence
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.YearMonth

/**
 * Recurrence maths for events. Everything is expressed in the device's local time zone because
 * Orbit stores wall-clock times — that keeps "every Monday at 09:00" stable across DST changes.
 */
object RecurrenceEngine {

    /** Maximum series advances performed in one pass, protecting against pathological data. */
    private const val MAX_ADVANCES = 5_000

    /**
     * Returns the occurrence strictly after [from] for the given rule, preserving the time of day.
     */
    fun next(
        from: LocalDateTime,
        recurrence: Recurrence,
        weekday: Int,
        monthDays: List<Int>
    ): LocalDateTime = when (recurrence) {
        Recurrence.NONE -> from.plusDays(1)

        Recurrence.DAILY -> from.plusDays(1)

        Recurrence.WEEKLY -> {
            val target = weekday.takeIf { it in 1..7 } ?: from.dayOfWeek.value
            var delta = (target - from.dayOfWeek.value + 7) % 7
            if (delta == 0) delta = 7
            from.plusDays(delta.toLong())
        }

        Recurrence.MONTHLY -> {
            val days = monthDays.filter { it in 1..31 }.distinct().sorted()
            if (days.isEmpty()) {
                from.plusMonths(1)
            } else {
                nextMonthly(from, days)
            }
        }
    }

    private fun nextMonthly(from: LocalDateTime, days: List<Int>): LocalDateTime {
        val startMonth = YearMonth.from(from)
        for (offset in 0..2) {
            val month = startMonth.plusMonths(offset.toLong())
            for (day in days) {
                val effective = minOf(day, month.lengthOfMonth())
                val candidate = LocalDateTime.of(month.year, month.monthValue, effective, from.hour, from.minute)
                if (candidate.isAfter(from)) return candidate
            }
        }
        return from.plusMonths(1)
    }

    /**
     * Advances [current] until the occurrence is still relevant at [now]. An occurrence stays
     * "current" until it has finished, so an event in progress does not jump to its next slot.
     */
    fun advanceToNow(event: Event, now: LocalDateTime): LocalDateTime {
        if (event.recurrence == Recurrence.NONE) return event.occurrence
        val duration = event.durationMinutes.coerceAtLeast(0).toLong()
        var next = event.occurrence
        var guard = 0
        while (!next.plusMinutes(duration).isAfter(now) && guard < MAX_ADVANCES) {
            next = next(next, event.recurrence, event.weekday, event.monthDays)
            guard++
        }
        return next
    }

    /** The occurrence that follows the event's current one. */
    fun following(event: Event): LocalDateTime =
        next(event.occurrence, event.recurrence, event.weekday, event.monthDays)

    /**
     * RFC 5545 rule for the Google Calendar insert intent. `null` for one-off events.
     * The start date is supplied by the calendar provider, so no `DTSTART` is required here.
     */
    fun rrule(recurrence: Recurrence, weekday: Int, monthDays: List<Int>, start: LocalDateTime): String? =
        when (recurrence) {
            Recurrence.NONE -> null
            Recurrence.DAILY -> "FREQ=DAILY"
            Recurrence.WEEKLY -> {
                val target = weekday.takeIf { it in 1..7 } ?: start.dayOfWeek.value
                "FREQ=WEEKLY;BYDAY=${byDay(target)}"
            }
            Recurrence.MONTHLY -> {
                val days = monthDays.filter { it in 1..31 }.distinct().sorted()
                    .ifEmpty { listOf(start.dayOfMonth) }
                "FREQ=MONTHLY;BYMONTHDAY=${days.joinToString(",")}"
            }
        }

    fun byDay(isoWeekday: Int): String = when (isoWeekday) {
        DayOfWeek.MONDAY.value -> "MO"
        DayOfWeek.TUESDAY.value -> "TU"
        DayOfWeek.WEDNESDAY.value -> "WE"
        DayOfWeek.THURSDAY.value -> "TH"
        DayOfWeek.FRIDAY.value -> "FR"
        DayOfWeek.SATURDAY.value -> "SA"
        else -> "SU"
    }

    /** Short human summary used on cards and in the detail sheet. */
    fun describe(event: Event): String = when (event.recurrence) {
        Recurrence.NONE -> "One-time"
        Recurrence.DAILY -> "Every day"
        Recurrence.WEEKLY -> {
            val target = event.weekday.takeIf { it in 1..7 } ?: event.seriesStart.dayOfWeek.value
            "Every ${DayOfWeek.of(target).name.lowercase().replaceFirstChar { it.uppercase() }}"
        }
        Recurrence.MONTHLY -> {
            val days = event.monthDays.filter { it in 1..31 }.distinct().sorted()
            if (days.isEmpty()) "Every month"
            else "Monthly on ${days.joinToString(", ") { ordinal(it) }}"
        }
    }

    private fun ordinal(day: Int): String {
        val suffix = when {
            day % 100 in 11..13 -> "th"
            day % 10 == 1 -> "st"
            day % 10 == 2 -> "nd"
            day % 10 == 3 -> "rd"
            else -> "th"
        }
        return "$day$suffix"
    }
}
