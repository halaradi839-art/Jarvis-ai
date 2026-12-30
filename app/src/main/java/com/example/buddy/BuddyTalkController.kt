package com.example.buddy

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.core.ApiKeyStore
import com.example.core.AppCheckStatus
import com.example.data.AiPersona
import com.example.data.JarvisAiRepository
import com.example.data.JarvisPreferences
import com.example.data.MessageEntity
import com.example.data.UserSettings
import com.example.voice.VoiceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "BuddyTalkController"

enum class BuddyTalkPhase {
    IDLE, LISTENING, THINKING, SPEAKING, ERROR
}

data class BuddyTalkState(
    val phase: BuddyTalkPhase = BuddyTalkPhase.IDLE,
    val text: String = "",
    val bubbleVisible: Boolean = false,
    val activePersona: AiPersona = AiPersona.JARVIS,
    val activeSuit: BuddySuit = BuddySuit.CRIMSON_GOLD
)

/**
 * Reusable voice conversation controller for both the system-wide floating Screen Buddy
 * overlay and LockscreenBuddyActivity.
 * Supports real SpeechRecognizer input, live partial transcripts, voice-activated suit
 * switching, Gemini responses (Custom API Key or Firebase AI Logic), and TTS speech output.
 */
class BuddyTalkController(
    private val context: Context,
    private val onSuitChangedByVoice: ((BuddySuit) -> Unit)? = null,
    private val onHideRequestedByVoice: (() -> Unit)? = null,
    private val onMicPermissionMissing: (() -> Unit)? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val voiceEngine = VoiceEngine(context.applicationContext)
    private val aiRepository = JarvisAiRepository()
    private val apiKeyStore = ApiKeyStore(context.applicationContext)
    private val preferences = JarvisPreferences(context.applicationContext)

    private val conversationHistory = mutableListOf<MessageEntity>()
    private var currentSettings = UserSettings()
    private var activeAiJob: Job? = null
    private var autoHideJob: Job? = null

    private val _state = MutableStateFlow(BuddyTalkState())
    val state: StateFlow<BuddyTalkState> = _state.asStateFlow()

    init {
        scope.launch {
            preferences.settingsFlow.collect { s ->
                currentSettings = s
                voiceEngine.updateVoiceTuning(
                    rate = s.ttsRate,
                    pitch = s.ttsPitch,
                    persona = s.aiPersona
                )
                _state.update {
                    it.copy(
                        activePersona = s.aiPersona,
                        activeSuit = s.buddySuit
                    )
                }
            }
        }
        scope.launch {
            voiceEngine.partialTranscript.collect { partial ->
                if (partial.isNotBlank() && _state.value.phase == BuddyTalkPhase.LISTENING) {
                    _state.update { it.copy(text = "\"$partial\"", bubbleVisible = true) }
                }
            }
        }
    }

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun toggleTalk() {
        autoHideJob?.cancel()
        when (_state.value.phase) {
            BuddyTalkPhase.LISTENING -> {
                voiceEngine.stopListening()
                _state.update { it.copy(phase = BuddyTalkPhase.IDLE) }
                scheduleAutoHide(1800L)
            }
            BuddyTalkPhase.SPEAKING -> {
                voiceEngine.stopSpeaking(invokeCallback = false)
                _state.update { it.copy(phase = BuddyTalkPhase.IDLE) }
                scheduleAutoHide(2200L)
            }
            BuddyTalkPhase.THINKING -> {
                activeAiJob?.cancel()
                _state.update { it.copy(phase = BuddyTalkPhase.IDLE, text = "Cancelled.") }
                scheduleAutoHide(1800L)
            }
            BuddyTalkPhase.IDLE, BuddyTalkPhase.ERROR -> startListening()
        }
    }

    fun startListening() {
        autoHideJob?.cancel()
        if (!hasMicPermission()) {
            _state.update {
                it.copy(
                    phase = BuddyTalkPhase.ERROR,
                    text = "Allow microphone access in Jarvis Reborn to talk with your buddy.",
                    bubbleVisible = true
                )
            }
            scheduleAutoHide(4500L)
            onMicPermissionMissing?.invoke()
            return
        }

        _state.update {
            it.copy(
                phase = BuddyTalkPhase.LISTENING,
                text = "Listening… speak now",
                bubbleVisible = true
            )
        }

        voiceEngine.startListening(
            onResult = { transcript ->
                val clean = transcript.trim()
                if (clean.isNotEmpty()) {
                    handleUserUtterance(clean)
                } else {
                    _state.update { it.copy(phase = BuddyTalkPhase.IDLE) }
                    scheduleAutoHide(1500L)
                }
            },
            onError = { message, _ ->
                _state.update {
                    it.copy(
                        phase = BuddyTalkPhase.ERROR,
                        text = message,
                        bubbleVisible = true
                    )
                }
                scheduleAutoHide(4000L)
            }
        )
    }

    fun handleUserUtterance(utterance: String) {
        autoHideJob?.cancel()
        val lower = utterance.lowercase()

        // 1. Voice hide command
        if ("hide buddy" in lower || "go away" in lower || "dismiss buddy" in lower) {
            speakReply("Standing by. Call anytime.") {
                onHideRequestedByVoice?.invoke()
            }
            return
        }

        // 2. Voice-activated Suit Menu switching!
        val matchedSuit = detectSuitCommand(lower)
        if (matchedSuit != null) {
            scope.launch {
                preferences.updateBuddySuit(matchedSuit)
                onSuitChangedByVoice?.invoke(matchedSuit)
                speakReply("${matchedSuit.displayName} armor engaged.")
            }
            return
        }

        // 3. Real Gemini response (Custom API Key or Firebase AI Logic)
        activeAiJob?.cancel()
        activeAiJob = scope.launch {
            _state.update {
                it.copy(
                    phase = BuddyTalkPhase.THINKING,
                    text = "Thinking…",
                    bubbleVisible = true
                )
            }
            try {
                val settingsSnapshot = preferences.settingsFlow.first()
                currentSettings = settingsSnapshot
                val historyCopy = conversationHistory.toList()
                val reply = aiRepository.sendMessageStream(
                    userName = settingsSnapshot.userName,
                    persona = settingsSnapshot.aiPersona,
                    history = historyCopy,
                    prompt = utterance,
                    customApiConfig = apiKeyStore.config.value,
                    onChunk = { accumulated ->
                        _state.update {
                            it.copy(
                                phase = BuddyTalkPhase.THINKING,
                                text = accumulated,
                                bubbleVisible = true
                            )
                        }
                    }
                )

                val finalText = reply.trim()
                if (finalText.isNotEmpty()) {
                    recordTurn(utterance, finalText)
                    speakReply(finalText)
                } else {
                    showError("No response received. Try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Buddy AI reply failed", e)
                val raw = e.localizedMessage?.trim().orEmpty()
                val msg = when {
                    apiKeyStore.config.value.isEnabled ->
                        "API error: ${raw.ifBlank { "Request failed." }}"
                    raw.contains("app check", ignoreCase = true) || raw.contains("403") ->
                        "App Check blocked [${AppCheckStatus.activeProviderLabel}]. Add your Gemini API key in Settings."
                    raw.isNotBlank() -> raw
                    else -> "Link unavailable right now."
                }
                showError(msg)
            }
        }
    }

    private fun speakReply(text: String, onDone: (() -> Unit)? = null) {
        autoHideJob?.cancel()
        _state.update {
            it.copy(
                phase = BuddyTalkPhase.SPEAKING,
                text = text,
                bubbleVisible = true
            )
        }
        voiceEngine.speak(text, flush = true) {
            _state.update { s ->
                if (s.phase == BuddyTalkPhase.SPEAKING) s.copy(phase = BuddyTalkPhase.IDLE) else s
            }
            onDone?.invoke()
            scheduleAutoHide(5500L)
        }
    }

    private fun showError(message: String) {
        _state.update {
            it.copy(
                phase = BuddyTalkPhase.ERROR,
                text = message,
                bubbleVisible = true
            )
        }
        scheduleAutoHide(5000L)
    }

    private fun recordTurn(userText: String, replyText: String) {
        conversationHistory.add(MessageEntity(role = "user", text = userText))
        conversationHistory.add(
            MessageEntity(
                role = "jarvis",
                text = replyText,
                personaName = currentSettings.aiPersona.displayName
            )
        )
        while (conversationHistory.size > 10) {
            conversationHistory.removeAt(0)
        }
    }

    private fun detectSuitCommand(lower: String): BuddySuit? {
        val hasIntent = listOf("suit", "armor", "wear", "switch", "change", "put on", "equip", "become", "load")
            .any { it in lower }
        if (!hasIntent) return null
        return when {
            "king in black" in lower || "symbiote" in lower || "knull" in lower -> BuddySuit.KING_IN_BLACK
            "cosmic god" in lower || "cosmic" in lower -> BuddySuit.COSMIC_GOD
            "emperor" in lower -> BuddySuit.EMPEROR_STARK
            "2099" in lower -> BuddySuit.IRON_MAN_2099
            "superior" in lower -> BuddySuit.SUPERIOR_IRON_MAN
            "infamous" in lower -> BuddySuit.INFAMOUS_IRON_MAN
            "doctor doom" in lower || "doom" in lower -> BuddySuit.DOCTOR_DOOM
            "inquisitor" in lower -> BuddySuit.INQUISITOR_IRON_MAN
            "iron thor" in lower || "thor" in lower -> BuddySuit.IRON_THOR
            "punisher" in lower || "war machine" in lower -> BuddySuit.PUNISHER_WAR_MACHINE
            "iron warrior" in lower || "warrior" in lower -> BuddySuit.IRON_WARRIOR
            "night thrasher" in lower || "thrasher" in lower -> BuddySuit.NIGHT_THRASHER
            "mark l" in lower || "mark 50" in lower || "nano" in lower -> BuddySuit.MARK_L
            "stealth" in lower || "carbon" in lower -> BuddySuit.STEALTH_CARBON
            "silver" in lower || "chrome" in lower -> BuddySuit.SILVER_CHROME
            "sunburst" in lower || "gold" in lower -> BuddySuit.SUNBURST_GOLD
            "arctic" in lower || "ice" in lower || "white" in lower -> BuddySuit.ARCTIC_ZERO
            "crimson" in lower || "classic" in lower -> BuddySuit.CRIMSON_GOLD
            else -> null
        }
    }

    fun dismissBubble() {
        autoHideJob?.cancel()
        if (_state.value.phase == BuddyTalkPhase.LISTENING) {
            voiceEngine.stopListening()
        } else if (_state.value.phase == BuddyTalkPhase.SPEAKING) {
            voiceEngine.stopSpeaking(invokeCallback = false)
        }
        _state.update { it.copy(phase = BuddyTalkPhase.IDLE, bubbleVisible = false) }
    }

    private fun scheduleAutoHide(delayMs: Long) {
        autoHideJob?.cancel()
        autoHideJob = scope.launch {
            delay(delayMs)
            if (_state.value.phase == BuddyTalkPhase.IDLE || _state.value.phase == BuddyTalkPhase.ERROR) {
                _state.update { it.copy(bubbleVisible = false) }
            }
        }
    }

    fun release() {
        autoHideJob?.cancel()
        activeAiJob?.cancel()
        voiceEngine.release()
        scope.cancel()
    }
}
