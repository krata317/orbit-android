package com.krata.orbit.ui.notes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.util.NoteBodyCodec
import kotlinx.coroutines.launch

/**
 * Keeps the editor draft across configuration changes and owns saving. Edits are auto-saved on
 * exit (and when the app goes to the background); notes without body text are never persisted.
 */
class NoteEditorViewModel(
    private val container: AppContainer,
    initialNoteId: Long
) : ViewModel() {

    var noteId by mutableStateOf(initialNoteId.takeIf { it > NEW_NOTE_ID })
        private set

    var title by mutableStateOf("")
        private set

    /** Latest encoded body; retained so rotation or backgrounding never loses edits. */
    var draftBody: String = ""
        private set

    var isLoaded: Boolean = false
        private set

    var isDeleted: Boolean = false
        private set

    private var dirty = false

    suspend fun load() {
        if (isLoaded) return
        val id = noteId
        if (id != null) {
            val note = container.noteRepository.find(id)
            if (note != null) {
                title = note.title
                draftBody = note.body
            }
        }
        dirty = false
        isLoaded = true
    }

    fun onTitleChanged(value: String) {
        if (value != title) {
            title = value
            dirty = true
        }
    }

    fun onBodyChanged(encoded: String) {
        if (encoded != draftBody) {
            draftBody = encoded
            dirty = true
        }
    }

    /** Persists the draft when it has content and has changed since the last save. */
    suspend fun save() {
        if (isDeleted || !dirty) return
        val body = draftBody
        if (!NoteBodyCodec.hasContent(body)) {
            dirty = false
            return
        }
        noteId = container.noteRepository.save(noteId, title, body)
        dirty = false
    }

    /** Saves without blocking; the ViewModel scope survives configuration changes. */
    fun saveDraftInBackground() {
        viewModelScope.launch { save() }
    }

    suspend fun delete() {
        isDeleted = true
        noteId?.let { container.noteRepository.moveToTrash(it) }
    }
}
