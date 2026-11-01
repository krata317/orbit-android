package com.krata.orbit.ui.home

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
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.MoneyFormat
import com.krata.orbit.data.model.MilestoneCelebration
import com.krata.orbit.data.model.Task
import com.krata.orbit.integrations.CalendarIntegration
import com.krata.orbit.ui.components.CircularCheck
import com.krata.orbit.ui.components.ConfirmDialog
import com.krata.orbit.ui.components.EmptyState
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitScaffold
import com.krata.orbit.ui.components.ProgressBar
import com.krata.orbit.ui.components.ProgressRing
import com.krata.orbit.ui.components.ScreenHeader
import com.krata.orbit.ui.components.SectionLabel
import com.krata.orbit.ui.components.SelectModeButton
import com.krata.orbit.ui.components.SelectionIndicator
import com.krata.orbit.ui.components.SelectionTopBar
import com.krata.orbit.ui.components.Tag
import com.krata.orbit.ui.components.asPercentLabel
import com.krata.orbit.ui.navigation.NavigationBarContentPadding
import com.krata.orbit.ui.navigation.OrbitTab
import com.krata.orbit.ui.habits.MilestoneCelebrationOverlay
import com.krata.orbit.ui.sheets.EventSheet
import com.krata.orbit.ui.sheets.ExpenseSheet
import com.krata.orbit.ui.sheets.HabitSheet
import com.krata.orbit.ui.sheets.TaskSheet
import com.krata.orbit.ui.theme.orbitPalette
import com.krata.orbit.util.formatDayMonth
import com.krata.orbit.util.formatRelative
import com.krata.orbit.util.formatTime
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

private sealed interface HomeSheet {
    data object NewTask : HomeSheet
    data object NewHabit : HomeSheet
    data object NewEvent : HomeSheet
    data object NewExpense : HomeSheet
    data class EditTask(val task: Task) : HomeSheet
}

