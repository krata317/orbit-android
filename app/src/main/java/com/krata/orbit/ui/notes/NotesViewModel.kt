package com.krata.orbit.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.Note
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotesUiState(
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = true
)

class NotesViewModel(private val container: AppContainer) : ViewModel() {

    init {
        viewModelScope.launch { container.noteRepository.purgeExpired() }
    }

    val uiState: StateFlow<NotesUiState> = container.noteRepository.observeActive()
        .map { notes -> NotesUiState(notes = notes, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = NotesUiState()
        )

    fun deleteNotes(ids: Collection<Long>, onDone: (Int) -> Unit) = viewModelScope.launch {
        onDone(container.noteRepository.moveToTrash(ids))
    }
}
