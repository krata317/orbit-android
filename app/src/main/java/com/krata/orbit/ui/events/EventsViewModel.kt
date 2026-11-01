package com.krata.orbit.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.Event
import com.krata.orbit.util.todayFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class EventFilter { UPCOMING, PAST }

data class EventsUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val upcoming: List<Event> = emptyList(),
    val past: List<Event> = emptyList(),
    val filter: EventFilter = EventFilter.UPCOMING
) {
    val visible: List<Event> get() = if (filter == EventFilter.UPCOMING) upcoming else past
    val totalUpcoming: Int get() = upcoming.size
}

class EventsViewModel(private val container: AppContainer) : ViewModel() {

    private val filter = MutableStateFlow(EventFilter.UPCOMING)

    val uiState: StateFlow<EventsUiState> = combine(
        container.eventRepository.observeEvents(),
        filter,
        todayFlow()
    ) { events, selectedFilter, today ->
        val startOfToday = today.atStartOfDay()
        val upcoming = events
            .filter { !it.isCompleted && !it.occurrence.isBefore(startOfToday) }
            .sortedBy { it.occurrence }
        val past = events
            .filter { it.isCompleted || it.occurrence.isBefore(startOfToday) }
            .sortedByDescending { it.occurrence }
        EventsUiState(
            isLoading = false,
            today = today,
            upcoming = upcoming,
            past = past,
            filter = selectedFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EventsUiState()
    )

    fun setFilter(value: EventFilter) {
        filter.value = value
    }

    fun add(event: Event) = viewModelScope.launch {
        container.eventRepository.add(event)
    }

    fun update(event: Event) = viewModelScope.launch {
        container.eventRepository.update(event)
    }

    fun complete(event: Event) = viewModelScope.launch {
        container.eventRepository.completeOccurrence(event)
    }

    fun reopen(event: Event) = viewModelScope.launch {
        container.eventRepository.reopen(event)
    }

    fun delete(event: Event) = viewModelScope.launch {
        container.eventRepository.delete(event)
    }

    fun deleteEvents(ids: Collection<Long>, onResult: (Int) -> Unit = {}) = viewModelScope.launch {
        onResult(container.eventRepository.deleteMany(ids))
    }
}
