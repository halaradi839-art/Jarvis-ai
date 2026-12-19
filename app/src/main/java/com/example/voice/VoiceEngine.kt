package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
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

    private var currentSpeechRate = 1.02f
    private var currentSpeechPitch = 0.94f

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
                    val british = Locale.UK
                    val result = engine.setLanguage(british)
                    if (result == TextToSpeech.LANG_MISSING_DATA ||
                        result == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        engine.setLanguage(Locale.US)
                    }
                    engine.setSpeechRate(currentSpeechRate)
                    engine.setPitch(currentSpeechPitch)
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
                    Log.d(TAG, "TextToSpeech initialized successfully.")
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech engine", e)
        }
    }

    fun updateVoiceTuning(rate: Float, pitch: Float, preferUk: Boolean = true) {
        currentSpeechRate = rate.coerceIn(0.7f, 1.4f)
        currentSpeechPitch = pitch.coerceIn(0.7f, 1.3f)
        val engine = tts ?: return
        if (ttsReady) {
            val desired = if (preferUk) Locale.UK else Locale.US
            val res = engine.setLanguage(desired)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }
        }
        engine.setSpeechRate(currentSpeechRate)
        engine.setPitch(currentSpeechPitch)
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

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        mainHandler.post {
            val sanitized = text
                .replace(Regex("""[*_`#]+"""), "")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (sanitized.isBlank() || !ttsReady) {
                onDone?.invoke()
                return@post
            }
            onSpeakCompleted = onDone
            try {
                val utteranceId = UUID.randomUUID().toString()
                tts?.setSpeechRate(currentSpeechRate)
                tts?.setPitch(currentSpeechPitch)
                tts?.speak(sanitized, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            } catch (e: Exception) {
                Log.e(TAG, "TTS speak failed", e)
                finishSpeaking(invokeCallback = true)
            }
        }
    }

    fun stopSpeaking(invokeCallback: Boolean = false) {
        mainHandler.post {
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
