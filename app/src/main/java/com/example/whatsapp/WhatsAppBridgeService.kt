package com.example.whatsapp

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.core.ApiKeyStore
import com.example.data.JarvisAiRepository
import com.example.data.JarvisPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "WhatsAppBridgeService"
private const val COOLDOWN_MS = 12_000L

/**
 * User-enabled Android NotificationListenerService that bridges incoming WhatsApp
 * messages and call alerts to Jarvis Reborn:
 * - Speaks incoming WhatsApp messages or incoming WhatsApp call alerts aloud via TTS.
 * - Generates a real AI reply via Gemini (Firebase AI Logic or Custom API Key) and
 *   posts it straight back into WhatsApp through the notification's RemoteInput action.
 *
 * Note: WhatsApp does not allow third-party Android apps to join or inject voice audio
 * directly into private WhatsApp voice calls.
 */
class WhatsAppBridgeService : NotificationListenerService(), TextToSpeech.OnInitListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var preferences: JarvisPreferences
    private lateinit var apiKeyStore: ApiKeyStore
    private val aiRepository = JarvisAiRepository()

    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false
    private val recentKeys = ConcurrentHashMap<String, Long>()

    override fun onCreate() {
        super.onCreate()
        preferences = JarvisPreferences(applicationContext)
        apiKeyStore = ApiKeyStore(applicationContext)
        tts = TextToSpeech(applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            ttsReady = true
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName
        if (pkg != WHATSAPP_PACKAGE && pkg != WHATSAPP_BUSINESS_PACKAGE) return

        val notification = sbn.notification ?: return
        // Skip group summaries so we don't reply twice or read "3 new messages"
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val sender = (extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?: extras.getCharSequence(Notification.EXTRA_TITLE))
            ?.toString()
            ?.trim()
            .orEmpty()
        val message = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()
            ?.trim()
            .orEmpty()

        if (sender.isBlank() || message.isBlank()) return
        if (sender.equals("You", ignoreCase = true)) return

        val isIncomingCall = notification.category == Notification.CATEGORY_CALL ||
            message.contains("Incoming voice call", ignoreCase = true) ||
            message.contains("Incoming video call", ignoreCase = true)

        val now = System.currentTimeMillis()
        val dedupKey = "${sbn.key}|$sender|$message"
        val lastSeen = recentKeys[dedupKey] ?: 0L
        if (now - lastSeen < COOLDOWN_MS) return
        recentKeys[dedupKey] = now
        if (recentKeys.size > 64) {
            recentKeys.entries.removeIf { now - it.value > COOLDOWN_MS * 3 }
        }

        serviceScope.launch {
            val settings = preferences.settingsFlow.first()
            if (!settings.whatsappReadAloud && !settings.whatsappAutoReply) return@launch

            if (isIncomingCall) {
                if (settings.whatsappReadAloud) {
                    speakAloud("Incoming WhatsApp call from $sender.")
                }
                return@launch
            }

            // Skip generic WhatsApp status / ongoing backup / calling progress notices
            if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return@launch

            val replyAction = findReplyAction(notification) ?: return@launch

            if (settings.whatsappReadAloud) {
                speakAloud("WhatsApp from $sender: $message")
            }

            if (!settings.whatsappAutoReply) return@launch

            try {
                val persona = settings.aiPersona
                val prompt = "Reply directly and concisely (1 short natural sentence, no quotes, no markdown) as ${persona.displayName} to this incoming WhatsApp message from $sender: \"$message\""
                val replyText = aiRepository.sendMessageStream(
                    userName = settings.userName,
                    persona = persona,
                    history = emptyList(),
                    prompt = prompt,
                    customApiConfig = apiKeyStore.config.value,
                    onChunk = {}
                ).trim()

                if (replyText.isNotBlank()) {
                    val sent = sendRemoteInputReply(replyAction, replyText)
                    if (sent) {
                        recentKeys["${sbn.key}|You|$replyText"] = System.currentTimeMillis()
                        if (settings.whatsappReadAloud) {
                            speakAloud("Replied to $sender: $replyText")
                        }
                        Log.d(TAG, "Auto-replied to $sender via WhatsApp RemoteInput.")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "WhatsApp AI auto-reply failed: ${e.message}")
            }
        }
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        val actions = notification.actions ?: return null
        return actions.firstOrNull { action ->
            val inputs = action.remoteInputs
            inputs != null && inputs.isNotEmpty() && action.actionIntent != null
        }
    }

    private fun sendRemoteInputReply(action: Notification.Action, replyText: String): Boolean {
        return try {
            val remoteInputs = action.remoteInputs ?: return false
            val intent = Intent()
            val bundle = Bundle()
            for (input in remoteInputs) {
                bundle.putCharSequence(input.resultKey, replyText)
            }
            RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
            action.actionIntent.send(applicationContext, 0, intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed sending WhatsApp RemoteInput reply", e)
            false
        }
    }

    private fun speakAloud(text: String) {
        if (!ttsReady) return
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_ADD, null, "wa_${System.nanoTime()}")
        }
    }
}
