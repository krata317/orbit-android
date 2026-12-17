package com.krata.orbit.ui.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.HABIT_MILESTONES
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.MilestoneCelebration
import com.krata.orbit.domain.HabitSchedule
import com.krata.orbit.ui.components.CircularCheck
import com.krata.orbit.ui.components.ConfirmDialog
import com.krata.orbit.ui.components.EmptyState
import com.krata.orbit.ui.components.KeyValueRow
import com.krata.orbit.ui.components.OrbitBottomSheet
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitOutlinedButton
import com.krata.orbit.ui.components.OrbitScaffold
import com.krata.orbit.ui.components.ProgressBar
import com.krata.orbit.ui.components.ScreenHeader
import com.krata.orbit.ui.components.SelectModeButton
import com.krata.orbit.ui.components.SelectionIndicator
import com.krata.orbit.ui.components.SelectionTopBar
import com.krata.orbit.ui.components.Tag
import com.krata.orbit.ui.components.asPercentLabel
import com.krata.orbit.ui.navigation.NavigationBarContentPadding
import com.krata.orbit.ui.sheets.HabitSheet
import com.krata.orbit.ui.theme.orbitPalette
import com.krata.orbit.util.shortLabel
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HabitsScreen(container: AppContainer, onOpenMilestones: (Long) -> Unit) {
    val viewModel: HabitsViewModel = viewModel { HabitsViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val palette = MaterialTheme.orbitPalette

    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Habit?>(null) }
    var detail by remember { mutableStateOf<Habit?>(null) }
    var deleting by remember { mutableStateOf<Habit?>(null) }
    var celebration by remember { mutableStateOf<MilestoneCelebration?>(null) }
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmBulkDelete by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.celebrations.collect { celebration = it }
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
                        totalCount = state.habits.size,
                        allSelected = state.habits.isNotEmpty() && selectedIds.size == state.habits.size,
                        onClose = {
                            selecting = false
                            selectedIds = emptySet()
                        },
                        onToggleSelectAll = {
                            val all = state.habits.map { it.habit.id }.toSet()
                            selectedIds = if (selectedIds.size == all.size) emptySet() else all
                        },
                        onAction = { confirmBulkDelete = true }
                    )
                } else {
                    ScreenHeader(
                        title = "Habits",
                        subtitle = if (state.habits.isEmpty()) null
                        else "${state.doneToday} of ${state.scheduledToday} done today",
                        trailing = {
                            if (state.habits.isNotEmpty()) {
                                SelectModeButton(onClick = { selecting = true })
                            }
                            OrbitIconButton(
                                icon = Icons.Outlined.Add,
                                contentDescription = "Add habit",
                                onClick = { showCreate = true }
                            )
                        }
                    )
                }
            }

            if (!selecting && state.habits.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        ProgressBar(
                            progress = state.todayProgress,
                            color = if (state.todayProgress >= 1f) palette.success
                            else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = state.todayProgress.asPercentLabel() + " of today's check-ins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (state.habits.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.SelfImprovement,
                        title = "No habits yet",
                        message = "Add a habit to start tracking streaks.",
                        actionLabel = "Add habit",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(state.habits, key = { "habit-${it.habit.id}" }) { row ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                        if (selecting) {
                            SelectableHabitRow(
                                row = row,
                                selected = row.habit.id in selectedIds,
                                onToggle = {
                                    selectedIds = if (row.habit.id in selectedIds) {
                                        selectedIds - row.habit.id
                                    } else {
                                        selectedIds + row.habit.id
                                    }
                                }
                            )
                        } else {
                            HabitCard(
                                row = row,
                                today = state.today,
                                onToggleToday = { viewModel.toggle(row.habit, state.today) },
                                onToggleDate = { date -> viewModel.toggle(row.habit, date) },
                                onClick = { detail = row.habit }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showCreate) {
        HabitSheet(
            existing = null,
            onDismiss = { showCreate = false },
            onSubmit = { habit ->
                viewModel.add(habit)
                showCreate = false
                scope.launch { snackbarHostState.showSnackbar("Habit added") }
            }
        )
    }

    editing?.let { habit ->
        HabitSheet(
            existing = habit,
            onDismiss = { editing = null },
            onSubmit = { updated ->
                viewModel.update(updated)
                editing = null
                scope.launch { snackbarHostState.showSnackbar("Habit updated") }
            }
        )
    }

    detail?.let { habit ->
        val row = state.habits.firstOrNull { it.habit.id == habit.id }
        HabitDetailSheet(
            habit = habit,
            row = row,
            onDismiss = { detail = null },
            onEdit = { detail = null; editing = habit },
            onDelete = { detail = null; deleting = habit },
            onOpenMilestones = { detail = null; onOpenMilestones(habit.id) }
        )
    }

    deleting?.let { habit ->
        ConfirmDialog(
            title = "Delete habit?",
            message = "\"${habit.name}\" and its completion history will be permanently removed.",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.delete(habit)
                deleting = null
                scope.launch { snackbarHostState.showSnackbar("Habit deleted") }
            },
            onDismiss = { deleting = null }
        )
    }

    MilestoneCelebrationOverlay(
        celebration = celebration,
        onDismiss = { celebration = null }
    )

    if (confirmBulkDelete) {
        val count = selectedIds.size
        ConfirmDialog(
            title = if (count == 1) "Delete 1 habit?" else "Delete $count habits?",
            message = "The selected habits, their check-in history and milestone records will be permanently removed.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmBulkDelete = false
                val ids = selectedIds
                selectedIds = emptySet()
                selecting = false
                viewModel.deleteHabits(ids) { removed ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (removed == 1) "1 habit deleted" else "$removed habits deleted"
                        )
                    }
                }
            },
            onDismiss = { confirmBulkDelete = false }
        )
    }
}

