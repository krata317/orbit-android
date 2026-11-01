package com.krata.orbit.ui.profile

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Widgets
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.BuildConfig
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.data.model.ReminderSettings
import com.krata.orbit.ui.components.ChipRow
import com.krata.orbit.ui.components.ConfirmDialog
import com.krata.orbit.ui.components.InfoDialog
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
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(container: AppContainer) {
    val viewModel: ProfileViewModel = viewModel { ProfileViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val appTheme = state.theme

    var showNameEditor by remember { mutableStateOf(false) }
    var showTaskTimePicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearCompletedConfirm by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<ProfileInfo?>(null) }

    OrbitScaffold(snackbarHostState = snackbarHostState) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = NavigationBarContentPadding)
        ) {
            item { ScreenHeader(title = "Profile", subtitle = "Settings and about") }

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
                                Text(
                                    text = "Local account · nothing leaves this device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    selected = appTheme == theme,
                                    onClick = {
                                        viewModel.setTheme(theme)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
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
                            label = "Remind me",
                            description = "A single notification listing how many tasks are still open",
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
                            description = "Alert before an upcoming event starts",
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
                            label = "Home screen widgets",
                            description = "Quick add, tasks and habits",
                            icon = Icons.Outlined.Widgets,
                            onClick = { infoDialog = ProfileInfo.Widgets }
                        )
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        SettingRow(
                            label = "Google Calendar",
                            description = "Export events in one tap",
                            icon = Icons.Outlined.CalendarMonth,
                            onClick = { infoDialog = ProfileInfo.Calendar }
                        )
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        SettingRow(
                            label = "Privacy",
                            description = "Offline-first, no accounts",
                            icon = Icons.Outlined.Info,
                            onClick = { infoDialog = ProfileInfo.Privacy }
                        )
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        SettingRow(
                            label = "Version",
                            value = "Orbit ${BuildConfig.VERSION_NAME}",
                            icon = Icons.Outlined.Info,
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    "https://github.com/krata-dev/orbit-android".toUri()
                                )
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Orbit",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Your life, in orbit",
                        style = MaterialTheme.typography.bodySmall.copy(letterSpacing = 0.4.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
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

    when (val info = infoDialog) {
        ProfileInfo.Widgets -> InfoDialog(
            title = "Home screen widgets",
            onDismiss = { infoDialog = null }
        ) {
            InfoText(
                "Orbit ships three widgets. Long-press your home screen, choose Widgets, then Orbit:\n\n" +
                    "• Quick add — create a task, habit, event or expense without opening the app.\n" +
                    "• Tasks — tick tasks off straight from the launcher.\n" +
                    "• Habits — log today's check-ins and watch streaks update.\n\n" +
                    "Every widget writes to the same local database, so changes appear in Orbit immediately."
            )
        }
        ProfileInfo.Calendar -> InfoDialog(
            title = "Google Calendar",
            onDismiss = { infoDialog = null }
        ) {
            InfoText(
                "Tap the calendar icon on any event to hand it to your calendar app. Orbit pre-fills the " +
                    "title, description, start and end time, time zone and recurrence rule, then lets you " +
                    "review and save inside the calendar app.\n\n" +
                    "Orbit never asks for calendar permissions and never reads your existing calendar."
            )
        }
        ProfileInfo.Privacy -> InfoDialog(
            title = "Privacy",
            onDismiss = { infoDialog = null }
        ) {
            InfoText(
                "Orbit stores everything in a local database on this device. There are no accounts, no " +
                    "analytics and no cloud sync. Uninstalling the app removes all of its data."
            )
        }
        null -> Unit
    }
}

private enum class ProfileInfo { Widgets, Calendar, Privacy }

@Composable
private fun InfoText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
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
        subtitle = "Used only for the greeting on your dashboard",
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
