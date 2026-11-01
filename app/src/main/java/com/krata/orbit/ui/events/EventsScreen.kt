package com.krata.orbit.ui.events

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.Event
import com.krata.orbit.domain.RecurrenceEngine
import com.krata.orbit.integrations.CalendarIntegration
import com.krata.orbit.ui.components.CircularCheck
import com.krata.orbit.ui.components.ConfirmDialog
import com.krata.orbit.ui.components.EmptyState
import com.krata.orbit.ui.components.OrbitBottomSheet
import com.krata.orbit.ui.components.OrbitButton
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitOutlinedButton
import com.krata.orbit.ui.components.OrbitScaffold
import com.krata.orbit.ui.components.OptionChip
import com.krata.orbit.ui.components.ScreenHeader
import com.krata.orbit.ui.components.SelectModeButton
import com.krata.orbit.ui.components.SelectionIndicator
import com.krata.orbit.ui.components.SelectionTopBar
import com.krata.orbit.ui.components.Tag
import com.krata.orbit.ui.navigation.NavigationBarContentPadding
import com.krata.orbit.ui.sheets.EventSheet
import com.krata.orbit.ui.theme.orbitPalette
import com.krata.orbit.util.formatDayMonth
import com.krata.orbit.util.formatRelative
import com.krata.orbit.util.formatTime
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun EventsScreen(container: AppContainer) {
    val viewModel: EventsViewModel = viewModel { EventsViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val palette = MaterialTheme.orbitPalette

    var editing by remember { mutableStateOf<Event?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Event?>(null) }
    var deleting by remember { mutableStateOf<Event?>(null) }
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmBulkDelete by remember { mutableStateOf(false) }

    fun addToCalendar(event: Event) {
        when (val result = CalendarIntegration.addToCalendar(context, event)) {
            CalendarIntegration.Result.Opened ->
                scope.launch { snackbarHostState.showSnackbar("Opening calendar…") }
            CalendarIntegration.Result.NoCalendarApp ->
                scope.launch { snackbarHostState.showSnackbar("No calendar app found on this device") }
            is CalendarIntegration.Result.Failed ->
                scope.launch { snackbarHostState.showSnackbar(result.message) }
        }
    }

    OrbitScaffold(snackbarHostState = snackbarHostState) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = NavigationBarContentPadding)
        ) {
            item {
                if (selecting) {
                    SelectionTopBar(
                        selectedCount = selectedIds.size,
                        totalCount = state.visible.size,
                        allSelected = state.visible.isNotEmpty() && selectedIds.size == state.visible.size,
                        onClose = {
                            selecting = false
                            selectedIds = emptySet()
                        },
                        onToggleSelectAll = {
                            val all = state.visible.map { it.id }.toSet()
                            selectedIds = if (selectedIds.size == all.size) emptySet() else all
                        },
                        onDelete = { confirmBulkDelete = true }
                    )
                } else {
                    ScreenHeader(
                        title = "Events",
                        subtitle = when {
                            state.totalUpcoming == 0 -> "Nothing scheduled"
                            state.totalUpcoming == 1 -> "1 upcoming"
                            else -> "${state.totalUpcoming} upcoming"
                        },
                        trailing = {
                            if (state.visible.isNotEmpty()) {
                                SelectModeButton(onClick = { selecting = true })
                            }
                            OrbitIconButton(
                                icon = Icons.Outlined.Add,
                                contentDescription = "Add event",
                                onClick = { showCreate = true }
                            )
                        }
                    )
                }
            }

            if (!selecting) {
                item {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OptionChip(
                            label = "Upcoming",
                            selected = state.filter == EventFilter.UPCOMING,
                            onClick = { viewModel.setFilter(EventFilter.UPCOMING) }
                        )
                        OptionChip(
                            label = "Past",
                            selected = state.filter == EventFilter.PAST,
                            onClick = { viewModel.setFilter(EventFilter.PAST) }
                        )
                    }
                }
            }

            if (state.visible.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.EventBusy,
                        title = if (state.filter == EventFilter.UPCOMING) "No upcoming events" else "Nothing in the past",
                        message = if (state.filter == EventFilter.UPCOMING) {
                            "Add an event to see it here."
                        } else {
                            "Completed and past events appear here."
                        },
                        actionLabel = if (state.filter == EventFilter.UPCOMING) "Add event" else null,
                        onAction = if (state.filter == EventFilter.UPCOMING) {
                            { showCreate = true }
                        } else null
                    )
                }
            } else {
                state.visible.groupBy { it.occurrence.toLocalDate() }.forEach { (date, events) ->
                    item(key = "header-$date") {
                        DateGroupHeader(date = date, today = state.today, count = events.size)
                    }
                    items(events, key = { "event-${it.id}" }) { event ->
                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                            if (selecting) {
                                SelectableEventRow(
                                    event = event,
                                    today = state.today,
                                    selected = event.id in selectedIds,
                                    onToggle = {
                                        selectedIds = if (event.id in selectedIds) selectedIds - event.id
                                        else selectedIds + event.id
                                    }
                                )
                            } else {
                                EventCard(
                                    event = event,
                                    today = state.today,
                                    onToggle = {
                                        if (event.isCompleted) viewModel.reopen(event)
                                        else viewModel.complete(event)
                                    },
                                    onCalendar = { addToCalendar(event) },
                                    onClick = { detail = event }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showCreate) {
        EventSheet(
            existing = null,
            onDismiss = { showCreate = false },
            onSubmit = { event ->
                viewModel.add(event)
                showCreate = false
                scope.launch { snackbarHostState.showSnackbar("Event added") }
            }
        )
    }

    editing?.let { event ->
        EventSheet(
            existing = event,
            onDismiss = { editing = null },
            onSubmit = { updated ->
                viewModel.update(updated)
                editing = null
                scope.launch { snackbarHostState.showSnackbar("Event updated") }
            }
        )
    }

    detail?.let { event ->
        EventDetailSheet(
            event = event,
            onDismiss = { detail = null },
            onAddToCalendar = {
                detail = null
                addToCalendar(event)
            },
            onEdit = {
                detail = null
                editing = event
            },
            onDelete = {
                detail = null
                deleting = event
            },
            onToggleComplete = {
                detail = null
                if (event.isCompleted) viewModel.reopen(event) else viewModel.complete(event)
            }
        )
    }

    deleting?.let { event ->
        ConfirmDialog(
            title = "Delete event?",
            message = "\"${event.title}\" will be removed from Orbit. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.delete(event)
                deleting = null
                scope.launch { snackbarHostState.showSnackbar("Event deleted") }
            },
            onDismiss = { deleting = null }
        )
    }

    if (confirmBulkDelete) {
        val count = selectedIds.size
        ConfirmDialog(
            title = if (count == 1) "Delete 1 event?" else "Delete $count events?",
            message = "The selected events and their reminders will be permanently removed.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmBulkDelete = false
                val ids = selectedIds
                selectedIds = emptySet()
                selecting = false
                viewModel.deleteEvents(ids) { removed ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (removed == 1) "1 event deleted" else "$removed events deleted"
                        )
                    }
                }
            },
            onDismiss = { confirmBulkDelete = false }
        )
    }
}

