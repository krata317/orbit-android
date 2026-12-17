package com.krata.orbit.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.krata.orbit.MainActivity
import com.krata.orbit.R

/** Notification channels owned by Orbit V2. */
object OrbitChannels {
    const val TASKS = "orbit_tasks"
    const val EVENTS = "orbit_events"

    fun createAll(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            NotificationChannel(TASKS, "Daily task reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A single nudge each day listing how many tasks are still open."
                setShowBadge(true)
            },
            NotificationChannel(EVENTS, "Event reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alerts a few minutes before an event in Orbit starts."
                setShowBadge(true)
            }
        )
        manager.createNotificationChannels(channels)
    }
}

object OrbitNotifications {

    const val EXTRA_TAB = "extra_tab"
    const val EXTRA_OPEN_NOTE_EDITOR = "extra_open_note_editor"
    const val TAB_HOME = "home"
    const val TAB_NOTES = "notes"
    const val TAB_EVENTS = "events"
    const val TAB_HABITS = "habits"
    const val TAB_BUDGET = "budget"

    private const val TASK_NOTIFICATION_ID = 1001
    private const val EVENT_NOTIFICATION_ID_BASE = 2000

    fun showTaskReminder(context: Context, openTasks: Int) {
        if (openTasks <= 0) return
        val body = if (openTasks == 1) {
            "1 task is still open today."
        } else {
            "$openTasks tasks are still open today."
        }
        notify(
            context = context,
            id = TASK_NOTIFICATION_ID,
            channel = OrbitChannels.TASKS,
            title = "Your Orbit check-in",
            body = body,
            tab = TAB_HOME
        )
    }

    fun showEventReminder(context: Context, eventId: Long, title: String, minutesBefore: Int) {
        val lead = when {
            minutesBefore <= 0 -> "starting now"
            minutesBefore == 1 -> "in 1 minute"
            minutesBefore < 60 -> "in $minutesBefore minutes"
            minutesBefore % 60 == 0 -> "in ${minutesBefore / 60}h"
            else -> "in ${minutesBefore / 60}h ${minutesBefore % 60}m"
        }
        notify(
            context = context,
            id = EVENT_NOTIFICATION_ID_BASE + (eventId % 100_000).toInt(),
            channel = OrbitChannels.EVENTS,
            title = title,
            body = "Starts $lead.",
            tab = TAB_EVENTS
        )
    }

    private fun notify(
        context: Context,
        id: Int,
        channel: String,
        title: String,
        body: String,
        tab: String
    ) {
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TAB, tab)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_orbit)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            try {
                NotificationManagerCompat.from(context).notify(id, notification)
            } catch (_: SecurityException) {
                // POST_NOTIFICATIONS revoked between the check and the call — nothing to do.
            }
        }
    }
}
