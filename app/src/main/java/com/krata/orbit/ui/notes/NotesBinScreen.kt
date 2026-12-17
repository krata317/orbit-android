package com.krata.orbit.ui.notes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.Note
import com.krata.orbit.ui.components.ConfirmDialog
import com.krata.orbit.ui.components.EmptyState
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitScaffold
import com.krata.orbit.ui.components.SelectModeButton
import com.krata.orbit.ui.components.SelectionIndicator
import com.krata.orbit.ui.components.SelectionTopBar
import com.krata.orbit.util.NoteBodyCodec
import com.krata.orbit.util.NoteTrash
import com.krata.orbit.util.formatTimestampRelative
import kotlinx.coroutines.launch

private enum class BinSelectionMode { RESTORE, DELETE }

/**
 * Recycle bin for notes. Deleted notes stay here for seven days (then auto-delete). The restore and
 * delete icons in the header each start selection mode for single/multiple notes, mirroring the
 * selection behaviour of the other tabs.
 */
@Composable
fun NotesBinScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val viewModel: NotesBinViewModel = viewModel { NotesBinViewModel(container) }
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectionMode by remember { mutableStateOf<BinSelectionMode?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }

    val clearSelection: () -> Unit = {
        selectionMode = null
        selectedIds = emptySet()
    }

    OrbitScaffold(snackbarHostState = snackbarHostState) { _ ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                val mode = selectionMode
                if (mode != null) {
                    SelectionTopBar(
                        selectedCount = selectedIds.size,
                        totalCount = notes.size,
                        allSelected = notes.isNotEmpty() && selectedIds.size == notes.size,
                        onClose = { clearSelection() },
                        onToggleSelectAll = {
                            val all = notes.map { it.id }.toSet()
                            selectedIds = if (selectedIds.size == all.size) emptySet() else all
                        },
                        onAction = {
                            if (mode == BinSelectionMode.RESTORE) {
                                val ids = selectedIds
                                clearSelection()
                                viewModel.restoreMany(ids) { restored ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (restored == 1) "1 note restored"
                                            else "$restored notes restored"
                                        )
                                    }
                                }
                            } else {
                                confirmDeleteSelected = true
                            }
                        },
                        actionIcon = if (mode == BinSelectionMode.RESTORE) Icons.Outlined.Restore
                        else Icons.Outlined.DeleteOutline,
                        actionDescription = if (mode == BinSelectionMode.RESTORE) "Restore selected"
                        else "Delete selected",
                        actionTint = if (mode == BinSelectionMode.RESTORE) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrbitIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                            filled = false
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp)
                        ) {
                            Text(
                                text = "Recycle bin",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Notes are deleted forever after 7 days",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (notes.isNotEmpty()) {
                            IconButton(onClick = { selectionMode = BinSelectionMode.RESTORE }) {
                                Icon(
                                    imageVector = Icons.Outlined.Restore,
                                    contentDescription = "Restore notes",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            SelectModeButton(onClick = { selectionMode = BinSelectionMode.DELETE })
                        }
                    }
                }
            }

            if (notes.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.Delete,
                        title = "Recycle bin is empty",
                        message = "Deleted notes appear here for 7 days before being removed."
                    )
                }
            } else {
                items(notes, key = { it.id }) { note ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        if (selectionMode != null) {
                            SelectableBinNoteRow(
                                note = note,
                                selected = note.id in selectedIds,
                                onToggle = {
                                    selectedIds = if (note.id in selectedIds) selectedIds - note.id
                                    else selectedIds + note.id
                                }
                            )
                        } else {
                            BinNoteCard(note = note)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (confirmDeleteSelected) {
        val count = selectedIds.size
        ConfirmDialog(
            title = if (count == 1) "Delete 1 note forever?" else "Delete $count notes forever?",
            message = "The selected notes will be permanently removed. This cannot be undone.",
            confirmLabel = "Delete forever",
            onConfirm = {
                confirmDeleteSelected = false
                val ids = selectedIds
                clearSelection()
                viewModel.deleteForeverMany(ids) { removed ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (removed == 1) "1 note deleted" else "$removed notes deleted"
                        )
                    }
                }
            },
            onDismiss = { confirmDeleteSelected = false }
        )
    }
}

@Composable
private fun BinNoteCard(note: Note) {
    val deletedAt = note.deletedAt ?: return
    val preview = remember(note.body) { NoteBodyCodec.preview(note.body, 160) }
    val hasTitle = note.title.isNotBlank()

    OrbitCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (hasTitle) note.title else "Untitled",
                style = MaterialTheme.typography.titleLarge,
                color = if (hasTitle) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (preview.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Deleted ${formatTimestampRelative(deletedAt)} · ${expiryLabel(deletedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SelectableBinNoteRow(
    note: Note,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val deletedAt = note.deletedAt ?: return
    val preview = remember(note.body) { NoteBodyCodec.preview(note.body, 120) }
    val hasTitle = note.title.isNotBlank()

    OrbitCard(onClick = onToggle) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectionIndicator(selected = selected)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasTitle) note.title else "Untitled",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hasTitle) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (preview.isNotBlank()) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Deleted ${formatTimestampRelative(deletedAt)} · ${expiryLabel(deletedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun expiryLabel(deletedAt: Long): String = when (val daysLeft = NoteTrash.daysLeft(deletedAt)) {
    0 -> "deleting soon"
    1 -> "deletes in 1 day"
    else -> "deletes in $daysLeft days"
}
