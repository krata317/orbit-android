package com.krata.orbit.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krata.orbit.OrbitApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Single receiver for every alarm Orbit schedules plus the boot/upgrade broadcasts that must
 * restore them. Work is handed to a short-lived coroutine via [goAsync] so the receiver can finish
 * its database reads without blocking the main thread.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? OrbitApp ?: return
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> app.container.reminders.resync()

                    ReminderScheduler.ACTION_TASK_REMINDER -> {
                        val open = app.container.taskRepository.openTaskCount()
                        OrbitNotifications.showTaskReminder(context, open)
                        // Re-arm for tomorrow: exact alarms are one-shot by design.
                        val settings = app.container.reminders.currentSettings()
                        if (settings.taskRemindersEnabled) {
                            ReminderScheduler.scheduleDailyTaskReminder(
                                context,
                                settings.taskReminderHour,
                                settings.taskReminderMinute
                            )
                        }
                    }

                    ReminderScheduler.ACTION_EVENT_REMINDER -> {
                        val id = intent.getLongExtra(ReminderScheduler.EXTRA_EVENT_ID, -1L)
                        val title = intent.getStringExtra(ReminderScheduler.EXTRA_EVENT_TITLE).orEmpty()
                        val lead = intent.getIntExtra(ReminderScheduler.EXTRA_LEAD_MINUTES, 0)
                        if (id >= 0 && title.isNotBlank()) {
                            OrbitNotifications.showEventReminder(context, id, title, lead)
                        }
                        if (id >= 0) ReminderScheduler.forgetEventReminder(context, id)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
