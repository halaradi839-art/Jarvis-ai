package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.buddy.BuddySize
import com.example.buddy.BuddyStyle
import com.example.buddy.BuddySuit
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
    val hudTheme: HudTheme = HudTheme.CYAN,
    val aiPersona: AiPersona = AiPersona.JARVIS,
    val buddyStyle: BuddyStyle = BuddyStyle.EXO_MECH,
    val buddySuit: BuddySuit = BuddySuit.CRIMSON_GOLD,
    val buddySize: BuddySize = BuddySize.MEDIUM,
    val whatsappBotNumber: String = "",
    val whatsappAutoReply: Boolean = false,
    val whatsappReadAloud: Boolean = false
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
        val AI_PERSONA = stringPreferencesKey("ai_persona")
        val BUDDY_STYLE = stringPreferencesKey("buddy_style")
        val BUDDY_SUIT = stringPreferencesKey("buddy_suit")
        val BUDDY_SIZE = stringPreferencesKey("buddy_size")
        val WHATSAPP_BOT_NUMBER = stringPreferencesKey("whatsapp_bot_number")
        val WHATSAPP_AUTO_REPLY = booleanPreferencesKey("whatsapp_auto_reply")
        val WHATSAPP_READ_ALOUD = booleanPreferencesKey("whatsapp_read_aloud")
    }

    val settingsFlow: Flow<UserSettings> = context.jarvisDataStore.data.map { prefs ->
        val themeName = prefs[Keys.HUD_THEME] ?: HudTheme.CYAN.name
        val hudTheme = HudTheme.entries.firstOrNull { it.name == themeName } ?: HudTheme.CYAN
        val persona = AiPersona.fromName(prefs[Keys.AI_PERSONA])
        UserSettings(
            userName = prefs[Keys.USER_NAME]?.ifBlank { "Commander" } ?: "Commander",
            phoneNumber = prefs[Keys.PHONE_NUMBER] ?: "",
            ttsRate = (prefs[Keys.TTS_RATE] ?: persona.defaultRate).coerceIn(0.7f, 1.4f),
            ttsPitch = (prefs[Keys.TTS_PITCH] ?: persona.defaultPitch).coerceIn(0.7f, 1.3f),
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            handsFreeCallLoop = prefs[Keys.HANDS_FREE_CALL_LOOP] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hudTheme = hudTheme,
            aiPersona = persona,
            buddyStyle = BuddyStyle.fromName(prefs[Keys.BUDDY_STYLE]),
            buddySuit = BuddySuit.fromName(prefs[Keys.BUDDY_SUIT]),
            buddySize = BuddySize.fromName(prefs[Keys.BUDDY_SIZE]),
            whatsappBotNumber = prefs[Keys.WHATSAPP_BOT_NUMBER] ?: "",
            whatsappAutoReply = prefs[Keys.WHATSAPP_AUTO_REPLY] ?: false,
            whatsappReadAloud = prefs[Keys.WHATSAPP_READ_ALOUD] ?: false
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

    suspend fun updateBuddyStyle(style: BuddyStyle) {
        context.jarvisDataStore.edit { it[Keys.BUDDY_STYLE] = style.name }
    }

    suspend fun updateBuddySuit(suit: BuddySuit) {
        context.jarvisDataStore.edit { it[Keys.BUDDY_SUIT] = suit.name }
    }

    suspend fun updateBuddySize(size: BuddySize) {
        context.jarvisDataStore.edit { it[Keys.BUDDY_SIZE] = size.name }
    }

    suspend fun updateWhatsAppBotNumber(number: String) {
        context.jarvisDataStore.edit { it[Keys.WHATSAPP_BOT_NUMBER] = number.trim().take(24) }
    }

    suspend fun updateWhatsAppAutoReply(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.WHATSAPP_AUTO_REPLY] = enabled }
    }

    suspend fun updateWhatsAppReadAloud(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.WHATSAPP_READ_ALOUD] = enabled }
    }

    suspend fun selectPersona(persona: AiPersona) {
        context.jarvisDataStore.edit { prefs ->
            prefs[Keys.AI_PERSONA] = persona.name
            prefs[Keys.HUD_THEME] = persona.defaultTheme.name
            prefs[Keys.TTS_RATE] = persona.defaultRate
            prefs[Keys.TTS_PITCH] = persona.defaultPitch
        }
    }
}
