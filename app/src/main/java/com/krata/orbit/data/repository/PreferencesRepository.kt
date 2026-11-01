package com.krata.orbit.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.krata.orbit.data.model.AccentColor
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.data.model.ReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.orbitDataStore: DataStore<Preferences> by preferencesDataStore(name = "orbit_prefs")

/**
 * Small, strongly typed wrapper around DataStore for the handful of user preferences Orbit keeps.
 * Everything here is device-local; nothing leaves the phone.
 */
class PreferencesRepository(context: Context) {

    private val dataStore = context.applicationContext.orbitDataStore

    private val safeData: Flow<Preferences> = dataStore.data.catch { throwable ->
        if (throwable is IOException) emit(emptyPreferences()) else throw throwable
    }

    val username: Flow<String> = safeData.map { it[Keys.USERNAME] ?: "" }

    val hasOnboarded: Flow<Boolean> = safeData.map { it[Keys.ONBOARDED] ?: false }

    val theme: Flow<AppTheme> = safeData.map { prefs ->
        when (prefs[Keys.THEME]) {
            AppTheme.LIGHT.name -> AppTheme.LIGHT
            AppTheme.SYSTEM.name -> AppTheme.SYSTEM
            else -> AppTheme.DARK
        }
    }

    /** Defaults to blue, which is the documented first-run accent. */
    val accent: Flow<AccentColor> = safeData.map { prefs ->
        AccentColor.entries.firstOrNull { it.name == prefs[Keys.ACCENT] } ?: AccentColor.BLUE
    }

    val reminders: Flow<ReminderSettings> = safeData.map { prefs ->
        ReminderSettings(
            taskRemindersEnabled = prefs[Keys.TASK_REMINDERS] ?: false,
            taskReminderHour = prefs[Keys.TASK_HOUR] ?: 8,
            taskReminderMinute = prefs[Keys.TASK_MINUTE] ?: 0,
            eventRemindersEnabled = prefs[Keys.EVENT_REMINDERS] ?: true,
            eventLeadMinutes = prefs[Keys.EVENT_LEAD] ?: 30
        )
    }

    suspend fun setUsername(name: String) {
        dataStore.edit { it[Keys.USERNAME] = name.trim() }
    }

    suspend fun completeOnboarding(name: String) {
        dataStore.edit {
            it[Keys.USERNAME] = name.trim()
            it[Keys.ONBOARDED] = true
        }
    }

    suspend fun setTheme(theme: AppTheme) {
        dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setAccent(accent: AccentColor) {
        dataStore.edit { it[Keys.ACCENT] = accent.name }
    }

    suspend fun setReminders(settings: ReminderSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.TASK_REMINDERS] = settings.taskRemindersEnabled
            prefs[Keys.TASK_HOUR] = settings.taskReminderHour
            prefs[Keys.TASK_MINUTE] = settings.taskReminderMinute
            prefs[Keys.EVENT_REMINDERS] = settings.eventRemindersEnabled
            prefs[Keys.EVENT_LEAD] = settings.eventLeadMinutes
        }
    }

    /** Clears every stored preference. Used by "Reset app". */
    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private object Keys {
        val USERNAME = stringPreferencesKey("username")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val THEME = stringPreferencesKey("theme")
        val ACCENT = stringPreferencesKey("accent")
        val TASK_REMINDERS = booleanPreferencesKey("task_reminders_enabled")
        val TASK_HOUR = intPreferencesKey("task_reminder_hour")
        val TASK_MINUTE = intPreferencesKey("task_reminder_minute")
        val EVENT_REMINDERS = booleanPreferencesKey("event_reminders_enabled")
        val EVENT_LEAD = intPreferencesKey("event_reminder_lead_minutes")
    }
}
