package com.krata.orbit.ui.profile

import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.BuildConfig
import com.krata.orbit.data.model.AccentColor
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.ui.components.ChipRow
import com.krata.orbit.ui.components.ConfirmDialog
import com.krata.orbit.ui.components.OptionChip
import com.krata.orbit.ui.components.OrbitBottomSheet
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitScaffold
import com.krata.orbit.ui.components.OrbitTextField
import com.krata.orbit.ui.components.ScreenHeader
import com.krata.orbit.ui.components.SectionLabel
import com.krata.orbit.ui.components.ToggleRow
import com.krata.orbit.ui.navigation.NavigationBarContentPadding
import com.krata.orbit.ui.theme.GradientEnd
import com.krata.orbit.ui.theme.GradientMid
import com.krata.orbit.ui.theme.GradientStart
import com.krata.orbit.ui.theme.darkTone
import com.krata.orbit.ui.theme.label
import com.krata.orbit.ui.theme.lightTone
import com.krata.orbit.ui.theme.onColorFor
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(container: AppContainer, onOpenPrivacy: () -> Unit) {
    val viewModel: ProfileViewModel = viewModel { ProfileViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showNameEditor by remember { mutableStateOf(false) }
    var showTaskTimePicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearCompletedConfirm by remember { mutableStateOf(false) }

    OrbitScaffold(snackbarHostState = snackbarHostState) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = NavigationBarContentPadding)
        ) {
            item { ScreenHeader(title = "Profile") }

            // ── Identity ──────────────────────────────────────────────────────
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    OrbitCard {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(GradientStart, GradientMid, GradientEnd)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = state.username.firstOrNull()?.uppercase() ?: "O",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.username.ifBlank { "Add your name" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            OrbitIconButton(
                                icon = Icons.Outlined.Edit,
                                contentDescription = "Change name",
                                onClick = { showNameEditor = true },
                                filled = false
                            )
                        }
                    }
                }
            }

            // ── Appearance ────────────────────────────────────────────────────
            item { SectionLabel("Appearance") }
            item {
                OrbitCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Display mode",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppTheme.entries.forEach { theme ->
                                OptionChip(
                                    label = theme.name.lowercase().replaceFirstChar { it.uppercase() },
                                    selected = state.theme == theme,
                                    onClick = { viewModel.setTheme(theme) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(Modifier.height(20.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Accent colour",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        AccentPicker(
                            selected = state.accent,
                            isDark = state.theme != AppTheme.LIGHT,
                            onSelect = viewModel::setAccent
                        )
                    }
                }
            }

            // ── Reminders ─────────────────────────────────────────────────────
            item { SectionLabel("Reminders") }
            item {
                OrbitCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Daily task nudge",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        ToggleRow(
                            label = "Daily reminder",
                            description = "One notification listing how many tasks are still open",
                            checked = state.reminders.taskRemindersEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setReminders(state.reminders.copy(taskRemindersEnabled = enabled))
                            }
                        )
                        if (state.reminders.taskRemindersEnabled) {
                            SettingRow(
                                label = "Reminder time",
                                value = "%02d:%02d".format(
                                    state.reminders.taskReminderHour,
                                    state.reminders.taskReminderMinute
                                ),
                                onClick = { showTaskTimePicker = true }
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        ToggleRow(
                            label = "Event reminders",
                            description = "Alert a few minutes before an event starts",
                            checked = state.reminders.eventRemindersEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setReminders(state.reminders.copy(eventRemindersEnabled = enabled))
                            }
                        )
                        if (state.reminders.eventRemindersEnabled) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Lead time",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            ChipRow {
                                listOf(5, 10, 15, 30, 60, 120).forEach { minutes ->
                                    OptionChip(
                                        label = if (minutes < 60) "${minutes}m" else "${minutes / 60}h",
                                        selected = state.reminders.eventLeadMinutes == minutes,
                                        onClick = {
                                            viewModel.setReminders(
                                                state.reminders.copy(eventLeadMinutes = minutes)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── Data ──────────────────────────────────────────────────────────
            item { SectionLabel("Data") }
            item {
                OrbitCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Column {
                        SettingRow(
                            label = "Clear completed tasks",
                            description = "Removes tasks you have already finished",
                            icon = Icons.Outlined.DeleteSweep,
                            onClick = { showClearCompletedConfirm = true }
                        )
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        SettingRow(
                            label = "Reset app",
                            description = "Deletes all Orbit data on this device",
                            icon = Icons.Outlined.RestartAlt,
                            destructive = true,
                            onClick = { showResetConfirm = true }
                        )
                    }
                }
            }

            // ── About ─────────────────────────────────────────────────────────
            item { SectionLabel("About") }
            item {
                OrbitCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Column {
                        SettingRow(
                            label = "Privacy policy",
                            icon = Icons.Outlined.Shield,
                            onClick = onOpenPrivacy
                        )
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        SettingRow(
                            label = "Release notes",
                            value = "Orbit ${BuildConfig.VERSION_NAME}",
                            icon = Icons.Outlined.NewReleases,
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    "https://github.com/krata317/orbit-android/releases".toUri()
                                )
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showNameEditor) {
        NameSheet(
            current = state.username,
            onDismiss = { showNameEditor = false },
            onConfirm = { name ->
                viewModel.setUsername(name)
                showNameEditor = false
            }
        )
    }

    if (showTaskTimePicker) {
        TaskTimePicker(
            hour = state.reminders.taskReminderHour,
            minute = state.reminders.taskReminderMinute,
            onDismiss = { showTaskTimePicker = false },
            onConfirm = { hour, minute ->
                viewModel.setReminders(
                    state.reminders.copy(taskReminderHour = hour, taskReminderMinute = minute)
                )
                showTaskTimePicker = false
            }
        )
    }

    if (showClearCompletedConfirm) {
        ConfirmDialog(
            title = "Clear completed tasks?",
            message = "All finished tasks will be removed. Habits, events and expenses are untouched.",
            confirmLabel = "Clear",
            destructive = false,
            onConfirm = {
                showClearCompletedConfirm = false
                viewModel.clearCompletedTasks { removed ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (removed == 0) "No completed tasks to clear"
                            else "$removed completed task${if (removed == 1) "" else "s"} cleared"
                        )
                    }
                }
            },
            onDismiss = { showClearCompletedConfirm = false }
        )
    }

    if (showResetConfirm) {
        ConfirmDialog(
            title = "Reset Orbit?",
            message = "This permanently deletes every task, habit, event and expense on this device. It cannot be undone.",
            confirmLabel = "Reset everything",
            onConfirm = {
                showResetConfirm = false
                viewModel.resetApp {
                    scope.launch { snackbarHostState.showSnackbar("Orbit has been reset") }
                }
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

/**
 * Colour swatches for the accent setting. The selected swatch grows and shows a check, which keeps
 * the choice obvious without relying on colour alone.
 */
@Composable
private fun AccentPicker(
    selected: AccentColor,
    isDark: Boolean,
    onSelect: (AccentColor) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AccentColor.entries.forEach { accent ->
            val tone = if (isDark) accent.darkTone else accent.lightTone
            val isSelected = accent == selected
            val diameter by animateDpAsState(
                targetValue = if (isSelected) 38.dp else 32.dp,
                label = "accent_swatch"
            )

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.RadioButton) { onSelect(accent) }
                    .semantics {
                        contentDescription = accent.label
                        role = Role.RadioButton
                        stateDescription = if (isSelected) "Selected" else "Not selected"
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(diameter)
                        .clip(CircleShape)
                        .background(tone),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = onColorFor(tone),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    description: String? = null,
    value: String? = null,
    destructive: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (destructive) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (destructive) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NameSheet(current: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(current) }
    OrbitBottomSheet(
        title = "Your name",
        onDismiss = onDismiss,
        primaryActionLabel = "Save",
        onPrimaryAction = { onConfirm(name) },
        primaryActionEnabled = name.isNotBlank(),
        secondaryActionLabel = "Cancel",
        onSecondaryAction = onDismiss
    ) {
        OrbitTextField(
            value = name,
            onValueChange = { name = it },
            label = "Name",
            placeholder = "What should we call you?",
            imeAction = androidx.compose.ui.text.input.ImeAction.Done
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskTimePicker(
    hour: Int,
    minute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Reminder time", style = MaterialTheme.typography.titleMedium) },
        text = { TimePicker(state = state) },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { onConfirm(state.hour, state.minute) }
            ) { Text("Save") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
