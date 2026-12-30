package com.example.data

import android.util.Log
import com.example.core.CustomApiConfig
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
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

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
    data class SwitchPersona(val persona: AiPersona) : LocalCommand
    data class DialNumber(val number: String) : LocalCommand
    data object ClearLog : LocalCommand
}

class JarvisAiRepository {

    private var cachedCacheKey: String? = null
    private var primaryModelInstance: GenerativeModel? = null
    private var fallbackModelInstance: GenerativeModel? = null

    private fun systemInstructionFor(userName: String, persona: AiPersona): Content = content {
        text(
            """
            ${persona.personalityPrompt}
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
        userName: String,
        persona: AiPersona
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstructionFor(userName, persona),
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun getModels(userName: String, persona: AiPersona): Pair<GenerativeModel, GenerativeModel> {
        val normalized = userName.ifBlank { "Commander" }
        val key = "${persona.name}|$normalized"
        if (cachedCacheKey != key || primaryModelInstance == null || fallbackModelInstance == null) {
            cachedCacheKey = key
            primaryModelInstance = createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, normalized, persona)
            fallbackModelInstance = createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, normalized, persona)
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
        persona: AiPersona,
        block: suspend (GenerativeModel) -> T
    ): T {
        val (primary, fallback) = getModels(userName, persona)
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

    private fun buildSanitizedTurns(history: List<MessageEntity>): List<Pair<String, String>> {
        val merged = mutableListOf<Pair<String, String>>()
        for (msg in history) {
            if (msg.isError || msg.text.isBlank()) continue
            val role = if (msg.role == "user") "user" else "model"
            val trimmed = msg.text.trim()
            if (merged.isEmpty()) {
                if (role == "user") {
                    merged.add(role to trimmed)
                }
            } else if (merged.last().first == role) {
                val prev = merged.removeAt(merged.lastIndex)
                merged.add(role to "${prev.second}\n$trimmed")
            } else {
                merged.add(role to trimmed)
            }
        }
        if (merged.isNotEmpty() && merged.last().first == "user") {
            merged.removeAt(merged.lastIndex)
        }
        return if (merged.size > 16) {
            val tail = merged.takeLast(16)
            if (tail.firstOrNull()?.first == "model") tail.drop(1) else tail
        } else {
            merged
        }
    }

    private fun systemInstructionText(userName: String, persona: AiPersona): String =
        """
        ${persona.personalityPrompt}
        Address the user naturally as "$userName" occasionally (never excessively).
        Keep responses concise, articulate, and voice-ready: typically 1 to 3 crisp sentences unless the user asks for an in-depth breakdown.
        Never use markdown asterisks, hashtags, bullet symbols, or emojis because your responses are read aloud by a speech synthesizer.
        When answering during an active voice call, speak conversationally as if calling the user directly on a secure line.
        """.trimIndent()

    suspend fun sendMessageStream(
        userName: String,
        persona: AiPersona,
        history: List<MessageEntity>,
        prompt: String,
        customApiConfig: CustomApiConfig = CustomApiConfig(),
        onChunk: (accumulated: String) -> Unit
    ): String {
        val turns = buildSanitizedTurns(history)

        if (customApiConfig.isEnabled) {
            val contentsArray = JSONArray()
            for ((role, text) in turns) {
                contentsArray.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", text)))
                )
            }
            contentsArray.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            )
            return streamWithCustomApiKey(
                apiKey = customApiConfig.apiKey,
                modelOverride = customApiConfig.modelOverride,
                systemInstruction = systemInstructionText(userName, persona),
                contents = contentsArray,
                onChunk = onChunk
            )
        }

        val sdkHistory = turns.map { (role, text) -> content(role) { text(text) } }
        return runWithFallback(userName, persona) { model ->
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
        persona: AiPersona,
        topic: String,
        customApiConfig: CustomApiConfig = CustomApiConfig(),
        onChunk: (accumulated: String) -> Unit
    ): String {
        val directive = if (topic.isBlank()) {
            "You just placed an incoming priority voice call to $userName and they just answered. Greet them in character as ${persona.displayName} in 1 to 2 short spoken sentences and ask how you can assist."
        } else {
            "You just placed an incoming voice call to $userName about: \"$topic\". They just answered. Deliver a crisp, in-character 2-sentence opening briefing as ${persona.displayName} and ask if they'd like to discuss it further."
        }

        if (customApiConfig.isEnabled) {
            val contentsArray = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", directive)))
            )
            return streamWithCustomApiKey(
                apiKey = customApiConfig.apiKey,
                modelOverride = customApiConfig.modelOverride,
                systemInstruction = systemInstructionText(userName, persona),
                contents = contentsArray,
                onChunk = onChunk
            )
        }

        return runWithFallback(userName, persona) { model ->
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

    private suspend fun streamWithCustomApiKey(
        apiKey: String,
        modelOverride: String,
        systemInstruction: String,
        contents: JSONArray,
        onChunk: (accumulated: String) -> Unit
    ): String {
        data class Attempt(
            val modelName: String,
            val thinkingLevel: String?,
            val streaming: Boolean,
            val connectTimeoutMs: Int,
            val readTimeoutMs: Int
        )

        val primaryModel = modelOverride.trim().ifBlank { PRIMARY_MODEL_NAME }
        val attempts = buildList {
            if (modelOverride.isNotBlank()) {
                add(Attempt(primaryModel, null, streaming = true, connectTimeoutMs = 10_000, readTimeoutMs = 15_000))
                add(Attempt(primaryModel, null, streaming = false, connectTimeoutMs = 10_000, readTimeoutMs = 25_000))
                add(Attempt(FALLBACK_MODEL_NAME, "MINIMAL", streaming = false, connectTimeoutMs = 10_000, readTimeoutMs = 25_000))
            } else {
                // Fast SSE first; if mobile network buffers/times out, fall back immediately to ultra-fast unary Flash-Lite
                add(Attempt(PRIMARY_MODEL_NAME, "LOW", streaming = true, connectTimeoutMs = 10_000, readTimeoutMs = 12_000))
                add(Attempt(FALLBACK_MODEL_NAME, "MINIMAL", streaming = false, connectTimeoutMs = 10_000, readTimeoutMs = 20_000))
                add(Attempt(FALLBACK_MODEL_NAME, null, streaming = false, connectTimeoutMs = 10_000, readTimeoutMs = 25_000))
            }
        }

        var lastError: Exception? = null
        for ((index, attempt) in attempts.withIndex()) {
            try {
                val result = if (attempt.streaming) {
                    executeRestSseCall(
                        apiKey = apiKey,
                        modelName = attempt.modelName,
                        thinkingLevel = attempt.thinkingLevel,
                        systemInstruction = systemInstruction,
                        contents = contents,
                        connectTimeoutMs = attempt.connectTimeoutMs,
                        readTimeoutMs = attempt.readTimeoutMs,
                        onChunk = onChunk
                    )
                } else {
                    executeRestUnaryCall(
                        apiKey = apiKey,
                        modelName = attempt.modelName,
                        thinkingLevel = attempt.thinkingLevel,
                        systemInstruction = systemInstruction,
                        contents = contents,
                        connectTimeoutMs = attempt.connectTimeoutMs,
                        readTimeoutMs = attempt.readTimeoutMs,
                        onChunk = onChunk
                    )
                }
                if (result.isNotBlank()) return result
                lastError = IllegalStateException("Empty response from ${attempt.modelName}.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: SocketTimeoutException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "Custom API timed out on ${attempt.modelName} (stream=${attempt.streaming}); trying fallback.", e)
            } catch (e: CustomApiHttpException) {
                val retryable = e.statusCode in listOf(404, 429, 500, 503, 504) ||
                    (e.statusCode == 400 && e.message.contains("thinking", ignoreCase = true))
                if (!retryable || index == attempts.lastIndex) {
                    throw e
                }
                lastError = e
                Log.w(TAG, "Custom API HTTP ${e.statusCode} on ${attempt.modelName}; trying fallback.")
            } catch (e: Exception) {
                if (index == attempts.lastIndex) throw e
                lastError = e
                Log.w(TAG, "Custom API error on ${attempt.modelName}; trying fallback: ${e.message}")
            }
        }
        throw lastError ?: IllegalStateException("Custom API request timed out.")
    }

    private fun buildRestPayload(
        systemInstruction: String,
        contents: JSONArray,
        thinkingLevel: String?
    ): String = JSONObject().apply {
        put(
            "system_instruction",
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
        )
        put("contents", contents)
        if (!thinkingLevel.isNullOrBlank()) {
            put(
                "generationConfig",
                JSONObject().put(
                    "thinkingConfig",
                    JSONObject().put("thinkingLevel", thinkingLevel)
                )
            )
        }
    }.toString()

    private fun readHttpError(connection: HttpURLConnection, statusCode: Int): CustomApiHttpException {
        val errBody = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val parsedMessage = try {
            JSONObject(errBody).optJSONObject("error")?.optString("message").orEmpty()
        } catch (_: Exception) {
            ""
        }.ifBlank { "HTTP $statusCode from Gemini API." }
        return CustomApiHttpException(statusCode, parsedMessage)
    }

    private suspend fun executeRestSseCall(
        apiKey: String,
        modelName: String,
        thinkingLevel: String?,
        systemInstruction: String,
        contents: JSONArray,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        onChunk: (accumulated: String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val encodedModel = URLEncoder.encode(modelName, "UTF-8")
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:streamGenerateContent?alt=sse")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            useCaches = false
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "text/event-stream")
            setRequestProperty("Accept-Encoding", "identity")
            setRequestProperty("Connection", "close")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        val payload = buildRestPayload(systemInstruction, contents, thinkingLevel)

        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                throw readHttpError(connection, statusCode)
            }

            val accumulated = StringBuilder()
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    currentCoroutineContext().ensureActive()
                    val raw = line?.trim().orEmpty()
                    if (!raw.startsWith("data:")) continue
                    val jsonPart = raw.removePrefix("data:").trim()
                    if (jsonPart.isEmpty() || jsonPart == "[DONE]") continue
                    val delta = extractDeltaText(jsonPart)
                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
            }
            accumulated.toString().trim()
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun executeRestUnaryCall(
        apiKey: String,
        modelName: String,
        thinkingLevel: String?,
        systemInstruction: String,
        contents: JSONArray,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        onChunk: (accumulated: String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val encodedModel = URLEncoder.encode(modelName, "UTF-8")
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            useCaches = false
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Connection", "close")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        val payload = buildRestPayload(systemInstruction, contents, thinkingLevel)

        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                throw readHttpError(connection, statusCode)
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val text = extractDeltaText(body).trim()
            if (text.isNotEmpty()) {
                onChunk(text)
            }
            text
        } finally {
            connection.disconnect()
        }
    }

    private fun extractDeltaText(jsonLine: String): String {
        return try {
            val root = JSONObject(jsonLine)
            val candidates = root.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val out = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optBoolean("thought", false)) continue
                val text = part.optString("text", "")
                if (text.isNotEmpty()) out.append(text)
            }
            out.toString()
        } catch (_: Exception) {
            ""
        }
    }

    private class CustomApiHttpException(
        val statusCode: Int,
        override val message: String
    ) : Exception(message)

    /**
     * Parses direct natural-language device intents so saying "switch to Edith",
     * "call me in 15 seconds", or "gold mode" triggers real app actions immediately.
     */
    fun detectLocalCommand(input: String, savedPhone: String): LocalCommand? {
        val lower = input.lowercase().trim()

        // Clear transcript command
        if (lower in listOf("clear log", "clear history", "clear transcript", "clear chat")) {
            return LocalCommand.ClearLog
        }

        // Persona switching commands (e.g., "switch to Edith", "activate Dum-E", "hey Friday")
        val switchVerb = listOf(
            "switch to", "activate", "load", "enable", "change to", "use", "bring up", "talk to", "wake up"
        ).any { it in lower }
        if (switchVerb) {
            for (persona in AiPersona.entries) {
                if (persona.aliases.any { alias -> Regex("\\b${Regex.escape(alias)}\\b").containsMatchIn(lower) }) {
                    return LocalCommand.SwitchPersona(persona)
                }
            }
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
