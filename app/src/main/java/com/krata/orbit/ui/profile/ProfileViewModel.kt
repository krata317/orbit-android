package com.krata.orbit.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.data.model.ReminderSettings
import com.krata.orbit.util.ProfilePictureData
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val username: String = "",
    val profilePicture: String? = null,
    val theme: AppTheme = AppTheme.DEFAULT,
    val reminders: ReminderSettings = ReminderSettings(),
    val isReady: Boolean = false
)

class ProfileViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = combine(
        container.preferences.username,
        container.preferences.profilePicture,
        container.preferences.theme,
        container.preferences.reminders
    ) { username, profilePicture, theme, reminders ->
        ProfileUiState(
            username = username,
            profilePicture = profilePicture,
            theme = theme,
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

    fun setProfilePicture(picture: ProfilePictureData, onResult: (Boolean) -> Unit = {}) =
        viewModelScope.launch {
            onResult(container.preferences.setProfilePicture(picture))
        }

    fun removeProfilePicture(onResult: (Boolean) -> Unit = {}) = viewModelScope.launch {
        onResult(container.preferences.removeProfilePicture())
    }

    fun setTheme(theme: AppTheme) = viewModelScope.launch {
        container.preferences.setTheme(theme)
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
