package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buddy.BuddyOverlayService
import com.example.buddy.BuddyOverlayState
import com.example.buddy.BuddySize
import com.example.buddy.BuddyStyle
import com.example.buddy.BuddySuit
import com.example.core.ApiKeyStore
import com.example.core.AppCheckStatus
import com.example.core.CustomApiConfig
import com.example.data.AiPersona
import com.example.data.CallLogEntity
import com.example.data.JarvisAiRepository
import com.example.data.JarvisDatabase
import com.example.data.JarvisPreferences
import com.example.data.LocalCommand
import com.example.data.MessageEntity
import com.example.data.UserSettings
import com.example.ui.components.JarvisVisualState
import com.example.ui.theme.HudTheme
import com.example.voice.CallAlertHelper
import com.example.voice.TelecomCallBridge
import com.example.voice.TelecomCallEvent
import com.example.voice.TelecomCallManager
import com.example.voice.VoiceEngine
import com.example.whatsapp.WhatsAppHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"

enum class JarvisTab { CORE, COMMS, CALLS }

enum class CallPhase { IDLE, RINGING, ACTIVE }

data class CallState(
    val phase: CallPhase = CallPhase.IDLE,
    val topic: String = "Priority Voice Briefing",
    val durationSeconds: Int = 0,
    val isMuted: Boolean = false,
    val isSpeakerEnabled: Boolean = true,
    val liveCaption: String = "",
    val direction: String = "INCOMING_AI",
    val callerName: String = AiPersona.JARVIS.displayName,
    val callerNumber: String = AiPersona.JARVIS.callerNumber,
    val callerPersona: AiPersona = AiPersona.JARVIS,
    val viaNativePhoneApp: Boolean = false
)

data class ScheduledCallback(
    val topic: String,
    val remainingSeconds: Int,
    val totalSeconds: Int
)

