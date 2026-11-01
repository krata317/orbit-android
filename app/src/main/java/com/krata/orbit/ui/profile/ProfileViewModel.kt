package com.krata.orbit.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.AccentColor
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.data.model.ReminderSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val username: String = "",
    val theme: AppTheme = AppTheme.DARK,
    val accent: AccentColor = AccentColor.BLUE,
    val reminders: ReminderSettings = ReminderSettings(),
    val isReady: Boolean = false
)

class ProfileViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = combine(
        container.preferences.username,
        container.preferences.theme,
        container.preferences.accent,
        container.preferences.reminders
    ) { username, theme, accent, reminders ->
        ProfileUiState(
            username = username,
            theme = theme,
            accent = accent,
            reminders = reminders,
            isReady = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun setUsername(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) container.preferences.setUsername(name)
    }

    fun setTheme(theme: AppTheme) = viewModelScope.launch {
        container.preferences.setTheme(theme)
    }

    fun setAccent(accent: AccentColor) = viewModelScope.launch {
        container.preferences.setAccent(accent)
    }

    fun setReminders(settings: ReminderSettings) = viewModelScope.launch {
        container.preferences.setReminders(settings)
    }

    fun clearCompletedTasks(onDone: (Int) -> Unit) = viewModelScope.launch {
        onDone(container.taskRepository.deleteCompleted())
    }

    fun resetApp(onDone: () -> Unit) = viewModelScope.launch {
        container.resetAll()
        onDone()
    }
}
