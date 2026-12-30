package com.example.voice

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.telecom.Connection
import android.telecom.ConnectionRequest
import android.telecom.ConnectionService
import android.telecom.DisconnectCause
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.util.Log
import com.example.MainActivity
import com.example.data.AiPersona
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

private const val TAG = "JarvisConnService"
const val EXTRA_PERSONA_NAME = "com.example.EXTRA_PERSONA_NAME"
const val EXTRA_CALLER_NUMBER = "com.example.EXTRA_CALLER_NUMBER"

sealed interface TelecomCallEvent {
    data class Answered(val persona: AiPersona, val topic: String) : TelecomCallEvent
    data class OutgoingStarted(val persona: AiPersona, val topic: String) : TelecomCallEvent
    data class Rejected(val persona: AiPersona, val topic: String) : TelecomCallEvent
    data class Disconnected(val persona: AiPersona, val topic: String) : TelecomCallEvent
    data class Failed(val persona: AiPersona, val topic: String) : TelecomCallEvent
}

object TelecomCallBridge {
    private val _events = MutableSharedFlow<TelecomCallEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<TelecomCallEvent> = _events.asSharedFlow()

    @Volatile
    var activeConnection: JarvisConnection? = null

    internal fun emit(event: TelecomCallEvent) {
        _events.tryEmit(event)
    }

    fun markActive() {
        try {
            activeConnection?.setActive()
        } catch (e: Exception) {
            Log.w(TAG, "markActive error", e)
        }
    }

    fun hangUp(causeCode: Int = DisconnectCause.LOCAL) {
        try {
            activeConnection?.let { conn ->
                conn.setDisconnected(DisconnectCause(causeCode))
                conn.destroy()
            }
        } catch (e: Exception) {
            Log.w(TAG, "hangUp error", e)
        } finally {
            activeConnection = null
        }
    }
}

class JarvisConnection(
    private val persona: AiPersona,
    private val topic: String,
    private val isSelfManaged: Boolean,
    callerNumber: String = persona.callerNumber,
    isOutgoing: Boolean = false
) : Connection() {

    init {
        setAddress(Uri.parse("tel:$callerNumber"), TelecomManager.PRESENTATION_ALLOWED)
        setCallerDisplayName(persona.displayName, TelecomManager.PRESENTATION_ALLOWED)
        connectionCapabilities = CAPABILITY_SUPPORT_HOLD or CAPABILITY_HOLD or CAPABILITY_MUTE
        if (isSelfManaged && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            connectionProperties = PROPERTY_SELF_MANAGED
        }
        if (isOutgoing) {
            setDialing()
        } else {
            setRinging()
        }
    }

    override fun onAnswer() {
        super.onAnswer()
        Log.d(TAG, "Telecom call answered for ${persona.displayName}")
        setActive()
        TelecomCallBridge.emit(TelecomCallEvent.Answered(persona, topic))
    }

    override fun onReject() {
        super.onReject()
        Log.d(TAG, "Telecom call rejected for ${persona.displayName}")
        setDisconnected(DisconnectCause(DisconnectCause.REJECTED))
        destroy()
        TelecomCallBridge.activeConnection = null
        TelecomCallBridge.emit(TelecomCallEvent.Rejected(persona, topic))
    }

    override fun onDisconnect() {
        super.onDisconnect()
        Log.d(TAG, "Telecom call disconnected for ${persona.displayName}")
        setDisconnected(DisconnectCause(DisconnectCause.LOCAL))
        destroy()
        TelecomCallBridge.activeConnection = null
        TelecomCallBridge.emit(TelecomCallEvent.Disconnected(persona, topic))
    }

    override fun onAbort() {
        super.onAbort()
        setDisconnected(DisconnectCause(DisconnectCause.CANCELED))
        destroy()
        TelecomCallBridge.activeConnection = null
        TelecomCallBridge.emit(TelecomCallEvent.Disconnected(persona, topic))
    }

    override fun onHold() {
        super.onHold()
        setOnHold()
    }

    override fun onUnhold() {
        super.onUnhold()
        setActive()
    }
}

