package com.krata.orbit.integrations

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.krata.orbit.data.model.Event
import com.krata.orbit.domain.RecurrenceEngine
import java.time.ZoneId
import java.util.TimeZone

/**
 * Hands an event to whichever calendar app the user has installed through the standard
 * `ACTION_INSERT` contract.
 *
 * This deliberately requests **no calendar permission**: the calendar provider owns the write and
 * the user reviews and confirms the entry inside their own calendar app. Recurrence is passed as an
 * RFC 5545 `RRULE`, and the time zone is sent explicitly so wall-clock times survive travel.
 */
object CalendarIntegration {

    sealed interface Result {
        data object Opened : Result
        data object NoCalendarApp : Result
        data class Failed(val message: String) : Result
    }

    fun buildInsertIntent(event: Event): Intent {
        val zone = ZoneId.systemDefault()
        val begin = event.occurrence.atZone(zone).toInstant().toEpochMilli()
        val end = event.occurrence
            .plusMinutes(event.durationMinutes.toLong().coerceAtLeast(1))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val description = buildString {
            if (event.notes.isNotBlank()) append(event.notes.trim())
            if (event.isRecurring) {
                if (isNotEmpty()) append("\n\n")
                append("Repeats: ${RecurrenceEngine.describe(event)}")
            }
            if (isNotEmpty()) append("\n\n")
            append("Added from Orbit")
        }

        return Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, event.title)
            .putExtra(CalendarContract.Events.DESCRIPTION, description)
            .putExtra(CalendarContract.Events.EVENT_LOCATION, "")
            .putExtra(CalendarContract.Events.ALL_DAY, false)
            .putExtra(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
            .apply {
                RecurrenceEngine
                    .rrule(event.recurrence, event.weekday, event.monthDays, event.occurrence)
                    ?.let { putExtra(CalendarContract.Events.RRULE, it) }
            }
    }

    fun addToCalendar(context: Context, event: Event): Result {
        val intent = buildInsertIntent(event)
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            Result.Opened
        } catch (_: ActivityNotFoundException) {
            Result.NoCalendarApp
        } catch (error: SecurityException) {
            Result.Failed(error.message ?: "Calendar app refused the request")
        } catch (error: Exception) {
            Result.Failed(error.message ?: "Could not open the calendar app")
        }
    }
}