data class JarvisUiState(
    val activeTab: JarvisTab = JarvisTab.CORE,
    val visualState: JarvisVisualState = JarvisVisualState.STANDBY,
    val streamingText: String = "",
    val latestReply: String = "All systems nominal. Tap the core or enter a directive to begin.",
    val errorBanner: String? = null,
    val isProcessing: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isSuitMenuOpen: Boolean = false,
    val callState: CallState = CallState(),
    val scheduledCallback: ScheduledCallback? = null,
    val pendingMicAction: Boolean = false,
    val snackMessage: String? = null,
    val isPhoneAccountEnabled: Boolean = false,
    val isWhatsAppInstalled: Boolean = false,
    val isWhatsAppAccessEnabled: Boolean = false
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val database = JarvisDatabase.getInstance(application)
    private val messageDao = database.messageDao()
    private val callLogDao = database.callLogDao()
    private val preferences = JarvisPreferences(application)
    private val apiKeyStore = ApiKeyStore(application)
    private val aiRepository = JarvisAiRepository()
    private val voiceEngine = VoiceEngine(application)
    private val callAlertHelper = CallAlertHelper(application)
    private val telecomCallManager = TelecomCallManager(application)

    val customApiConfig: StateFlow<CustomApiConfig> = apiKeyStore.config

    private var activeAiJob: Job? = null
    private var callbackTimerJob: Job? = null
    private var callDurationJob: Job? = null

    val settings: StateFlow<UserSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    val messages: StateFlow<List<MessageEntity>> = messageDao.observeMessages().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val callLogs: StateFlow<List<CallLogEntity>> = callLogDao.observeCallLogs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val isListening: StateFlow<Boolean> = voiceEngine.isListening
    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val audioLevel: StateFlow<Float> = voiceEngine.audioLevel
    val spectrum: StateFlow<List<Float>> = voiceEngine.spectrum

    private val _uiState = MutableStateFlow(JarvisUiState())
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    init {
        refreshPhoneAccountStatus()
        viewModelScope.launch {
            settings.collect { s ->
                voiceEngine.updateVoiceTuning(
                    rate = s.ttsRate,
                    pitch = s.ttsPitch,
                    persona = s.aiPersona
                )
            }
        }
        viewModelScope.launch {
            TelecomCallBridge.events.collect { event ->
                when (event) {
                    is TelecomCallEvent.Answered -> acceptIncomingCall(fromTelecom = true)
                    is TelecomCallEvent.OutgoingStarted -> startOutgoingContactCall(
                        persona = event.persona,
                        topic = event.topic,
                        fromTelecom = true
                    )
                    is TelecomCallEvent.Rejected -> declineIncomingCall(fromTelecom = true)
                    is TelecomCallEvent.Disconnected -> endActiveCall(fromTelecom = true)
                    is TelecomCallEvent.Failed -> handleTelecomCallFallback()
                }
            }
        }
        viewModelScope.launch {
            isListening.collect { listening ->
                refreshVisualState(listeningOverride = listening)
            }
        }
        viewModelScope.launch {
            isSpeaking.collect { speaking ->
                refreshVisualState(speakingOverride = speaking)
            }
        }
    }

    fun refreshPhoneAccountStatus() {
        val enabled = telecomCallManager.isPhoneAppAccountEnabled()
        val waInstalled = WhatsAppHelper.isWhatsAppInstalled(getApplication())
        val waAccess = WhatsAppHelper.isNotificationAccessEnabled(getApplication())
        _uiState.update {
            it.copy(
                isPhoneAccountEnabled = enabled,
                isWhatsAppInstalled = waInstalled,
                isWhatsAppAccessEnabled = waAccess
            )
        }
    }

    fun openWhatsAppAccessSettings() {
        val opened = WhatsAppHelper.openNotificationAccessSettings(getApplication())
        if (!opened) {
            _uiState.update {
                it.copy(snackMessage = "Open Android Settings > Notification access and enable Jarvis Reborn.")
            }
        }
    }

    fun updateWhatsAppBotNumber(number: String) {
        viewModelScope.launch {
            preferences.updateWhatsAppBotNumber(number)
        }
        _uiState.update {
            it.copy(
                snackMessage = if (number.isBlank()) "WhatsApp bot number cleared."
                else "Saved WhatsApp number: ${number.trim()}"
            )
        }
    }

    fun updateWhatsAppAutoReply(enabled: Boolean) {
        if (enabled && !WhatsAppHelper.isNotificationAccessEnabled(getApplication())) {
            _uiState.update {
                it.copy(snackMessage = "Enable Notification Access first so Jarvis can answer WhatsApp messages.")
            }
            openWhatsAppAccessSettings()
            return
        }
        viewModelScope.launch {
            preferences.updateWhatsAppAutoReply(enabled)
        }
    }

    fun updateWhatsAppReadAloud(enabled: Boolean) {
        if (enabled && !WhatsAppHelper.isNotificationAccessEnabled(getApplication())) {
            _uiState.update {
                it.copy(snackMessage = "Enable Notification Access first so Jarvis can read WhatsApp alerts aloud.")
            }
            openWhatsAppAccessSettings()
            return
        }
        viewModelScope.launch {
            preferences.updateWhatsAppReadAloud(enabled)
        }
    }

    fun openWhatsAppChat(number: String) {
        val target = number.ifBlank { settings.value.whatsappBotNumber }
        val ok = WhatsAppHelper.openWhatsAppChat(getApplication(), target)
        if (!ok) {
            _uiState.update {
                it.copy(snackMessage = "Enter a real WhatsApp phone number (with country code) first.")
            }
        }
    }

    fun shareLatestReplyToWhatsApp() {
        val reply = _uiState.value.latestReply
        val ok = WhatsAppHelper.shareReplyToWhatsApp(getApplication(), reply)
        if (!ok) {
            _uiState.update {
                it.copy(snackMessage = "No reply available to share yet.")
            }
        }
    }

    private fun handleTelecomCallFallback() {
        val current = _uiState.value.callState
        if (current.phase == CallPhase.RINGING && current.viaNativePhoneApp) {
            _uiState.update {
                it.copy(
                    callState = current.copy(
                        viaNativePhoneApp = false,
                        liveCaption = "Incoming voice call from ${current.callerNumber}…"
                    )
                )
            }
            callAlertHelper.startRinging(settings.value.hapticsEnabled)
        }
    }

    fun openPhoneAccountSettings() {
        val opened = telecomCallManager.openCallingAccountSettings()
        if (!opened) {
            _uiState.update {
                it.copy(snackMessage = "Open Phone app > Settings > Calling accounts to enable Jarvis Reborn Network.")
            }
        }
    }

    private fun refreshVisualState(
        listeningOverride: Boolean? = null,
        speakingOverride: Boolean? = null
    ) {
        val current = _uiState.value
        val listening = listeningOverride ?: isListening.value
        val speaking = speakingOverride ?: isSpeaking.value
        val next = when {
            current.callState.phase == CallPhase.RINGING -> JarvisVisualState.RINGING
            current.callState.phase == CallPhase.ACTIVE -> when {
                current.isProcessing -> JarvisVisualState.THINKING
                speaking -> JarvisVisualState.SPEAKING
                listening -> JarvisVisualState.LISTENING
                else -> JarvisVisualState.IN_CALL
            }
            listening -> JarvisVisualState.LISTENING
            current.isProcessing -> JarvisVisualState.THINKING
            speaking -> JarvisVisualState.SPEAKING
            current.errorBanner != null -> JarvisVisualState.ERROR
            else -> JarvisVisualState.STANDBY
        }
        if (current.visualState != next) {
            _uiState.update { it.copy(visualState = next) }
        }
    }

    fun selectTab(tab: JarvisTab) {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun openSettings(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    fun openSuitMenu(open: Boolean) {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        _uiState.update { it.copy(isSuitMenuOpen = open) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorBanner = null) }
        refreshVisualState()
    }

    fun consumeSnackMessage() {
        _uiState.update { it.copy(snackMessage = null) }
    }

    fun postNotice(message: String) {
        _uiState.update { it.copy(snackMessage = message) }
    }

    fun toggleListening() {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        if (isListening.value) {
            voiceEngine.stopListening()
            return
        }
        if (isSpeaking.value) {
            voiceEngine.stopSpeaking(invokeCallback = false)
            return
        }
        startVoiceCapture(isDuringCall = _uiState.value.callState.phase == CallPhase.ACTIVE)
    }

    fun startVoiceCapture(isDuringCall: Boolean = false) {
        _uiState.update { it.copy(errorBanner = null) }
        voiceEngine.startListening(
            onResult = { transcript ->
                if (transcript.isNotBlank()) {
                    submitPrompt(transcript, fromCall = isDuringCall)
                }
            },
            onError = { message, unavailable ->
                if (unavailable) {
                    _uiState.update { it.copy(snackMessage = message) }
                } else {
                    _uiState.update { it.copy(snackMessage = message) }
                }
                refreshVisualState()
            }
        )
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking(invokeCallback = false)
        refreshVisualState()
    }

    fun replayMessage(text: String) {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        voiceEngine.speak(text)
    }

    fun submitPrompt(rawInput: String, fromCall: Boolean = false) {
        val prompt = rawInput.trim()
        if (prompt.isEmpty()) return

        voiceEngine.stopListening()
        _uiState.update { it.copy(errorBanner = null, streamingText = "") }

        viewModelScope.launch {
            val savedUser = messageDao.insert(
                MessageEntity(role = "user", text = prompt, isFromCall = fromCall)
            )
            Log.d(TAG, "Logged user message id=$savedUser")

            // Check direct natural-language device actions first
            val localCmd = aiRepository.detectLocalCommand(prompt, settings.value.phoneNumber)
            when (localCmd) {
                is LocalCommand.ScheduleCallback -> {
                    scheduleCallback(localCmd.delaySeconds, localCmd.topic)
                    val ack = if (localCmd.delaySeconds <= 3) {
                        "Right away, ${settings.value.userName}. Routing an incoming voice call to your HUD now."
                    } else {
                        "Understood, ${settings.value.userName}. I will call you in ${formatHumanDelay(localCmd.delaySeconds)} regarding ${localCmd.topic}."
                    }
                    persistAndSpeakJarvisReply(ack, fromCall = fromCall, continueCallLoop = false)
                    return@launch
                }
                is LocalCommand.SwitchTheme -> {
                    preferences.updateHudTheme(localCmd.theme)
                    val ack = "Holographic signature recalibrated to ${localCmd.theme.displayName}, ${settings.value.userName}."
                    persistAndSpeakJarvisReply(ack, fromCall = fromCall, continueCallLoop = fromCall)
                    return@launch
                }
                is LocalCommand.SwitchPersona -> {
                    selectPersona(localCmd.persona, speakGreeting = true)
                    return@launch
                }
                is LocalCommand.DialNumber -> {
                    val opened = callAlertHelper.openSystemDialer(localCmd.number)
                    if (opened) {
                        callLogDao.insert(
                            CallLogEntity(
                                topic = "Dial ${localCmd.number}",
                                direction = "SYSTEM_DIAL",
                                status = "DIALED"
                            )
                        )
                    }
                    val ack = if (opened) {
                        "Opening the system dialer for ${localCmd.number}."
                    } else {
                        "I could not launch the phone dialer on this device."
                    }
                    persistAndSpeakJarvisReply(ack, fromCall = fromCall, continueCallLoop = false)
                    return@launch
                }
                LocalCommand.ClearLog -> {
                    clearTranscript()
                    return@launch
                }
                null -> Unit
            }

            // Stream genuine Gemini AI response via Firebase AI Logic
            activeAiJob?.cancel()
            activeAiJob = launch {
                _uiState.update { it.copy(isProcessing = true, streamingText = "") }
                refreshVisualState()
                try {
                    val historySnapshot = messages.value.filter { it.id != savedUser }
                    val fullText = aiRepository.sendMessageStream(
                        userName = settings.value.userName,
                        persona = settings.value.aiPersona,
                        history = historySnapshot,
                        prompt = prompt,
                        customApiConfig = apiKeyStore.config.value,
                        onChunk = { accumulated ->
                            _uiState.update {
                                it.copy(
                                    streamingText = accumulated,
                                    latestReply = accumulated,
                                    callState = if (fromCall) it.callState.copy(liveCaption = accumulated) else it.callState
                                )
                            }
                        }
                    )
                    if (fullText.isNotBlank()) {
                        persistAndSpeakJarvisReply(
                            text = fullText,
                            fromCall = fromCall,
                            continueCallLoop = fromCall && settings.value.handsFreeCallLoop
                        )
                    } else {
                        handleAiError("Model returned an empty response.", fromCall)
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.e(TAG, "AI generation timed out after fallback", e)
                    handleAiError("Neural link timed out. Please try again.", fromCall)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "AI generation error", e)
                    val rawMsg = e.localizedMessage?.trim().orEmpty()
                    val displayMsg = when {
                        apiKeyStore.config.value.isEnabled ->
                            "Custom API key error: ${rawMsg.ifBlank { "Request failed." }}"
                        rawMsg.contains("Default FirebaseApp is not initialized", ignoreCase = true) ->
                            "Add your own Gemini API key in Settings, or include app/google-services.json when rebuilding."
                        rawMsg.contains("app check", ignoreCase = true) ||
                            rawMsg.contains("403") ->
                            "Firebase App Check error [${AppCheckStatus.activeProviderLabel}]: ${rawMsg.ifBlank { "Request blocked." }} Open Settings to add your own API key or copy your phone's debug token."
                        rawMsg.isNotBlank() -> rawMsg
                        else -> "Unable to reach Jarvis core."
                    }
                    handleAiError(displayMsg, fromCall)
                } finally {
                    _uiState.update { it.copy(isProcessing = false, streamingText = "") }
                    refreshVisualState()
                }
            }
        }
    }

    private suspend fun persistAndSpeakJarvisReply(
        text: String,
        fromCall: Boolean,
        continueCallLoop: Boolean,
        flush: Boolean = true
    ) {
        val persona = if (fromCall) _uiState.value.callState.callerPersona else settings.value.aiPersona
        messageDao.insert(
            MessageEntity(
                role = "jarvis",
                text = text,
                isFromCall = fromCall,
                personaName = persona.displayName
            )
        )
        _uiState.update {
            it.copy(
                latestReply = text,
                streamingText = "",
                isProcessing = false,
                callState = if (fromCall) it.callState.copy(liveCaption = text) else it.callState
            )
        }
        val shouldSpeak = if (fromCall) {
            _uiState.value.callState.isSpeakerEnabled
        } else {
            settings.value.autoSpeak
        }
        if (shouldSpeak) {
            voiceEngine.speak(text, flush = flush) {
                if (continueCallLoop &&
                    _uiState.value.callState.phase == CallPhase.ACTIVE &&
                    !_uiState.value.callState.isMuted
                ) {
                    startVoiceCapture(isDuringCall = true)
                }
            }
        } else if (continueCallLoop &&
            _uiState.value.callState.phase == CallPhase.ACTIVE &&
            !_uiState.value.callState.isMuted
        ) {
            startVoiceCapture(isDuringCall = true)
        }
        refreshVisualState()
    }

    private suspend fun handleAiError(message: String, fromCall: Boolean) {
        messageDao.insert(
            MessageEntity(
                role = "jarvis",
                text = message,
                isFromCall = fromCall,
                isError = true,
                personaName = settings.value.aiPersona.displayName
            )
        )
        _uiState.update {
            it.copy(
                errorBanner = message,
                latestReply = message,
                isProcessing = false,
                streamingText = "",
                callState = if (fromCall) it.callState.copy(liveCaption = message) else it.callState
            )
        }
        refreshVisualState()
    }

    // ---- Callback & Incoming Call System ----

    fun triggerIncomingCallNow(topic: String = "Priority Voice Briefing") {
        val cleanTopic = topic.trim().ifBlank { "Priority Voice Briefing" }
        callbackTimerJob?.cancel()
        callbackTimerJob = null
        _uiState.update { it.copy(scheduledCallback = null) }
        launchRingingState(cleanTopic, direction = "INCOMING_AI")
    }

    fun scheduleCallback(delaySeconds: Int, topic: String = "Priority Voice Briefing") {
        val safeDelay = delaySeconds.coerceIn(1, 3600)
        val cleanTopic = topic.trim().ifBlank { "Priority Voice Briefing" }
        callbackTimerJob?.cancel()
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)

        if (safeDelay <= 1) {
            launchRingingState(cleanTopic, direction = "SCHEDULED_AI")
            return
        }

        _uiState.update {
            it.copy(
                scheduledCallback = ScheduledCallback(
                    topic = cleanTopic,
                    remainingSeconds = safeDelay,
                    totalSeconds = safeDelay
                ),
                snackMessage = "Callback armed for ${formatHumanDelay(safeDelay)}"
            )
        }

        callbackTimerJob = viewModelScope.launch {
            var remaining = safeDelay
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                _uiState.update { state ->
                    state.copy(
                        scheduledCallback = state.scheduledCallback?.copy(remainingSeconds = remaining)
                    )
                }
            }
            _uiState.update { it.copy(scheduledCallback = null) }
            launchRingingState(cleanTopic, direction = "SCHEDULED_AI")
        }
    }

    fun cancelScheduledCallback() {
        callbackTimerJob?.cancel()
        callbackTimerJob = null
        val prev = _uiState.value.scheduledCallback
        _uiState.update {
            it.copy(
                scheduledCallback = null,
                snackMessage = "Callback cancelled"
            )
        }
        if (prev != null) {
            viewModelScope.launch {
                callLogDao.insert(
                    CallLogEntity(
                        topic = prev.topic,
                        direction = "SCHEDULED_AI",
                        status = "CANCELLED"
                    )
                )
            }
        }
    }

    private fun launchRingingState(topic: String, direction: String) {
        val persona = settings.value.aiPersona
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking(invokeCallback = false)
        voiceEngine.updateVoiceTuning(
            rate = settings.value.ttsRate,
            pitch = settings.value.ttsPitch,
            persona = persona
        )

        // Dispatch through Android Telecom framework (opens native Phone app when enabled!)
        val handedToNativePhone = telecomCallManager.placeIncomingTelecomCall(persona, topic)

        _uiState.update {
            it.copy(
                callState = CallState(
                    phase = CallPhase.RINGING,
                    topic = topic,
                    durationSeconds = 0,
                    isMuted = false,
                    isSpeakerEnabled = true,
                    liveCaption = if (handedToNativePhone) {
                        "Ringing in your Phone app (${persona.callerNumber})…"
                    } else {
                        "Incoming voice call from ${persona.callerNumber}…"
                    },
                    direction = direction,
                    callerName = persona.displayName,
                    callerNumber = persona.callerNumber,
                    callerPersona = persona,
                    viaNativePhoneApp = handedToNativePhone
                )
            )
        }
        refreshVisualState()
        if (!handedToNativePhone) {
            callAlertHelper.startRinging(settings.value.hapticsEnabled)
        }
        callAlertHelper.postIncomingCallNotification(
            callerName = persona.displayName,
            callerNumber = persona.callerNumber,
            topic = topic
        )
    }

    fun acceptIncomingCall(fromTelecom: Boolean = false) {
        val currentCall = _uiState.value.callState
        if (currentCall.phase == CallPhase.ACTIVE) return
        val persona = currentCall.callerPersona

        callAlertHelper.stopRinging()
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        if (!fromTelecom) {
            TelecomCallBridge.markActive()
        }
        voiceEngine.setCallAudioMode(inCall = true)
        voiceEngine.updateVoiceTuning(
            rate = persona.defaultRate,
            pitch = persona.defaultPitch,
            persona = persona
        )

        _uiState.update {
            it.copy(
                callState = currentCall.copy(
                    phase = CallPhase.ACTIVE,
                    durationSeconds = 0,
                    liveCaption = persona.callOpeningLine
                )
            )
        }
        refreshVisualState()

        callDurationJob?.cancel()
        callDurationJob = viewModelScope.launch {
            while (_uiState.value.callState.phase == CallPhase.ACTIVE) {
                delay(1_000L)
                _uiState.update { s ->
                    s.copy(callState = s.callState.copy(durationSeconds = s.callState.durationSeconds + 1))
                }
            }
        }

        val hasCustomTopic = currentCall.topic.isNotBlank() &&
            currentCall.topic != "Priority Voice Briefing" &&
            currentCall.topic != "Contact Call"

        // Immediately speak this AI's distinct opening voice line so EVERY AI always has a voice on answer!
        voiceEngine.speak(persona.callOpeningLine, flush = true) {
            if (!hasCustomTopic &&
                _uiState.value.callState.phase == CallPhase.ACTIVE &&
                settings.value.handsFreeCallLoop &&
                !_uiState.value.callState.isMuted
            ) {
                startVoiceCapture(isDuringCall = true)
            }
        }

        // Queue a dynamic Gemini briefing follow-up right after the opening line when a custom topic is entered
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            if (hasCustomTopic) {
                _uiState.update { it.copy(isProcessing = true) }
                refreshVisualState()
                try {
                    val greeting = aiRepository.generateCallGreeting(
                        userName = settings.value.userName,
                        persona = persona,
                        topic = currentCall.topic,
                        customApiConfig = apiKeyStore.config.value,
                        onChunk = { partial ->
                            _uiState.update { s ->
                                s.copy(callState = s.callState.copy(liveCaption = partial))
                            }
                        }
                    )
                    if (greeting.isNotBlank() && _uiState.value.callState.phase == CallPhase.ACTIVE) {
                        persistAndSpeakJarvisReply(
                            text = greeting,
                            fromCall = true,
                            continueCallLoop = settings.value.handsFreeCallLoop,
                            flush = false
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Optional Gemini call briefing unavailable: ${e.message}")
                    _uiState.update {
                        it.copy(
                            callState = it.callState.copy(
                                liveCaption = "${persona.callOpeningLine} (Live briefing offline)"
                            )
                        )
                    }
                } finally {
                    _uiState.update { it.copy(isProcessing = false) }
                    refreshVisualState()
                }
            }
        }
    }

    fun declineIncomingCall(fromTelecom: Boolean = false) {
        val prev = _uiState.value.callState
        callAlertHelper.stopRinging()
        callDurationJob?.cancel()
        activeAiJob?.cancel()
        voiceEngine.stopSpeaking(invokeCallback = false)
        voiceEngine.setCallAudioMode(inCall = false)
        if (!fromTelecom) {
            TelecomCallBridge.hangUp(android.telecom.DisconnectCause.REJECTED)
        }
        _uiState.update { it.copy(callState = CallState()) }
        refreshVisualState()
        viewModelScope.launch {
            callLogDao.insert(
                CallLogEntity(
                    topic = "${prev.callerName}: ${prev.topic}",
                    direction = prev.direction,
                    status = "DECLINED",
                    durationSeconds = 0
                )
            )
        }
    }

    fun endActiveCall(fromTelecom: Boolean = false) {
        val prev = _uiState.value.callState
        callAlertHelper.stopRinging()
        callDurationJob?.cancel()
        activeAiJob?.cancel()
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking(invokeCallback = false)
        voiceEngine.setCallAudioMode(inCall = false)
        if (!fromTelecom) {
            TelecomCallBridge.hangUp(android.telecom.DisconnectCause.LOCAL)
        }
        _uiState.update {
            it.copy(
                callState = CallState(),
                isProcessing = false,
                streamingText = "",
                snackMessage = "Call with ${prev.callerName} ended (${prev.durationSeconds}s)"
            )
        }
        refreshVisualState()
        viewModelScope.launch {
            callLogDao.insert(
                CallLogEntity(
                    topic = "${prev.callerName}: ${prev.topic}",
                    direction = prev.direction,
                    status = "COMPLETED",
                    durationSeconds = prev.durationSeconds
                )
            )
        }
    }

    fun toggleCallMute() {
        val nextMuted = !_uiState.value.callState.isMuted
        if (nextMuted) {
            voiceEngine.stopListening()
        }
        _uiState.update { it.copy(callState = it.callState.copy(isMuted = nextMuted)) }
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
    }

    fun toggleCallSpeaker() {
        val nextSpeaker = !_uiState.value.callState.isSpeakerEnabled
        if (!nextSpeaker) {
            voiceEngine.stopSpeaking(invokeCallback = false)
        }
        _uiState.update { it.copy(callState = it.callState.copy(isSpeakerEnabled = nextSpeaker)) }
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
    }

    fun handleNotificationCallIntent(
        topic: String?,
        autoAccept: Boolean,
        isOutgoingContactCall: Boolean = false,
        personaName: String? = null
    ) {
        val resolvedTopic = topic?.takeIf { it.isNotBlank() } ?: if (isOutgoingContactCall) {
            "Contact Call"
        } else {
            "Priority Voice Briefing"
        }
        if (isOutgoingContactCall) {
            val persona = AiPersona.fromName(personaName)
            startOutgoingContactCall(persona, resolvedTopic, fromTelecom = true)
            return
        }
        if (_uiState.value.callState.phase == CallPhase.IDLE) {
            launchRingingState(resolvedTopic, direction = "SCHEDULED_AI")
        }
        if (autoAccept) {
            acceptIncomingCall()
        }
    }

    fun startOutgoingContactCall(
        persona: AiPersona,
        topic: String = "Contact Call",
        fromTelecom: Boolean = false
    ) {
        val current = _uiState.value.callState
        if (current.phase == CallPhase.ACTIVE && current.callerPersona == persona) return

        viewModelScope.launch {
            preferences.selectPersona(persona)
        }
        _uiState.update {
            it.copy(
                callState = CallState(
                    phase = CallPhase.RINGING,
                    topic = topic,
                    durationSeconds = 0,
                    isMuted = false,
                    isSpeakerEnabled = true,
                    liveCaption = "Connecting to ${persona.displayName} (${persona.callerNumber})…",
                    direction = "OUTGOING_CONTACT",
                    callerName = persona.displayName,
                    callerNumber = persona.callerNumber,
                    callerPersona = persona,
                    viaNativePhoneApp = fromTelecom
                )
            )
        }
        acceptIncomingCall(fromTelecom = fromTelecom)
    }

    fun savePersonaContact(persona: AiPersona) {
        val ok = callAlertHelper.savePersonaContact(persona)
        _uiState.update {
            it.copy(
                snackMessage = if (ok) {
                    "Save ${persona.displayName} (${persona.callerNumber}) — then call with Jarvis Reborn Network."
                } else {
                    "Contacts app is unavailable on this device."
                }
            )
        }
    }

    fun openSystemDialer(number: String) {
        val target = number.ifBlank { settings.value.phoneNumber }
        val ok = callAlertHelper.openSystemDialer(target)
        if (ok) {
            viewModelScope.launch {
                callLogDao.insert(
                    CallLogEntity(
                        topic = if (target.isBlank()) "System Phone Dialer" else "Dial $target",
                        direction = "SYSTEM_DIAL",
                        status = "DIALED"
                    )
                )
            }
        } else {
            _uiState.update { it.copy(snackMessage = "Phone dialer app is unavailable.") }
        }
    }

    // ---- Transcript & Settings ----

    fun clearTranscript() {
        viewModelScope.launch {
            messageDao.clearAll()
            _uiState.update {
                it.copy(
                    latestReply = "Transcript cleared. Ready for your next directive, ${settings.value.userName}.",
                    errorBanner = null,
                    snackMessage = "Transcript cleared"
                )
            }
        }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch { preferences.updateUserName(name) }
    }

    fun updatePhoneNumber(phone: String) {
        viewModelScope.launch { preferences.updatePhoneNumber(phone) }
    }

    fun saveCustomApiKey(apiKey: String, modelOverride: String) {
        val ok = apiKeyStore.save(apiKey, modelOverride)
        _uiState.update {
            it.copy(
                errorBanner = null,
                snackMessage = when {
                    !ok -> "Could not encrypt and save API key on this device."
                    apiKey.isBlank() -> "Custom API key cleared — using Firebase AI Logic."
                    else -> "Custom API key saved securely on this device."
                }
            )
        }
        refreshVisualState()
    }

    fun clearCustomApiKey() {
        apiKeyStore.clear()
        _uiState.update {
            it.copy(
                errorBanner = null,
                snackMessage = "Custom API key removed — using Firebase AI Logic."
            )
        }
        refreshVisualState()
    }

    fun updateHudTheme(theme: HudTheme) {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        viewModelScope.launch {
            preferences.updateHudTheme(theme)
            syncRunningBuddyOverlay(themeOverride = theme)
        }
    }

    fun updateBuddyStyle(style: BuddyStyle) {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        viewModelScope.launch {
            preferences.updateBuddyStyle(style)
            syncRunningBuddyOverlay(styleOverride = style)
        }
    }

    fun updateBuddySuit(suit: BuddySuit) {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        viewModelScope.launch {
            preferences.updateBuddySuit(suit)
            syncRunningBuddyOverlay(suitOverride = suit)
            _uiState.update { it.copy(snackMessage = "Suit equipped: ${suit.displayName}") }
        }
    }

    fun updateBuddySize(size: BuddySize) {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        viewModelScope.launch {
            preferences.updateBuddySize(size)
            syncRunningBuddyOverlay(sizeOverride = size)
        }
    }

    private fun syncRunningBuddyOverlay(
        styleOverride: BuddyStyle? = null,
        suitOverride: BuddySuit? = null,
        sizeOverride: BuddySize? = null,
        themeOverride: HudTheme? = null,
        personaOverride: AiPersona? = null
    ) {
        if (!BuddyOverlayState.isRunning.value) return
        val s = settings.value
        val resolvedTheme = themeOverride ?: s.hudTheme
        val resolvedPersona = personaOverride ?: s.aiPersona
        BuddyOverlayService.startOrUpdate(
            context = getApplication(),
            style = styleOverride ?: s.buddyStyle,
            suit = suitOverride ?: s.buddySuit,
            size = sizeOverride ?: s.buddySize,
            accentColor = resolvedTheme.primary.toArgb(),
            personaName = resolvedPersona.displayName,
            isUpdateOnly = true
        )
    }

    fun updateTtsRate(rate: Float) {
        viewModelScope.launch { preferences.updateTtsRate(rate) }
    }

    fun updateTtsPitch(pitch: Float) {
        viewModelScope.launch { preferences.updateTtsPitch(pitch) }
    }

    fun updateAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { preferences.updateAutoSpeak(enabled) }
    }

    fun updateHandsFreeCallLoop(enabled: Boolean) {
        viewModelScope.launch { preferences.updateHandsFreeCallLoop(enabled) }
    }

    fun updateHaptics(enabled: Boolean) {
        viewModelScope.launch { preferences.updateHaptics(enabled) }
    }

    fun selectPersona(persona: AiPersona, speakGreeting: Boolean = true) {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        viewModelScope.launch {
            preferences.selectPersona(persona)
            syncRunningBuddyOverlay(
                themeOverride = persona.defaultTheme,
                personaOverride = persona
            )
            voiceEngine.updateVoiceTuning(
                rate = persona.defaultRate,
                pitch = persona.defaultPitch,
                persona = persona
            )
            _uiState.update {
                it.copy(
                    latestReply = persona.standbyGreeting,
                    errorBanner = null,
                    snackMessage = "${persona.displayName} online (${persona.callerNumber})"
                )
            }
            if (speakGreeting && settings.value.autoSpeak) {
                voiceEngine.speak(persona.standbyGreeting)
            }
        }
    }

    fun previewPersonaVoice(persona: AiPersona) {
        callAlertHelper.pulseClick(settings.value.hapticsEnabled)
        voiceEngine.speakAsPersona(persona, persona.callOpeningLine)
    }

    fun testVoice() {
        val persona = settings.value.aiPersona
        voiceEngine.speakAsPersona(persona, persona.callOpeningLine)
    }

    private fun formatHumanDelay(seconds: Int): String {
        return when {
            seconds < 60 -> "$seconds seconds"
            seconds % 60 == 0 -> "${seconds / 60} ${if (seconds == 60) "minute" else "minutes"}"
            else -> "${seconds / 60}m ${seconds % 60}s"
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeAiJob?.cancel()
        callbackTimerJob?.cancel()
        callDurationJob?.cancel()
        callAlertHelper.stopRinging()
        voiceEngine.release()
    }
}
