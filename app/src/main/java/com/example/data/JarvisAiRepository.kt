package com.example.data

import android.util.Log
import com.example.ui.theme.HudTheme
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "JarvisAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface LocalCommand {
    data class ScheduleCallback(val delaySeconds: Int, val topic: String) : LocalCommand
    data class SwitchTheme(val theme: HudTheme) : LocalCommand
    data class DialNumber(val number: String) : LocalCommand
    data object ClearLog : LocalCommand
}

class JarvisAiRepository {

    private var cachedUserName: String? = null
    private var primaryModelInstance: GenerativeModel? = null
    private var fallbackModelInstance: GenerativeModel? = null

    private fun systemInstructionFor(userName: String): Content = content {
        text(
            """
            You are J.A.R.V.I.S., an ultra-sharp, calm, composed, subtly witty personal AI assistant inside a sleek holographic Android HUD.
            Address the user naturally as "$userName" occasionally (never excessively).
            Keep responses concise, articulate, and voice-ready: typically 1 to 3 crisp sentences unless the user asks for an in-depth breakdown.
            Never use markdown asterisks, hashtags, bullet symbols, or emojis because your responses are read aloud by a speech synthesizer.
            When answering during an active voice call, speak conversationally as if calling the user directly on a secure line.
            """.trimIndent()
        )
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        userName: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstructionFor(userName),
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun getModels(userName: String): Pair<GenerativeModel, GenerativeModel> {
        val normalized = userName.ifBlank { "Commander" }
        if (cachedUserName != normalized || primaryModelInstance == null || fallbackModelInstance == null) {
            cachedUserName = normalized
            primaryModelInstance = createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, normalized)
            fallbackModelInstance = createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, normalized)
        }
        return primaryModelInstance!! to fallbackModelInstance!!
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        userName: String,
        block: suspend (GenerativeModel) -> T
    ): T {
        val (primary, fallback) = getModels(userName)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendMessageStream(
        userName: String,
        history: List<MessageEntity>,
        prompt: String,
        onChunk: (accumulated: String) -> Unit
    ): String {
        val sdkHistory = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(18)
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.text) }
            }

        return runWithFallback(userName) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun generateCallGreeting(
        userName: String,
        topic: String,
        onChunk: (accumulated: String) -> Unit
    ): String {
        val directive = if (topic.isBlank()) {
            "You just placed an incoming priority voice call to $userName and they just answered. Greet them warmly and crisply in 1 to 2 short spoken sentences and ask how you can assist."
        } else {
            "You just placed an incoming voice call to $userName about: \"$topic\". They just answered. Deliver a crisp, helpful 2-sentence opening briefing and ask if they'd like to discuss it further."
        }
        return runWithFallback(userName) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(directive).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    /**
     * Parses direct natural-language device intents so saying "call me in 15 seconds"
     * or "switch to gold mode" triggers real Android actions immediately.
     */
    fun detectLocalCommand(input: String, savedPhone: String): LocalCommand? {
        val lower = input.lowercase().trim()

        // Clear transcript command
        if (lower in listOf("clear log", "clear history", "clear transcript", "clear chat")) {
            return LocalCommand.ClearLog
        }

        // Theme switching commands
        when {
            "gold mode" in lower || "solar gold" in lower || "amber mode" in lower ->
                return LocalCommand.SwitchTheme(HudTheme.GOLD)
            "cyan mode" in lower || "arc cyan" in lower || "blue mode" in lower ->
                return LocalCommand.SwitchTheme(HudTheme.CYAN)
            "violet mode" in lower || "purple mode" in lower || "ion violet" in lower ->
                return LocalCommand.SwitchTheme(HudTheme.VIOLET)
            "emerald mode" in lower || "green mode" in lower || "stealth mode" in lower ->
                return LocalCommand.SwitchTheme(HudTheme.EMERALD)
        }

        // Dial phone number via system dialer
        val dialRegex = Regex("""(?:dial|phone)\s+([\d+\-\s()]{5,})""")
        val dialMatch = dialRegex.find(lower)
        if (dialMatch != null) {
            return LocalCommand.DialNumber(dialMatch.groupValues[1].trim())
        }
        if ("call my phone" in lower && savedPhone.isNotBlank()) {
            return LocalCommand.DialNumber(savedPhone)
        }

        // Callback / "call me" intent
        val callbackRegex = Regex(
            """\b(?:call me|ring me|give me a call|phone me)\b(?:\s+(?:in|after)\s+(\d+)\s*(s|sec|secs|second|seconds|m|min|mins|minute|minutes))?(?:\s+(?:about|for|regarding)\s+(.+))?"""
        )
        val callbackMatch = callbackRegex.find(lower)
        if (callbackMatch != null) {
            val amount = callbackMatch.groupValues[1].toIntOrNull()
            val unit = callbackMatch.groupValues[2]
            val topicRaw = callbackMatch.groupValues[3].trim()
            val delaySeconds = when {
                amount == null -> if ("now" in lower || "right now" in lower) 1 else 3
                unit.startsWith("m") -> (amount * 60).coerceIn(1, 3600)
                else -> amount.coerceIn(1, 3600)
            }
            val cleanedTopic = topicRaw
                .replace(Regex("""[.?!]+$"""), "")
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            return LocalCommand.ScheduleCallback(
                delaySeconds = delaySeconds,
                topic = cleanedTopic.ifBlank { "Priority Voice Briefing" }
            )
        }

        return null
    }
}