// ── Building blocks ───────────────────────────────────────────────────────────

@Composable
private fun DateGroupHeader(date: LocalDate, today: LocalDate, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = date.formatRelative(today),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = date.formatDayMonth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectableEventRow(
    event: Event,
    today: LocalDate,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val palette = MaterialTheme.orbitPalette
    OrbitCard(onClick = onToggle) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectionIndicator(selected = selected)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${event.occurrence.toLocalDate().formatRelative(today)} · " +
                        event.occurrence.formatTime(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (event.isRecurring) {
                Tag(text = "Repeats", container = MaterialTheme.colorScheme.surfaceContainerHigh)
            }
        }
    }
}

@Composable
private fun EventCard(
    event: Event,
    today: LocalDate,
    onToggle: () -> Unit,
    onCalendar: () -> Unit,
    onClick: () -> Unit
) {
    OrbitCard(onClick = onClick) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = event.occurrence.formatTime(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (event.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (event.isRecurring) {
                        Tag(text = RecurrenceEngine.describe(event))
                    } else {
                        Text(
                            text = if (event.durationMinutes >= 60) {
                                "${event.durationMinutes / 60}h" +
                                    if (event.durationMinutes % 60 > 0) " ${event.durationMinutes % 60}m" else ""
                            } else {
                                "${event.durationMinutes}m"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (event.notes.isNotBlank()) {
                        Text(
                            text = "· ${event.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            OrbitIconButton(
                icon = Icons.Outlined.CalendarMonth,
                contentDescription = "Add ${event.title} to Google Calendar",
                onClick = onCalendar,
                filled = false
            )
            CircularCheck(
                checked = event.isCompleted,
                onCheckedChange = { onToggle() },
                contentDescription = "Complete ${event.title}"
            )
        }
    }
}

@Composable
private fun EventDetailSheet(
    event: Event,
    onDismiss: () -> Unit,
    onAddToCalendar: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleComplete: () -> Unit
) {
    OrbitBottomSheet(
        title = event.title,
        subtitle = "${event.occurrence.toLocalDate().formatRelative()} · ${event.occurrence.formatTime()}",
        onDismiss = onDismiss,
        primaryActionLabel = "Add to calendar",
        onPrimaryAction = onAddToCalendar,
        secondaryActionLabel = "Edit",
        onSecondaryAction = onEdit
    ) {
        if (event.notes.isNotBlank()) {
            Text(
                text = event.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tag(text = RecurrenceEngine.describe(event))
            Tag(text = if (event.durationMinutes >= 60) "${event.durationMinutes / 60}h" else "${event.durationMinutes}m")
        }
        Spacer(Modifier.height(4.dp))
        OrbitOutlinedButton(
            text = if (event.isCompleted) "Mark as not done" else "Mark as done",
            onClick = onToggleComplete,
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Outlined.Schedule
        )
        OrbitOutlinedButton(
            text = "Delete event",
            onClick = onDelete,
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Outlined.Delete,
            destructive = true
        )
    }
}
