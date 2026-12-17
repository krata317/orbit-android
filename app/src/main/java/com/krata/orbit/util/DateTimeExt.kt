package com.krata.orbit.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Formatters are created per call so a locale change is picked up without restarting the app.
private val shortDate: DateTimeFormatter
    get() = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
private val dayMonth: DateTimeFormatter
    get() = DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault())
private val timeOfDay: DateTimeFormatter
    get() = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
private val monthYear: DateTimeFormatter
    get() = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

fun LocalDate.formatShortDate(): String = format(shortDate)

fun LocalDate.formatDayMonth(): String = format(dayMonth)

fun YearMonth.formatMonthYear(): String = format(monthYear)

fun LocalDateTime.formatTime(): String = format(timeOfDay)

/** `Today`, `Tomorrow`, `Yesterday`, otherwise `12 Mar`. */
fun LocalDate.formatRelative(today: LocalDate = LocalDate.now()): String = when (this) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.minusDays(1) -> "Yesterday"
    else -> formatShortDate()
}

/** Three-letter weekday label (`Mon`, `Tue`, ...) for compact day pickers and strips. */
fun DayOfWeek.shortLabel(): String = name.take(1) + name.drop(1).lowercase().take(2)

/** Readable duration label for cards and details: `45m`, `1h`, `1h 30m`. */
fun formatDurationLabel(minutes: Int): String = when {
    minutes < 60 -> "${minutes}m"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

/**
 * Compact label for duration chips, where space is tight: `15m`, `30m`, `1h`, `90m`, `2h`.
 * Minutes that are not a whole number of hours stay in minutes so each preset reads differently.
 */
fun formatDurationChip(minutes: Int): String =
    if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60}h" else "${minutes}m"

/** Epoch millis rendered as `Today · 9:41 AM`, `Yesterday · 4:05 PM`, or `12 Mar · 9:41 AM`. */
fun formatTimestampRelative(millis: Long, today: LocalDate = LocalDate.now()): String {
    val dateTime = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
    return "${dateTime.toLocalDate().formatRelative(today)} · ${dateTime.formatTime()}"
}
