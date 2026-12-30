package com.example.voice

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import android.provider.ContactsContract
import com.example.MainActivity
import com.example.R
import com.example.data.AiPersona

private const val TAG = "CallAlertHelper"
const val CALL_NOTIFICATION_CHANNEL_ID = "jarvis_incoming_calls"
const val CALL_NOTIFICATION_ID = 7001
const val EXTRA_ACCEPT_CALL = "com.example.EXTRA_ACCEPT_CALL"
const val EXTRA_OUTGOING_CALL = "com.example.EXTRA_OUTGOING_CALL"
const val EXTRA_CALL_TOPIC = "com.example.EXTRA_CALL_TOPIC"

class CallAlertHelper(private val context: Context) {

    private var ringtone: Ringtone? = null

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CALL_NOTIFICATION_CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun getVibrator(): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                mgr.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
        } catch (e: Exception) {
            null
        }
    }

    fun startRinging(hapticsEnabled: Boolean) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(context, uri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to play ringtone", e)
        }

        if (hapticsEnabled) {
            try {
                val vibrator = getVibrator()
                val pattern = longArrayOf(0, 600, 450, 600, 1200)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to vibrate", e)
            }
        }
    }

    fun stopRinging() {
        try {
            ringtone?.stop()
            ringtone = null
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping ringtone", e)
        }
        try {
            getVibrator()?.cancel()
        } catch (e: Exception) {
            Log.w(TAG, "Error cancelling vibration", e)
        }
        try {
            NotificationManagerCompat.from(context).cancel(CALL_NOTIFICATION_ID)
        } catch (e: Exception) {
            Log.w(TAG, "Error cancelling call notification", e)
        }
    }

    fun pulseClick(hapticsEnabled: Boolean) {
        if (!hapticsEnabled) return
        try {
            val vibrator = getVibrator()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(20)
            }
        } catch (e: Exception) {
            // Non-critical haptic failure
        }
    }

    fun postIncomingCallNotification(
        callerName: String,
        callerNumber: String,
        topic: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CALL_TOPIC, topic)
        }
        val answerIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ACCEPT_CALL, true)
            putExtra(EXTRA_CALL_TOPIC, topic)
        }
        val openPending = PendingIntent.getActivity(
            context,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val answerPending = PendingIntent.getActivity(
            context,
            2,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CALL_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$callerName · $callerNumber")
            .setContentText("Incoming call: $topic")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(
                android.R.drawable.ic_menu_call,
                context.getString(R.string.notif_call_action),
                answerPending
            )
            .build()
        try {
            NotificationManagerCompat.from(context).notify(CALL_NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission denied", e)
        }
    }

    fun postOutgoingCallNotification(
        persona: AiPersona,
        topic: String,
        callerNumber: String = persona.callerNumber
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OUTGOING_CALL, true)
            putExtra(EXTRA_PERSONA_NAME, persona.name)
            putExtra(EXTRA_CALL_TOPIC, topic)
        }
        val openPending = PendingIntent.getActivity(
            context,
            3,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CALL_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("${persona.displayName} · $callerNumber")
            .setContentText("Connected — tap to open live voice call")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(CALL_NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission denied", e)
        }
    }

    /**
     * Opens the native Android Contacts app pre-filled with this AI persona's
     * name and safe fictional contact number. Requires zero Contacts permissions.
     */
    fun savePersonaContact(
        persona: AiPersona,
        countryCode: String = AiPersona.DEFAULT_COUNTRY_CODE
    ): Boolean {
        val formattedNumber = persona.formattedCallerNumber(countryCode)
        return try {
            val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(
                    ContactsContract.Intents.Insert.NAME,
                    "${persona.displayName} (Jarvis Reborn)"
                )
                putExtra(ContactsContract.Intents.Insert.PHONE, formattedNumber)
                putExtra(
                    ContactsContract.Intents.Insert.PHONE_TYPE,
                    ContactsContract.CommonDataKinds.Phone.TYPE_WORK
                )
                putExtra(
                    ContactsContract.Intents.Insert.COMPANY,
                    "Jarvis Reborn"
                )
                putExtra(
                    ContactsContract.Intents.Insert.JOB_TITLE,
                    persona.tagline
                )
                putExtra(
                    ContactsContract.Intents.Insert.NOTES,
                    "Global AI contact ($formattedNumber). Select 'Jarvis Reborn Network' in Phone > Settings > Calling accounts to call ${persona.displayName} anywhere worldwide."
                )
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open Contacts insert screen", e)
            false
        }
    }

    fun openSystemDialer(phoneNumber: String): Boolean {
        return try {
            val cleaned = phoneNumber.filter { it.isDigit() || it == '+' }
            val uri = if (cleaned.isNotEmpty()) Uri.parse("tel:$cleaned") else Uri.parse("tel:")
            val intent = Intent(Intent.ACTION_DIAL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open system dialer", e)
            false
        }
    }
}
