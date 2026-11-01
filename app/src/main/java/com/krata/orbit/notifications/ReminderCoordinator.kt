package com.krata.orbit.notifications

import android.content.Context
import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.ReminderSettings
import com.krata.orbit.data.repository.EventRepository
import com.krata.orbit.data.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Keeps the alarm table in sync with the user's events and reminder preferences. It is the single
 * place that decides which alarms should exist, so restarts, edits and deletions all converge on the
 * same state.
 */
class ReminderCoordinator(
    private val context: Context,
    private val eventRepository: EventRepository,
    private val preferences: PreferencesRepository,
    private val scope: CoroutineScope
) {

    /** Events further out than this are not worth an alarm slot. */
    private val horizon: LocalDateTime get() = LocalDateTime.now().plusDays(60)

    fun start() {
        scope.launch {
            combine(eventRepository.observeEvents(), preferences.reminders) { events, settings ->
                events to settings
            }.collectLatest { (events, settings) ->
                apply(events, settings)
            }
        }
    }

    /** Re-applies the full alarm set. Called on boot, time-zone changes and app upgrades. */
    suspend fun resync() {
        val events = eventRepository.observeEvents().first()
        val settings = preferences.reminders.first()
        apply(events, settings)
    }

    suspend fun currentSettings(): ReminderSettings = preferences.reminders.first()

    private fun apply(events: List<Event>, settings: ReminderSettings) {
        if (settings.taskRemindersEnabled) {
            ReminderScheduler.scheduleDailyTaskReminder(
                context,
                settings.taskReminderHour,
                settings.taskReminderMinute
            )
        } else {
            ReminderScheduler.cancelDailyTaskReminder(context)
        }

        if (!settings.eventRemindersEnabled) {
            ReminderScheduler.pruneEventReminders(context, emptySet())
            return
        }

        val now = LocalDateTime.now()
        val keep = mutableSetOf<Long>()
        events.asSequence()
            .filter { !it.isCompleted }
            .filter { it.occurrence.isAfter(now) && it.occurrence.isBefore(horizon) }
            .forEach { event ->
                val trigger = event.occurrence.minusMinutes(settings.eventLeadMinutes.toLong())
                if (trigger.isAfter(now)) {
                    ReminderScheduler.scheduleEventReminder(
                        context = context,
                        eventId = event.id,
                        title = event.title,
                        occurrence = event.occurrence,
                        leadMinutes = settings.eventLeadMinutes
                    )
                    keep += event.id
                }
            }
        ReminderScheduler.pruneEventReminders(context, keep)
    }
}
