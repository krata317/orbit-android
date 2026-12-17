package com.krata.orbit.ui.profile

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.BuildConfig
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.ui.components.ChipRow
import com.krata.orbit.ui.components.ConfirmDialog
import com.krata.orbit.ui.components.OptionChip
import com.krata.orbit.ui.components.OrbitBottomSheet
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitOutlinedButton
import com.krata.orbit.ui.components.OrbitScaffold
import com.krata.orbit.ui.components.OrbitTextField
import com.krata.orbit.ui.components.ScreenHeader
import com.krata.orbit.ui.components.SectionLabel
import com.krata.orbit.ui.components.StoredProfileAvatar
import com.krata.orbit.ui.components.StoredProfilePhoto
import com.krata.orbit.ui.components.ToggleRow
import com.krata.orbit.ui.navigation.NavigationBarContentPadding
import com.krata.orbit.ui.theme.SectionLabelStyle
import com.krata.orbit.ui.theme.pair
import com.krata.orbit.util.PhotoPermission
import com.krata.orbit.util.ProfileImage
import com.krata.orbit.util.ProfileImageError
import com.krata.orbit.util.ProfileImageResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(container: AppContainer, onOpenPrivacy: () -> Unit, onOpenTerms: () -> Unit) {
    val viewModel: ProfileViewModel = viewModel { ProfileViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showNameEditor by remember { mutableStateOf(false) }
    var showTaskTimePicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearCompletedConfirm by remember { mutableStateOf(false) }
    var showPhotoMenu by remember { mutableStateOf(false) }
    var viewingPhoto by remember { mutableStateOf(false) }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = ProfileImage.readFromUri(context, uri)) {
                    is ProfileImageResult.Valid -> {
                        val bitmap = withContext(Dispatchers.Default) {
                            ProfileImage.decode(result.data.bytes)
                        }
                        if (bitmap == null) {
                            // The picked file could not be decoded, so the old photo stays.
                            snackbarHostState.showSnackbar(
                                ProfileImage.errorMessage(ProfileImageError.UNREADABLE)
                            )
                        } else {
                            viewModel.setProfilePicture(result.data) { saved ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (saved) "Profile photo updated"
                                        else "Could not save the photo. Try again."
                                    )
                                }
                            }
                        }
                    }
                    is ProfileImageResult.Invalid -> {
                        // Invalid pick: show why and keep the existing photo (or the default).
                        snackbarHostState.showSnackbar(ProfileImage.errorMessage(result.error))
                    }
                }
            }
        }
    }

    val requestPhotoPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (PhotoPermission.isGranted(context) || grants.values.any { it }) {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Photo access is needed to choose a profile picture")
            }
        }
    }

    val choosePhoto = {
        if (PhotoPermission.isGranted(context)) {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            requestPhotoPermission.launch(PhotoPermission.requiredPermissions())
        }
    }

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
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                StoredProfileAvatar(
                                    pictureName = state.profilePicture,
                                    size = 64.dp,
                                    contentDescription = "Profile photo options",
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) { showPhotoMenu = true }
                                )
                                DropdownMenu(
                                    expanded = showPhotoMenu,
                                    onDismissRequest = { showPhotoMenu = false },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.widthIn(min = 230.dp)
                                ) {
                                    if (state.profilePicture != null) {
                                        PhotoMenuItem(
                                            icon = Icons.Outlined.Visibility,
                                            label = "View photo",
                                            onClick = {
                                                showPhotoMenu = false
                                                viewingPhoto = true
                                            }
                                        )
                                        PhotoMenuDivider()
                                        PhotoMenuItem(
                                            icon = Icons.Outlined.PhotoCamera,
                                            label = "Change photo",
                                            onClick = {
                                                showPhotoMenu = false
                                                choosePhoto()
                                            }
                                        )
                                        PhotoMenuDivider()
                                        PhotoMenuItem(
                                            icon = Icons.Outlined.Delete,
                                            label = "Remove photo",
                                            destructive = true,
                                            onClick = {
                                                showPhotoMenu = false
                                                viewModel.removeProfilePicture { removed ->
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            if (removed) "Profile photo removed"
                                                            else "Could not remove the photo"
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    } else {
                                        PhotoMenuItem(
                                            icon = Icons.Outlined.AddAPhoto,
                                            label = "Add photo",
                                            onClick = {
                                                showPhotoMenu = false
                                                choosePhoto()
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(
                                text = state.username.trim().ifBlank { "Add your name" }
                                    .let { if (state.username.isBlank()) it else it.uppercase() },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Theme",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        ThemeDropdown(
                            selected = state.theme,
                            onSelect = viewModel::setTheme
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
                            label = "Terms of service",
                            icon = Icons.Outlined.Description,
                            onClick = onOpenTerms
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

    if (viewingPhoto && state.profilePicture != null) {
        ProfilePhotoViewer(
            pictureName = state.profilePicture,
            onDismiss = { viewingPhoto = false }
        )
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
 * Dropdown for choosing one of Orbit's ten themes. Themes are grouped into light and dark
 * sections, and each entry shows a small swatch of its background/accent pair.
 */
@Composable
private fun ThemeDropdown(selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .clickable(role = Role.DropdownList) { expanded = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemeSwatch(theme = selected, size = 28.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = selected.displayName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Outlined.ExpandMore,
                contentDescription = "Change theme",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.widthIn(min = 250.dp)
        ) {
            ThemeSectionHeader("Light")
            AppTheme.entries.filter { !it.isDark }.forEach { theme ->
                ThemeMenuItem(
                    theme = theme,
                    selected = theme == selected,
                    onClick = {
                        onSelect(theme)
                        expanded = false
                    }
                )
            }
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )
            ThemeSectionHeader("Dark")
            AppTheme.entries.filter { it.isDark }.forEach { theme ->
                ThemeMenuItem(
                    theme = theme,
                    selected = theme == selected,
                    onClick = {
                        onSelect(theme)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ThemeSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = SectionLabelStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun ThemeMenuItem(theme: AppTheme, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ThemeSwatch(theme = theme, size = 26.dp)
                Text(
                    text = theme.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        onClick = onClick,
        trailingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            null
        }
    )
}

/** Circular preview of a theme: its background shade with the accent colour in the middle. */
@Composable
private fun ThemeSwatch(theme: AppTheme, size: Dp, modifier: Modifier = Modifier) {
    val pair = theme.pair
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(pair.background)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.42f)
                .clip(CircleShape)
                .background(pair.accent)
        )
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

/** One action inside the profile-photo menu. */
@Composable
private fun PhotoMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    destructive: Boolean = false
) {
    val contentColor = if (destructive) MaterialTheme.colorScheme.error
    else MaterialTheme.colorScheme.onSurface
    val iconTint = if (destructive) MaterialTheme.colorScheme.error
    else MaterialTheme.colorScheme.onSurfaceVariant

    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        },
        onClick = onClick,
        modifier = Modifier.heightIn(min = 56.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)
    )
}

@Composable
private fun PhotoMenuDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        modifier = Modifier.padding(horizontal = 12.dp)
    )
}

/** Rectangular popup for the saved profile photo: square image on top, Go back button below. */
@Composable
private fun ProfilePhotoViewer(pictureName: String?, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StoredProfilePhoto(
                pictureName = pictureName,
                contentDescription = "Profile photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(14.dp))
            OrbitOutlinedButton(
                text = "Go back",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
