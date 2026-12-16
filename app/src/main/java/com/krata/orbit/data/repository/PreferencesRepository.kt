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
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.data.model.ReminderSettings
import com.krata.orbit.util.ProfileImage
import com.krata.orbit.util.ProfilePictureData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

private val Context.orbitDataStore: DataStore<Preferences> by preferencesDataStore(name = "orbit_prefs")

/**
 * Small, strongly typed wrapper around DataStore for the handful of user preferences Orbit keeps.
 * Everything here is device-local; nothing leaves the phone. The profile photo itself lives in the
 * app's private files folder and only its file name is stored here.
 */
class PreferencesRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dataStore = appContext.orbitDataStore

    private val profileDir: File get() = File(appContext.filesDir, ProfileImage.FOLDER)

    private val safeData: Flow<Preferences> = dataStore.data.catch { throwable ->
        if (throwable is IOException) emit(emptyPreferences()) else throw throwable
    }

    val username: Flow<String> = safeData.map { it[Keys.USERNAME] ?: "" }

    val hasOnboarded: Flow<Boolean> = safeData.map { it[Keys.ONBOARDED] ?: false }

    /** File name of the user's chosen profile photo, or null when the default avatar is shown. */
    val profilePicture: Flow<String?> = safeData.map { it[Keys.PROFILE_PICTURE] }

    /** Stored theme name mapped back to a theme; older preference values fall back to the default. */
    val theme: Flow<AppTheme> = safeData.map { prefs -> AppTheme.fromStored(prefs[Keys.THEME]) }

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

    /**
     * Saves the chosen name, marks onboarding complete and, when [picture] is supplied, stores the
     * selected profile photo. If the photo cannot be written, onboarding still completes with the
     * default avatar so the user is never stuck.
     */
    suspend fun completeOnboarding(name: String, picture: ProfilePictureData? = null) {
        val pictureName = picture?.let { runCatching { writeProfilePicture(it) }.getOrNull() }
        var previous: String? = null
        dataStore.edit { prefs ->
            previous = prefs[Keys.PROFILE_PICTURE]
            prefs[Keys.USERNAME] = name.trim()
            prefs[Keys.ONBOARDED] = true
            if (pictureName != null) {
                prefs[Keys.PROFILE_PICTURE] = pictureName
            } else {
                prefs.remove(Keys.PROFILE_PICTURE)
            }
        }
        previous?.takeIf { it != pictureName }?.let { deleteProfilePictureFile(it) }
    }

    /**
     * Replaces the profile photo. The new file is written first, then the stored reference is
     * switched, and only afterwards is the old file deleted — so a failure never leaves the
     * profile pointing at a missing file. Returns false when the photo could not be saved.
     */
    suspend fun setProfilePicture(picture: ProfilePictureData): Boolean {
        val newName = runCatching { writeProfilePicture(picture) }.getOrNull() ?: return false
        var previous: String? = null
        val saved = runCatching {
            dataStore.edit { prefs ->
                previous = prefs[Keys.PROFILE_PICTURE]
                prefs[Keys.PROFILE_PICTURE] = newName
            }
        }.isSuccess
        if (!saved) {
            deleteProfilePictureFile(newName)
            return false
        }
        previous?.takeIf { it != newName }?.let { deleteProfilePictureFile(it) }
        return true
    }

    /** Removes the custom photo (falling back to the default avatar) and deletes its file. */
    suspend fun removeProfilePicture(): Boolean {
        var previous: String? = null
        val cleared = runCatching {
            dataStore.edit { prefs ->
                previous = prefs[Keys.PROFILE_PICTURE]
                prefs.remove(Keys.PROFILE_PICTURE)
            }
        }.isSuccess
        if (!cleared) return false
        previous?.let { deleteProfilePictureFile(it) }
        return true
    }

    suspend fun setTheme(theme: AppTheme) {
        dataStore.edit { it[Keys.THEME] = theme.name }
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

    /** Clears every stored preference and deletes any saved profile photo. Used by "Reset app". */
    suspend fun clear() {
        dataStore.edit { it.clear() }
        withContext(Dispatchers.IO) {
            profileDir.listFiles()?.forEach { it.delete() }
            profileDir.delete()
        }
    }

    private suspend fun writeProfilePicture(picture: ProfilePictureData): String = withContext(Dispatchers.IO) {
        val dir = profileDir
        if (!dir.exists()) dir.mkdirs()
        val name = "avatar_${UUID.randomUUID()}.${picture.extension}"
        File(dir, name).writeBytes(picture.bytes)
        name
    }

    private suspend fun deleteProfilePictureFile(name: String) {
        withContext(Dispatchers.IO) {
            val file = File(profileDir, name)
            if (file.exists()) file.delete()
        }
    }

    private object Keys {
        val USERNAME = stringPreferencesKey("username")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val PROFILE_PICTURE = stringPreferencesKey("profile_picture")
        val THEME = stringPreferencesKey("theme")
        val TASK_REMINDERS = booleanPreferencesKey("task_reminders_enabled")
        val TASK_HOUR = intPreferencesKey("task_reminder_hour")
        val TASK_MINUTE = intPreferencesKey("task_reminder_minute")
        val EVENT_REMINDERS = booleanPreferencesKey("event_reminders_enabled")
        val EVENT_LEAD = intPreferencesKey("event_reminder_lead_minutes")
    }
}