// --- Building blocks ---

@Composable
private fun SelectableHabitRow(
    row: HabitRowState,
    selected: Boolean,
    onToggle: () -> Unit
) {
    OrbitCard(onClick = onToggle) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectionIndicator(selected = selected)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.habit.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (row.streak > 0) "${row.streak} day streak" else HabitSchedule.describe(row.habit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HabitCard(
    row: HabitRowState,
    today: LocalDate,
    onToggleToday: () -> Unit,
    onToggleDate: (LocalDate) -> Unit,
    onClick: () -> Unit
) {
    val palette = MaterialTheme.orbitPalette
    OrbitCard(onClick = onClick) {
        Column(modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularCheck(
                    checked = row.completedToday,
                    onCheckedChange = { onToggleToday() },
                    contentDescription = "Check in ${row.habit.name}"
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.habit.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = HabitSchedule.describe(row.habit),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (row.streak > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${row.streak}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.week.forEach { date ->
                    WeekDot(
                        date = date,
                        scheduled = HabitSchedule.isScheduled(row.habit, date),
                        completed = row.habit.isCompletedOn(date),
                        isToday = date == today,
                        onClick = { onToggleDate(date) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekDot(
    date: LocalDate,
    scheduled: Boolean,
    completed: Boolean,
    isToday: Boolean,
    onClick: () -> Unit
) {
    val palette = MaterialTheme.orbitPalette
    val label = date.dayOfWeek.shortLabel().take(1)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(
                    when {
                        completed -> MaterialTheme.colorScheme.primary
                        scheduled -> MaterialTheme.colorScheme.surfaceContainerHigh
                        else -> androidx.compose.ui.graphics.Color.Transparent
                    }
                )
                .then(
                    if (scheduled && !completed) {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    } else Modifier
                )
                .clickable(enabled = scheduled, role = Role.Checkbox, onClick = onClick)
                .semantics {
                    contentDescription = "${date.dayOfWeek.name.lowercase()} ${if (completed) "completed" else if (scheduled) "not completed" else "not scheduled"}"
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    completed -> MaterialTheme.colorScheme.onPrimary
                    scheduled -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                }
            )
        }
        if (isToday) {
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(palette.success)
            )
        }
    }
}

@Composable
private fun HabitDetailSheet(
    habit: Habit,
    row: HabitRowState?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenMilestones: () -> Unit
) {
    val palette = MaterialTheme.orbitPalette
    val streak = row?.streak ?: 0
    val best = row?.bestStreak ?: habit.bestStreak
    val consistency = row?.consistency ?: 0f
    val unlocked = HABIT_MILESTONES.count { best >= it }

    OrbitBottomSheet(
        title = habit.name,
        subtitle = HabitSchedule.describe(habit),
        onDismiss = onDismiss,
        primaryActionLabel = "Milestones",
        onPrimaryAction = onOpenMilestones,
        secondaryActionLabel = "Edit",
        onSecondaryAction = onEdit
    ) {
        OrbitCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KeyValueRow("Current streak", "$streak day${if (streak == 1) "" else "s"}")
                KeyValueRow("Best streak", "$best day${if (best == 1) "" else "s"}")
                KeyValueRow("Last 30 days", consistency.asPercentLabel())
                ProgressBar(
                    progress = consistency,
                    color = if (consistency >= 0.8f) palette.success else MaterialTheme.colorScheme.primary
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = palette.warning,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$unlocked of ${HABIT_MILESTONES.size} milestones unlocked",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(Modifier.height(4.dp))
        OrbitOutlinedButton(
            text = "Delete habit",
            onClick = onDelete,
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Outlined.Delete,
            destructive = true
        )
    }
}
