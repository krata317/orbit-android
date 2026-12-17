package com.krata.orbit

import android.content.Context
import com.krata.orbit.data.local.OrbitDatabase
import com.krata.orbit.data.repository.BudgetRepository
import com.krata.orbit.data.repository.DataChangeNotifier
import com.krata.orbit.data.repository.EventRepository
import com.krata.orbit.data.repository.HabitRepository
import com.krata.orbit.data.repository.NoteRepository
import com.krata.orbit.data.repository.PreferencesRepository
import com.krata.orbit.data.repository.TaskRepository
import com.krata.orbit.notifications.OrbitChannels
import com.krata.orbit.notifications.ReminderCoordinator
import com.krata.orbit.notifications.ReminderScheduler
import com.krata.orbit.widgets.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manual dependency container. Orbit has a small, fixed object graph, so a hand-written container is
 * clearer and cheaper than a DI framework while still keeping construction in one place.
 */
class AppContainer(private val context: Context) {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database = OrbitDatabase.get(context)

    private val widgetRefreshRequests = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val notifier = DataChangeNotifier { requestWidgetRefresh() }

    val taskRepository = TaskRepository(database.taskDao(), notifier)
    val eventRepository = EventRepository(database.eventDao(), notifier)
    val habitRepository = HabitRepository(database.habitDao(), notifier)
    val budgetRepository = BudgetRepository(database.budgetDao(), notifier)
    val noteRepository = NoteRepository(database.noteDao())
    val preferences = PreferencesRepository(context)

    val reminders = ReminderCoordinator(context, eventRepository, preferences, appScope)

    fun requestWidgetRefresh() {
        widgetRefreshRequests.tryEmit(Unit)
    }

    fun start() {
        OrbitChannels.createAll(context)

        appScope.launch {
            @OptIn(FlowPreview::class)
            widgetRefreshRequests.debounce(250).collect { WidgetUpdater.renderAll(context) }
        }

        appScope.launch {
            budgetRepository.ensureDefaults()
            eventRepository.catchUp()
            noteRepository.purgeExpired()
            requestWidgetRefresh()
        }

        reminders.start()
    }

    /** Wipes every row and preference, then restores first-run defaults. */
    suspend fun resetAll() = withContext(Dispatchers.IO) {
        ReminderScheduler.cancelAll(context)
        database.clearAllTables()
        preferences.clear()
        budgetRepository.ensureDefaults()
        requestWidgetRefresh()
    }
}