@Composable
fun HomeScreen(
    container: AppContainer,
    username: String,
    onOpenTab: (OrbitTab) -> Unit
) {
    val viewModel: HomeViewModel = viewModel { HomeViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val palette = MaterialTheme.orbitPalette
    val context = LocalContext.current

    var sheet by remember { mutableStateOf<HomeSheet?>(null) }
    var showCompleted by remember { mutableStateOf(false) }
    var celebration by remember { mutableStateOf<MilestoneCelebration?>(null) }
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Task?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.celebrations.collect { celebration = it }
    }

    val allTaskIds = remember(state.openTasks, state.completedToday) {
        (state.openTasks + state.completedToday).map { it.id }.toSet()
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
                        totalCount = allTaskIds.size,
                        allSelected = allTaskIds.isNotEmpty() && selectedIds.size == allTaskIds.size,
                        onClose = {
                            selecting = false
                            selectedIds = emptySet()
                        },
                        onToggleSelectAll = {
                            selectedIds = if (selectedIds.size == allTaskIds.size) emptySet() else allTaskIds
                        },
                        onDelete = { confirmBulkDelete = true }
                    )
                } else {
                    ScreenHeader(
                        title = greeting(username),
                        subtitle = "${state.today.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}, " +
                            state.today.formatDayMonth()
                    )
                }
            }

            if (!selecting) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        TodayCard(state = state)
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickAction(Icons.Outlined.TaskAlt, "Task", { sheet = HomeSheet.NewTask }, Modifier.weight(1f))
                        QuickAction(Icons.Outlined.LocalFireDepartment, "Habit", { sheet = HomeSheet.NewHabit }, Modifier.weight(1f))
                        QuickAction(Icons.Outlined.Event, "Event", { sheet = HomeSheet.NewEvent }, Modifier.weight(1f))
                        QuickAction(Icons.Outlined.Payments, "Expense", { sheet = HomeSheet.NewExpense }, Modifier.weight(1f))
                    }
                }
            }

            // ── Tasks ─────────────────────────────────────────────────────────
            if (!selecting) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TASKS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (state.totalTasks > 0) {
                            SelectModeButton(onClick = { selecting = true })
                        }
                        OrbitIconButton(
                            icon = Icons.Outlined.Add,
                            contentDescription = "Add task",
                            onClick = { sheet = HomeSheet.NewTask }
                        )
                    }
                }
            }

            if (state.totalTasks == 0) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.TaskAlt,
                        title = "A clean slate",
                        message = "Add a task for today.",
                        actionLabel = "Add task",
                        onAction = { sheet = HomeSheet.NewTask }
                    )
                }
            } else {
                items(state.openTasks, key = { "open-${it.id}" }) { task ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        if (selecting) {
                            SelectableTaskRow(
                                task = task,
                                today = state.today,
                                selected = task.id in selectedIds,
                                onToggle = {
                                    selectedIds = if (task.id in selectedIds) selectedIds - task.id
                                    else selectedIds + task.id
                                }
                            )
                        } else {
                            TaskRow(
                                task = task,
                                today = state.today,
                                onToggle = { viewModel.toggleTask(task) },
                                onClick = { sheet = HomeSheet.EditTask(task) }
                            )
                        }
                    }
                }

                if (state.completedToday.isNotEmpty()) {
                    if (!selecting) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showCompleted = !showCompleted }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Completed today (${state.completedToday.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (showCompleted) Icons.Outlined.ExpandLess
                                    else Icons.Outlined.ExpandMore,
                                    contentDescription = if (showCompleted) "Hide completed" else "Show completed",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    if (showCompleted || selecting) {
                        items(state.completedToday, key = { "done-${it.id}" }) { task ->
                            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                                if (selecting) {
                                    SelectableTaskRow(
                                        task = task,
                                        today = state.today,
                                        selected = task.id in selectedIds,
                                        onToggle = {
                                            selectedIds = if (task.id in selectedIds) selectedIds - task.id
                                            else selectedIds + task.id
                                        }
                                    )
                                } else {
                                    TaskRow(
                                        task = task,
                                        today = state.today,
                                        onToggle = { viewModel.toggleTask(task) },
                                        onClick = { sheet = HomeSheet.EditTask(task) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── Habits ────────────────────────────────────────────────────────
            if (!selecting && state.habitsToday.isNotEmpty()) {
                item { SectionLabel("Habits today") }
                item {
                    OrbitCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            state.habitsToday.take(4).forEach { habitState ->
                                HabitRow(
                                    state = habitState,
                                    onToggle = { viewModel.toggleHabit(habitState.habit, state.today) }
                                )
                            }
                            if (state.habitsToday.size > 4) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenTab(OrbitTab.Habits) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "See all ${state.habitsToday.size} habits",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── Events ────────────────────────────────────────────────────────
            if (!selecting && state.upcomingEvents.isNotEmpty()) {
                item { SectionLabel("Coming up") }
                items(state.upcomingEvents, key = { "event-${it.id}" }) { event ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        UpcomingEventRow(
                            event = event,
                            today = state.today,
                            onAddToCalendar = {
                                when (CalendarIntegration.addToCalendar(context, event)) {
                                    CalendarIntegration.Result.Opened -> Unit
                                    CalendarIntegration.Result.NoCalendarApp -> scope.launch {
                                        snackbarHostState.showSnackbar("No calendar app found on this device")
                                    }
                                    is CalendarIntegration.Result.Failed -> scope.launch {
                                        snackbarHostState.showSnackbar("Could not open the calendar app")
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // ── Budget ────────────────────────────────────────────────────────
            if (!selecting) {
                item { SectionLabel("This month") }
                item {
                    OrbitCard(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        onClick = { onOpenTab(OrbitTab.Budget) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Spent",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${MoneyFormat.format(state.monthSpent)} of ${MoneyFormat.format(state.monthBudget)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            val progress = if (state.monthBudget.minor <= 0) 0f
                            else (state.monthSpent.major / state.monthBudget.major).toFloat().coerceIn(0f, 1f)
                            ProgressBar(
                                progress = progress,
                                color = if (state.monthSpent > state.monthBudget) palette.danger
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    when (val current = sheet) {
        HomeSheet.NewTask -> TaskSheet(
            existing = null,
            onDismiss = { sheet = null },
            onSubmit = { task ->
                viewModel.addTask(task)
                sheet = null
                scope.launch { snackbarHostState.showSnackbar("Task added") }
            }
        )
        is HomeSheet.EditTask -> TaskSheet(
            existing = current.task,
            onDismiss = { sheet = null },
            onSubmit = { task ->
                viewModel.updateTask(task)
                sheet = null
                scope.launch { snackbarHostState.showSnackbar("Task updated") }
            },
            onDelete = {
                pendingDelete = current.task
                sheet = null
            }
        )
        HomeSheet.NewHabit -> HabitSheet(
            existing = null,
            onDismiss = { sheet = null },
            onSubmit = { habit ->
                viewModel.addHabit(habit)
                sheet = null
                scope.launch { snackbarHostState.showSnackbar("Habit added") }
            }
        )
        HomeSheet.NewEvent -> EventSheet(
            existing = null,
            onDismiss = { sheet = null },
            onSubmit = { event ->
                viewModel.addEvent(event)
                sheet = null
                scope.launch { snackbarHostState.showSnackbar("Event added") }
            }
        )
        HomeSheet.NewExpense -> ExpenseSheet(
            existing = null,
            categories = state.categories,
            onDismiss = { sheet = null },
            onSubmit = { expense ->
                viewModel.addExpense(expense)
                sheet = null
                scope.launch { snackbarHostState.showSnackbar("Expense added") }
            }
        )
        null -> Unit
    }

    MilestoneCelebrationOverlay(
        celebration = celebration,
        onDismiss = { celebration = null }
    )

    pendingDelete?.let { task ->
        ConfirmDialog(
            title = "Delete task?",
            message = "\"${task.title}\" will be permanently removed.",
            confirmLabel = "Delete",
            onConfirm = {
                pendingDelete = null
                viewModel.deleteTask(task)
                scope.launch { snackbarHostState.showSnackbar("Task deleted") }
            },
            onDismiss = { pendingDelete = null }
        )
    }

    if (confirmBulkDelete) {
        val count = selectedIds.size
        ConfirmDialog(
            title = if (count == 1) "Delete 1 task?" else "Delete $count tasks?",
            message = "The selected tasks will be permanently removed.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmBulkDelete = false
                val ids = selectedIds
                selectedIds = emptySet()
                selecting = false
                viewModel.deleteTasks(ids) { removed ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (removed == 1) "1 task deleted" else "$removed tasks deleted"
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
private fun TodayCard(state: HomeUiState) {
    val palette = MaterialTheme.orbitPalette
    OrbitCard {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressRing(
                progress = state.progress,
                modifier = Modifier.size(76.dp),
                strokeWidth = 7f,
                color = if (state.isAllClear) palette.success else MaterialTheme.colorScheme.primary,
                label = state.progress.asPercentLabel()
            )
            Spacer(Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        state.totalTasks == 0 -> "Nothing planned yet"
                        state.isAllClear -> "Everything done"
                        else -> "${state.doneTasks} of ${state.totalTasks} tasks done"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                val detail = when {
                    state.overdueTasks > 0 -> "${state.overdueTasks} overdue"
                    state.habitsTotal > 0 -> "${state.habitsDone}/${state.habitsTotal} habits checked in"
                    state.totalTasks == 0 -> "Add a task to start your day"
                    state.isAllClear -> "Everything checked off for today"
                    else -> "Keep going, you are close"
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.overdueTasks > 0) {
                    Spacer(Modifier.height(8.dp))
                    Tag(
                        text = "Needs attention",
                        container = palette.urgentSurface,
                        content = palette.danger
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TaskRow(
    task: Task,
    today: LocalDate,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val palette = MaterialTheme.orbitPalette
    OrbitCard(onClick = onClick) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularCheck(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                contentDescription = "Complete ${task.title}"
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = when {
                    task.isOverdue(today) -> "Overdue · ${task.dueDate?.formatRelative(today)}"
                    task.isUrgent -> "Urgent"
                    task.notes.isNotBlank() -> task.notes
                    else -> null
                }
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.isOverdue(today)) palette.danger
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (task.isUrgent && !task.isCompleted) {
                Tag(text = "Urgent", container = palette.urgentSurface, content = palette.danger)
            }
        }
    }
}

@Composable
private fun SelectableTaskRow(
    task: Task,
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
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = when {
                    task.isOverdue(today) -> "Overdue · ${task.dueDate?.formatRelative(today)}"
                    task.isUrgent -> "Urgent"
                    task.notes.isNotBlank() -> task.notes
                    else -> null
                }
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.isOverdue(today)) palette.danger
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitRow(state: HabitCardState, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularCheck(
            checked = state.completedToday,
            onCheckedChange = { onToggle() },
            contentDescription = "Check in ${state.habit.name}"
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.habit.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (state.streak > 0) {
                Text(
                    text = "${state.streak} day streak",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun UpcomingEventRow(
    event: Event,
    today: LocalDate,
    onAddToCalendar: () -> Unit
) {
    OrbitCard {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${event.occurrence.toLocalDate().formatRelative(today)} · ${event.occurrence.formatTime()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OrbitIconButton(
                icon = Icons.Outlined.CalendarMonth,
                contentDescription = "Add ${event.title} to calendar",
                onClick = onAddToCalendar,
                filled = false
            )
        }
    }
}

private fun greeting(username: String): String {
    val name = username.trim().ifBlank { "there" }
    return when (LocalTime.now().hour) {
        in 5..11 -> "Good morning, $name"
        in 12..16 -> "Good afternoon, $name"
        in 17..21 -> "Good evening, $name"
        else -> "Hello, $name"
    }
}
