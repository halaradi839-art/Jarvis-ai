package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.AiPersona
import com.example.data.VoiceGender
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "VoiceEngine"
private const val SPECTRUM_BANDS = 32

class VoiceEngine(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechPulseJob: Job? = null

    private var currentSpeechRate = AiPersona.JARVIS.defaultRate
    private var currentSpeechPitch = AiPersona.JARVIS.defaultPitch
    private var currentPersona: AiPersona = AiPersona.JARVIS
    private var pendingUtterance: Pair<String, (() -> Unit)?>? = null

    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onSpeechError: ((String, Boolean) -> Unit)? = null
    private var onSpeakCompleted: (() -> Unit)? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _spectrum = MutableStateFlow(List(SPECTRUM_BANDS) { 0.08f })
    val spectrum: StateFlow<List<Float>> = _spectrum.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                _isSpeaking.value = true
                                startSpeechSpectrumPulse()
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                finishSpeaking(invokeCallback = true)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                finishSpeaking(invokeCallback = false)
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post {
                                finishSpeaking(invokeCallback = false)
                            }
                        }
                    })
                    ttsReady = true
                    applyPersonaVoice(currentPersona, currentSpeechRate, currentSpeechPitch)
                    Log.d(TAG, "TextToSpeech initialized with ${engine.voices?.size ?: 0} voices.")
                    pendingUtterance?.let { (text, cb) ->
                        pendingUtterance = null
                        speakInternal(text, queueMode = TextToSpeech.QUEUE_FLUSH, onDone = cb)
                    }
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech engine", e)
        }
    }

    fun updateVoiceTuning(
        rate: Float,
        pitch: Float,
        persona: AiPersona = currentPersona
    ) {
        currentSpeechRate = rate.coerceIn(0.7f, 1.4f)
        currentSpeechPitch = pitch.coerceIn(0.7f, 1.3f)
        currentPersona = persona
        if (ttsReady) {
            applyPersonaVoice(persona, currentSpeechRate, currentSpeechPitch)
        }
    }

    fun setCallAudioMode(inCall: Boolean) {
        val engine = tts ?: return
        val usage = if (inCall) AudioAttributes.USAGE_VOICE_COMMUNICATION else AudioAttributes.USAGE_ASSISTANT
        try {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unable to update TTS audio attributes", e)
        }
    }

    /**
     * Picks the closest accent- and gender-matched installed Android TTS voice for
     * each AI persona so Jarvis (British male), Friday (Irish female), Edith (crisp US female),
     * Dum-E (low workshop bot), Karen (warm US female), and Veronica (British female)
     * sound genuinely distinct using built-in device voices.
     */
    private fun applyPersonaVoice(persona: AiPersona, rate: Float, pitch: Float) {
        val engine = tts ?: return
        try {
            val englishVoices = engine.voices.orEmpty()
                .filter { !it.isNetworkConnectionRequired && it.locale.language.equals("en", ignoreCase = true) }
                .sortedWith(compareByDescending<Voice> { it.quality }.thenBy { it.name })

            val femaleTokens = listOf(
                "gba", "gbc", "fis", "sfg", "tpf", "tpc", "iob", "iof", "f0",
                "wavenet-a", "wavenet-c", "wavenet-e", "wavenet-f",
                "neural2-c", "neural2-e", "neural2-f", "studio-o",
                "samantha", "karen", "moira", "fiona", "serena", "kate",
                "martha", "victoria", "tessa", "amy", "emma"
            )
            val maleTokens = listOf(
                "gbb", "gbd", "rjs", "iom", "iol", "iog", "tpd", "m0",
                "wavenet-b", "wavenet-d", "neural2-d", "neural2-j", "studio-q",
                "daniel", "oliver", "arthur", "alex", "tom", "fred", "george", "james"
            )
            val femaleWordRegex = Regex("""\bfemale\b""")
            val maleWordRegex = Regex("""\bmale\b""")

            fun matchesGender(voice: Voice): Boolean {
                val combined = "${voice.name} ${voice.features.orEmpty().joinToString(" ")}"
                    .lowercase(Locale.ROOT)
                val isFemale = femaleWordRegex.containsMatchIn(combined) ||
                    (femaleTokens.any { it in combined } && !maleWordRegex.containsMatchIn(combined))
                val isMale = maleWordRegex.containsMatchIn(combined) ||
                    (maleTokens.any { it in combined } && !femaleWordRegex.containsMatchIn(combined))
                return when (persona.voiceGender) {
                    VoiceGender.FEMALE -> isFemale
                    VoiceGender.MALE -> isMale
                }
            }

            var chosen: Voice? = null
            for (country in persona.preferredCountryCodes) {
                val countryVoices = englishVoices.filter {
                    it.locale.country.equals(country, ignoreCase = true)
                }
                val matched = countryVoices.filter(::matchesGender)
                if (matched.isNotEmpty()) {
                    chosen = matched[persona.voiceSlot % matched.size]
                    break
                }
            }

            if (chosen == null) {
                val anyGenderMatch = englishVoices.filter(::matchesGender)
                if (anyGenderMatch.isNotEmpty()) {
                    chosen = anyGenderMatch[persona.voiceSlot % anyGenderMatch.size]
                }
            }

            if (chosen == null) {
                val fallbackCountry = persona.preferredCountryCodes
                    .firstNotNullOfOrNull { country ->
                        englishVoices.filter { it.locale.country.equals(country, ignoreCase = true) }
                            .takeIf { it.isNotEmpty() }
                    }
                    ?: englishVoices
                if (fallbackCountry.isNotEmpty()) {
                    chosen = fallbackCountry[persona.voiceSlot % fallbackCountry.size]
                }
            }

            if (chosen != null) {
                engine.voice = chosen
                Log.d(TAG, "Assigned voice '${chosen.name}' (${chosen.locale}, q=${chosen.quality}) for ${persona.displayName}")
            } else {
                val desiredLocale = when (persona.preferredCountryCodes.firstOrNull()) {
                    "IE" -> Locale("en", "IE")
                    "GB" -> Locale.UK
                    else -> Locale.US
                }
                val res = engine.setLanguage(desiredLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val ukFallback = if (persona.preferredCountryCodes.contains("GB")) {
                        engine.setLanguage(Locale.UK)
                    } else {
                        TextToSpeech.LANG_NOT_SUPPORTED
                    }
                    if (ukFallback == TextToSpeech.LANG_MISSING_DATA || ukFallback == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.US)
                    }
                }
            }
            engine.setSpeechRate(rate)
            engine.setPitch(pitch)
        } catch (e: Exception) {
            Log.w(TAG, "Error selecting voice for ${persona.displayName}", e)
            engine.setSpeechRate(rate)
            engine.setPitch(pitch)
        }
    }

    fun isRecognitionAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(context)
    } catch (e: Exception) {
        false
    }

    fun startListening(
        onResult: (String) -> Unit,
        onError: (message: String, unavailable: Boolean) -> Unit
    ) {
        mainHandler.post {
            stopSpeaking(invokeCallback = false)
            onFinalTranscript = onResult
            onSpeechError = onError

            if (!isRecognitionAvailable()) {
                _isListening.value = false
                onError("On-device speech recognition is unavailable right now.", true)
                return@post
            }

            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).also { sr ->
                        sr.setRecognitionListener(createListener())
                    }
                }
                _partialTranscript.value = ""
                _isListening.value = true

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "startListening failed", e)
                _isListening.value = false
                resetLevels()
                onError("Could not start microphone listener.", true)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (e: Exception) {
                Log.w(TAG, "stopListening exception", e)
            }
            _isListening.value = false
            _partialTranscript.value = ""
            resetLevels()
        }
    }

    fun speak(
        text: String,
        flush: Boolean = true,
        onDone: (() -> Unit)? = null
    ) {
        mainHandler.post {
            val sanitized = text
                .replace(Regex("""[*_`#]+"""), "")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (sanitized.isBlank()) {
                onDone?.invoke()
                return@post
            }
            if (!ttsReady) {
                pendingUtterance = sanitized to onDone
                return@post
            }
            speakInternal(
                text = sanitized,
                queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                onDone = onDone
            )
        }
    }

    private fun speakInternal(text: String, queueMode: Int, onDone: (() -> Unit)?) {
        onSpeakCompleted = onDone
        try {
            val utteranceId = UUID.randomUUID().toString()
            applyPersonaVoice(currentPersona, currentSpeechRate, currentSpeechPitch)
            tts?.speak(text, queueMode, null, utteranceId)
        } catch (e: Exception) {
            Log.e(TAG, "TTS speak failed", e)
            finishSpeaking(invokeCallback = true)
        }
    }

    fun speakAsPersona(persona: AiPersona, text: String, onDone: (() -> Unit)? = null) {
        updateVoiceTuning(
            rate = persona.defaultRate,
            pitch = persona.defaultPitch,
            persona = persona
        )
        speak(text, flush = true, onDone = onDone)
    }

    fun stopSpeaking(invokeCallback: Boolean = false) {
        mainHandler.post {
            pendingUtterance = null
            try {
                tts?.stop()
            } catch (e: Exception) {
                Log.w(TAG, "TTS stop failed", e)
            }
            finishSpeaking(invokeCallback)
        }
    }

    private fun finishSpeaking(invokeCallback: Boolean) {
        speechPulseJob?.cancel()
        speechPulseJob = null
        _isSpeaking.value = false
        resetLevels()
        val cb = onSpeakCompleted
        onSpeakCompleted = null
        if (invokeCallback) {
            cb?.invoke()
        }
    }

    private fun startSpeechSpectrumPulse() {
        speechPulseJob?.cancel()
        speechPulseJob = scope.launch {
            var phase = 0.0
            while (_isSpeaking.value) {
                phase += 0.24
                val envelope = (0.42 + 0.34 * sin(phase * 1.3) + 0.18 * sin(phase * 2.9)).toFloat()
                    .coerceIn(0.18f, 0.95f)
                _audioLevel.value = envelope
                _spectrum.value = List(SPECTRUM_BANDS) { idx ->
                    val wave = abs(sin(phase * 1.6 + idx * 0.42)).toFloat()
                    val harmonic = abs(sin(phase * 0.9 - idx * 0.25)).toFloat()
                    (0.12f + (wave * 0.65f + harmonic * 0.35f) * envelope).coerceIn(0.08f, 1f)
                }
                delay(45L)
            }
        }
    }

    private fun updateLevelsFromRms(rmsdB: Float) {
        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        _audioLevel.value = normalized
        val phase = System.nanoTime() / 1.0e8
        _spectrum.value = List(SPECTRUM_BANDS) { idx ->
            val mod = abs(sin(phase + idx * 0.55)).toFloat()
            val edge = 1f - abs((idx - SPECTRUM_BANDS / 2f) / (SPECTRUM_BANDS / 2f)) * 0.45f
            (0.08f + normalized * (0.35f + 0.65f * mod) * edge).coerceIn(0.08f, 1f)
        }
    }

    private fun resetLevels() {
        _audioLevel.value = 0f
        _spectrum.value = List(SPECTRUM_BANDS) { 0.08f }
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            updateLevelsFromRms(rmsdB)
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _isListening.value = false
            resetLevels()
        }

        override fun onError(error: Int) {
            _isListening.value = false
            resetLevels()
            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio capture fault detected."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Speech service network timeout."
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Tap the core to try again."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice channel busy. Momentarily retrying."
                else -> "Voice recognizer unavailable."
            }
            val unavailable = error == SpeechRecognizer.ERROR_CLIENT ||
                error == SpeechRecognizer.ERROR_SERVER
            if (error != SpeechRecognizer.ERROR_CLIENT) {
                onSpeechError?.invoke(message, unavailable)
            }
        }

        override fun onResults(results: Bundle?) {
            _isListening.value = false
            resetLevels()
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            _partialTranscript.value = ""
            if (best.isNotEmpty()) {
                onFinalTranscript?.invoke(best)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            if (partial.isNotEmpty()) {
                _partialTranscript.value = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun release() {
        mainHandler.post {
            speechPulseJob?.cancel()
            pendingUtterance = null
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
                tts?.stop()
                tts?.shutdown()
                tts = null
            } catch (e: Exception) {
                Log.w(TAG, "Release error", e)
            }
        }
    }
}
