package com.krata.orbit.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.Note
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotesBinViewModel(private val container: AppContainer) : ViewModel() {

    init {
        viewModelScope.launch { container.noteRepository.purgeExpired() }
    }

    val notes: StateFlow<List<Note>> = container.noteRepository.observeTrash()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    fun restore(id: Long, onDone: () -> Unit) = viewModelScope.launch {
        container.noteRepository.restore(id)
        onDone()
    }

    fun deleteForever(id: Long, onDone: () -> Unit) = viewModelScope.launch {
        container.noteRepository.deleteForever(id)
        onDone()
    }

    fun restoreMany(ids: Collection<Long>, onDone: (Int) -> Unit) = viewModelScope.launch {
        onDone(container.noteRepository.restore(ids))
    }

    fun deleteForeverMany(ids: Collection<Long>, onDone: (Int) -> Unit) = viewModelScope.launch {
        onDone(container.noteRepository.deleteForever(ids))
    }
}
