package com.krata.orbit.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Owns every alarm Orbit schedules. Alarms are the right primitive here (rather than WorkManager)
 * because reminders must land at a specific wall-clock time even when the device is dozing.
 *
 * Exact alarms are used when the platform allows it and degrade to inexact alarms otherwise, so the
 * app keeps working when the user has not granted the exact-alarm capability.
 */
object ReminderScheduler {

    const val ACTION_TASK_REMINDER = "com.krata.orbit.action.TASK_REMINDER"
    const val ACTION_EVENT_REMINDER = "com.krata.orbit.action.EVENT_REMINDER"

    const val EXTRA_EVENT_ID = "extra_event_id"
    const val EXTRA_EVENT_TITLE = "extra_event_title"
    const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"

    private const val TASK_REQUEST_CODE = 1001
    private const val EVENT_REQUEST_BASE = 2000

    private const val PREFS = "orbit_alarms"
    private const val KEY_SCHEDULED_EVENT_IDS = "scheduled_event_ids"

    // ── Daily task reminder ───────────────────────────────────────────────────

    fun scheduleDailyTaskReminder(context: Context, hour: Int, minute: Int) {
        val triggerAt = nextOccurrenceOf(LocalTime.of(hour, minute))
        val pending = taskPendingIntent(context)
        setAlarm(context, triggerAt, pending, exact = true)
    }

    fun cancelDailyTaskReminder(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            TASK_REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_TASK_REMINDER),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pending?.let(manager::cancel)
    }

    // ── Event reminders ───────────────────────────────────────────────────────

    fun scheduleEventReminder(
        context: Context,
        eventId: Long,
        title: String,
        occurrence: LocalDateTime,
        leadMinutes: Int
    ) {
        val triggerAt = occurrence
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli() - leadMinutes.coerceAtLeast(0) * 60_000L
        if (triggerAt <= System.currentTimeMillis()) return

        val pending = eventPendingIntent(context, eventId, title, leadMinutes)
        setAlarm(context, triggerAt, pending, exact = true)
        rememberScheduled(context, eventId)
    }

    /**
     * Cancels reminders for events that are no longer upcoming. [keepIds] is the authoritative set
     * of events that should still have an alarm.
     */
    fun pruneEventReminders(context: Context, keepIds: Set<Long>) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val previouslyScheduled = scheduledIds(context)
        (previouslyScheduled - keepIds).forEach { staleId ->
            val pending = PendingIntent.getBroadcast(
                context,
                EVENT_REQUEST_BASE + (staleId % 100_000).toInt(),
                Intent(context, ReminderReceiver::class.java).setAction(ACTION_EVENT_REMINDER),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            pending?.let(manager::cancel)
        }
        writeScheduled(context, keepIds)
    }

    fun forgetEventReminder(context: Context, eventId: Long) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            EVENT_REQUEST_BASE + (eventId % 100_000).toInt(),
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_EVENT_REMINDER),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pending?.let(manager::cancel)
        writeScheduled(context, scheduledIds(context) - eventId)
    }

    fun cancelAll(context: Context) {
        cancelDailyTaskReminder(context)
        pruneEventReminders(context, emptySet())
    }

    // ── Internals ─────────────────────────────────────────────────────────────

    private fun taskPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            TASK_REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION_TASK_REMINDER),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun eventPendingIntent(
        context: Context,
        eventId: Long,
        title: String,
        leadMinutes: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_EVENT_REMINDER)
            .putExtra(EXTRA_EVENT_ID, eventId)
            .putExtra(EXTRA_EVENT_TITLE, title)
            .putExtra(EXTRA_LEAD_MINUTES, leadMinutes)
        return PendingIntent.getBroadcast(
            context,
            EVENT_REQUEST_BASE + (eventId % 100_000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setAlarm(context: Context, triggerAtMillis: Long, pending: PendingIntent, exact: Boolean) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        try {
            if (exact && exactAllowed) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    private fun nextOccurrenceOf(time: LocalTime): Long {
        val now = LocalDateTime.now()
        var candidate = LocalDateTime.of(LocalDate.now(), time)
        if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
        return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun scheduledIds(context: Context): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_SCHEDULED_EVENT_IDS, emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            .orEmpty()

    private fun rememberScheduled(context: Context, eventId: Long) {
        writeScheduled(context, scheduledIds(context) + eventId)
    }

    private fun writeScheduled(context: Context, ids: Set<Long>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putStringSet(KEY_SCHEDULED_EVENT_IDS, ids.map { it.toString() }.toSet())
        }
    }
}
