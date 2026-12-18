package com.linguaforge.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.linguaforge.core.content.LanguageCatalog
import com.linguaforge.core.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "linguaforge_settings")

data class UserSettings(
    val selectedLanguage: String = LanguageCatalog.default.languageCode,
    val darkTheme: Boolean = false,
    val speechRate: Float = 1.0f,
    val dailyGoal: Int = 10,
    val reminderEnabled: Boolean = false,
    val reminderTime: String = "20:00",
    val volumeBoost: Float = 1.0f,
    /** Azure Speech key and region for the online pronunciation assessment. Blank = off. */
    val azureKey: String = "",
    val azureRegion: String = ""
)

class UserSettingsRepository(private val context: Context) {
    private object Keys {
        val language = stringPreferencesKey("selected_language")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val speechRate = intPreferencesKey("speech_rate_percent")
        val dailyGoal = intPreferencesKey("daily_goal")
        val reminderEnabled = booleanPreferencesKey("reminder_enabled")
        val reminderTime = stringPreferencesKey("reminder_time")
        val volumeBoost = intPreferencesKey("volume_boost_percent")
        val azureKey = stringPreferencesKey("azure_speech_key")
        val azureRegion = stringPreferencesKey("azure_speech_region")
    }

    val settings: Flow<UserSettings> = context.settingsDataStore.data.map { preferences ->
        UserSettings(
            selectedLanguage = preferences[Keys.language]
                ?.takeIf { LanguageCatalog.isSupported(it) }
                ?: LanguageCatalog.default.languageCode,
            darkTheme = preferences[Keys.darkTheme] ?: false,
            speechRate = (preferences[Keys.speechRate] ?: 100) / 100f,
            dailyGoal = (preferences[Keys.dailyGoal] ?: 10).coerceIn(5, 60),
            reminderEnabled = preferences[Keys.reminderEnabled] ?: false,
            reminderTime = preferences[Keys.reminderTime] ?: "20:00",
            volumeBoost = (preferences[Keys.volumeBoost] ?: 100) / 100f,
            azureKey = preferences[Keys.azureKey].orEmpty(),
            azureRegion = preferences[Keys.azureRegion].orEmpty()
        )
    }

    suspend fun setLanguage(code: String) {
        require(LanguageCatalog.isSupported(code)) { "Unsupported language: $code" }
        context.settingsDataStore.edit { it[Keys.language] = code }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.darkTheme] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        require(rate in setOf(0.7f, 1.0f, 1.3f))
        context.settingsDataStore.edit { it[Keys.speechRate] = (rate * 100).toInt() }
    }

    suspend fun setDailyGoal(goal: Int) {
        require(goal in 5..60)
        context.settingsDataStore.edit { it[Keys.dailyGoal] = goal }
    }

    /** 1.0 to 3.0; 3.0 is the 300% ceiling. */
    suspend fun setVolumeBoost(factor: Float) {
        require(factor in 1.0f..3.0f)
        context.settingsDataStore.edit { it[Keys.volumeBoost] = (factor * 100).toInt() }
    }

    /** Stored on the device only. Blank key turns the online assessment off. */
    suspend fun setAzure(key: String, region: String) {
        context.settingsDataStore.edit {
            it[Keys.azureKey] = key.trim()
            it[Keys.azureRegion] = region.trim()
        }
    }

    suspend fun setReminder(enabled: Boolean, time: String) {
        require(time.matches(Regex("^([01]\\d|2[0-3]):[0-5]\\d$")))
        context.settingsDataStore.edit {
            it[Keys.reminderEnabled] = enabled
            it[Keys.reminderTime] = time
        }
        ReminderScheduler.update(context, enabled, time)
    }
}
