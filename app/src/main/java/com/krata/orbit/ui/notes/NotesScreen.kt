package com.krata.orbit.ui.notes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.EditNote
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
import com.krata.orbit.ui.components.ScreenHeader
import com.krata.orbit.ui.components.SelectModeButton
import com.krata.orbit.ui.components.SelectionIndicator
import com.krata.orbit.ui.components.SelectionTopBar
import com.krata.orbit.ui.navigation.NavigationBarContentPadding
import com.krata.orbit.util.NoteBodyCodec
import com.krata.orbit.util.formatTimestampRelative
import kotlinx.coroutines.launch

/** Sentinel id meaning "create a new note" when opening the editor. */
const val NEW_NOTE_ID = 0L

@Composable
fun NotesScreen(
    container: AppContainer,
    onOpenNote: (Long) -> Unit,
    onOpenBin: () -> Unit
) {
    val viewModel: NotesViewModel = viewModel { NotesViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmBulkDelete by remember { mutableStateOf(false) }

    OrbitScaffold(snackbarHostState = snackbarHostState) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = NavigationBarContentPadding)
        ) {
            item {
                if (selecting) {
                    SelectionTopBar(
                        selectedCount = selectedIds.size,
                        totalCount = state.notes.size,
                        allSelected = state.notes.isNotEmpty() && selectedIds.size == state.notes.size,
                        onClose = {
                            selecting = false
                            selectedIds = emptySet()
                        },
                        onToggleSelectAll = {
                            val all = state.notes.map { it.id }.toSet()
                            selectedIds = if (selectedIds.size == all.size) emptySet() else all
                        },
                        onAction = { confirmBulkDelete = true }
                    )
                } else {
                    ScreenHeader(
                        title = "Notes",
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (state.notes.isNotEmpty()) {
                                    SelectModeButton(onClick = { selecting = true })
                                }
                                IconButton(onClick = onOpenBin) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = "Recycle bin",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                OrbitIconButton(
                                    icon = Icons.Outlined.Add,
                                    contentDescription = "New note",
                                    onClick = { onOpenNote(NEW_NOTE_ID) }
                                )
                            }
                        }
                    )
                }
            }

            if (!state.isLoading && state.notes.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.EditNote,
                        title = "No notes yet",
                        message = "Write down an idea, a list or anything worth keeping.",
                        actionLabel = "New note",
                        onAction = { onOpenNote(NEW_NOTE_ID) }
                    )
                }
            } else {
                items(state.notes, key = { it.id }) { note ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        if (selecting) {
                            SelectableNoteRow(
                                note = note,
                                selected = note.id in selectedIds,
                                onToggle = {
                                    selectedIds = if (note.id in selectedIds) selectedIds - note.id
                                    else selectedIds + note.id
                                }
                            )
                        } else {
                            NoteCard(note = note, onClick = { onOpenNote(note.id) })
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (confirmBulkDelete) {
        val count = selectedIds.size
        ConfirmDialog(
            title = if (count == 1) "Delete 1 note?" else "Delete $count notes?",
            message = "The selected notes will be moved to the recycle bin for 7 days.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmBulkDelete = false
                val ids = selectedIds
                selectedIds = emptySet()
                selecting = false
                viewModel.deleteNotes(ids) { moved ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (moved == 1) "1 note moved to recycle bin"
                            else "$moved notes moved to recycle bin"
                        )
                    }
                }
            },
            onDismiss = { confirmBulkDelete = false }
        )
    }
}

@Composable
private fun NoteCard(note: Note, onClick: () -> Unit) {
    val preview = remember(note.body) { NoteBodyCodec.preview(note.body, 200) }
    val hasTitle = note.title.isNotBlank()

    OrbitCard(onClick = onClick) {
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
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = formatTimestampRelative(note.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SelectableNoteRow(
    note: Note,
    selected: Boolean,
    onToggle: () -> Unit
) {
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
                    text = formatTimestampRelative(note.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
