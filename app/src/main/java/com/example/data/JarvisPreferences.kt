package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.HudTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jarvis_preferences"
)

data class UserSettings(
    val userName: String = "Commander",
    val phoneNumber: String = "",
    val ttsRate: Float = 1.02f,
    val ttsPitch: Float = 0.94f,
    val autoSpeak: Boolean = true,
    val handsFreeCallLoop: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val hudTheme: HudTheme = HudTheme.CYAN
)

class JarvisPreferences(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val PHONE_NUMBER = stringPreferencesKey("phone_number")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val HANDS_FREE_CALL_LOOP = booleanPreferencesKey("hands_free_call_loop")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HUD_THEME = stringPreferencesKey("hud_theme")
    }

    val settingsFlow: Flow<UserSettings> = context.jarvisDataStore.data.map { prefs ->
        val themeName = prefs[Keys.HUD_THEME] ?: HudTheme.CYAN.name
        val hudTheme = HudTheme.entries.firstOrNull { it.name == themeName } ?: HudTheme.CYAN
        UserSettings(
            userName = prefs[Keys.USER_NAME]?.ifBlank { "Commander" } ?: "Commander",
            phoneNumber = prefs[Keys.PHONE_NUMBER] ?: "",
            ttsRate = (prefs[Keys.TTS_RATE] ?: 1.02f).coerceIn(0.7f, 1.4f),
            ttsPitch = (prefs[Keys.TTS_PITCH] ?: 0.94f).coerceIn(0.7f, 1.3f),
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            handsFreeCallLoop = prefs[Keys.HANDS_FREE_CALL_LOOP] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hudTheme = hudTheme
        )
    }

    suspend fun updateUserName(name: String) {
        context.jarvisDataStore.edit { it[Keys.USER_NAME] = name.trim().take(32) }
    }

    suspend fun updatePhoneNumber(number: String) {
        context.jarvisDataStore.edit { it[Keys.PHONE_NUMBER] = number.trim().take(24) }
    }

    suspend fun updateTtsRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.7f, 1.4f) }
    }

    suspend fun updateTtsPitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.7f, 1.3f) }
    }

    suspend fun updateAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun updateHandsFreeCallLoop(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.HANDS_FREE_CALL_LOOP] = enabled }
    }

    suspend fun updateHaptics(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateHudTheme(theme: HudTheme) {
        context.jarvisDataStore.edit { it[Keys.HUD_THEME] = theme.name }
    }
}