class JarvisConnectionService : ConnectionService() {

    override fun onCreateIncomingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?
    ): Connection {
        val extras = request?.extras
        val persona = AiPersona.fromName(extras?.getString(EXTRA_PERSONA_NAME))
        val topic = extras?.getString(EXTRA_CALL_TOPIC)?.ifBlank { "Priority Voice Briefing" }
            ?: "Priority Voice Briefing"
        val callerNumber = extras?.getString(EXTRA_CALLER_NUMBER)?.ifBlank { persona.callerNumber }
            ?: persona.callerNumber
        val isSelfManaged = connectionManagerPhoneAccount?.id?.contains("self") == true

        val connection = JarvisConnection(
            persona = persona,
            topic = topic,
            isSelfManaged = isSelfManaged,
            callerNumber = callerNumber
        )
        TelecomCallBridge.activeConnection = connection
        return connection
    }

    override fun onCreateIncomingConnectionFailed(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?
    ) {
        super.onCreateIncomingConnectionFailed(connectionManagerPhoneAccount, request)
        val extras = request?.extras
        val persona = AiPersona.fromName(extras?.getString(EXTRA_PERSONA_NAME))
        val topic = extras?.getString(EXTRA_CALL_TOPIC)?.ifBlank { "Priority Voice Briefing" }
            ?: "Priority Voice Briefing"
        Log.w(TAG, "Incoming Telecom connection failed — falling back to in-app call UI.")
        TelecomCallBridge.emit(TelecomCallEvent.Failed(persona, topic))
    }

    override fun onCreateOutgoingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?
    ): Connection {
        val dialedNumber = request?.address?.schemeSpecificPart
        val persona = AiPersona.fromPhoneNumber(dialedNumber)
            ?: AiPersona.fromName(request?.extras?.getString(EXTRA_PERSONA_NAME))
        val callerNumber = dialedNumber?.ifBlank { persona.callerNumber } ?: persona.callerNumber
        val topic = "Contact Call"
        val isSelfManaged = connectionManagerPhoneAccount?.id?.contains("self") == true
        Log.d(TAG, "Outgoing Telecom call to ${persona.displayName} (dialed=$callerNumber)")

        val connection = JarvisConnection(
            persona = persona,
            topic = topic,
            isSelfManaged = isSelfManaged,
            callerNumber = callerNumber,
            isOutgoing = true
        ).apply {
            setActive()
            TelecomCallBridge.activeConnection = this
        }

        // Notify active app UI and post an ongoing notification so user can always jump into voice chat
        TelecomCallBridge.emit(TelecomCallEvent.OutgoingStarted(persona, topic))
        CallAlertHelper(applicationContext).postOutgoingCallNotification(
            persona = persona,
            topic = topic,
            callerNumber = callerNumber
        )
        runCatching {
            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_OUTGOING_CALL, true)
                putExtra(EXTRA_PERSONA_NAME, persona.name)
                putExtra(EXTRA_CALL_TOPIC, topic)
            }
            applicationContext.startActivity(launchIntent)
        }.onFailure {
            Log.w(TAG, "Background launch deferred to notification: ${it.message}")
        }
        return connection
    }

    override fun onCreateOutgoingConnectionFailed(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?
    ) {
        super.onCreateOutgoingConnectionFailed(connectionManagerPhoneAccount, request)
        val persona = AiPersona.fromPhoneNumber(request?.address?.schemeSpecificPart)
            ?: AiPersona.fromName(request?.extras?.getString(EXTRA_PERSONA_NAME))
        Log.w(TAG, "Outgoing Telecom connection failed for ${persona.displayName}")
        TelecomCallBridge.emit(TelecomCallEvent.Failed(persona, "Contact Call"))
    }
}
