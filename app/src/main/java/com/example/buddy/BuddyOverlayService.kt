package com.example.buddy

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "BuddyOverlayService"
private const val CHANNEL_ID = "jarvis_screen_buddy"
private const val NOTIFICATION_ID = 4401

object BuddyOverlayState {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    internal fun setRunning(running: Boolean) {
        _isRunning.value = running
    }
}

class BuddyOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var windowManager: WindowManager? = null
    private var overlayView: BuddyOverlayView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var bubbleView: LinearLayout? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var bubbleStatusText: TextView? = null
    private var bubbleBodyText: TextView? = null
    private var bubbleBg: GradientDrawable? = null

    private var talkController: BuddyTalkController? = null

    private var currentStyle: BuddyStyle = BuddyStyle.EXO_MECH
    private var currentSuit: BuddySuit = BuddySuit.CRIMSON_GOLD
    private var currentSize: BuddySize = BuddySize.MEDIUM
    private var currentAccent: Int = Color.rgb(0, 229, 255)
    private var currentPersonaName: String = "J.A.R.V.I.S."

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        ensureNotificationChannel()

        val controller = BuddyTalkController(
            context = this,
            onSuitChangedByVoice = { newSuit ->
                currentSuit = newSuit
                updateOverlay()
            },
            onHideRequestedByVoice = {
                stopAndCleanup()
            },
            onMicPermissionMissing = {
                Toast.makeText(
                    this,
                    "Grant Microphone permission in Jarvis Reborn to talk with your buddy.",
                    Toast.LENGTH_LONG
                ).show()
                openMainApp()
            }
        )
        talkController = controller

        serviceScope.launch {
            controller.state.collect { talkState ->
                currentPersonaName = talkState.activePersona.displayName
                renderSpeechBubble(talkState)
                if (talkState.phase == BuddyTalkPhase.SPEAKING || talkState.phase == BuddyTalkPhase.LISTENING) {
                    overlayView?.triggerWave()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        when (action) {
            ACTION_STOP -> {
                stopAndCleanup()
                return START_NOT_STICKY
            }
            ACTION_TALK -> {
                if (overlayView == null && Settings.canDrawOverlays(this)) {
                    startAsForeground()
                    showOverlay()
                }
                talkController?.toggleTalk()
                return START_STICKY
            }
        }

        intent?.getStringExtra(EXTRA_STYLE)?.let {
            currentStyle = BuddyStyle.fromName(it)
        }
        intent?.getStringExtra(EXTRA_SUIT)?.let {
            currentSuit = BuddySuit.fromName(it)
        }
        intent?.getStringExtra(EXTRA_SIZE)?.let {
            currentSize = BuddySize.fromName(it)
        }
        if (intent?.hasExtra(EXTRA_ACCENT_COLOR) == true) {
            currentAccent = intent.getIntExtra(EXTRA_ACCENT_COLOR, currentAccent)
        }
        intent?.getStringExtra(EXTRA_PERSONA_NAME)?.takeIf { it.isNotBlank() }?.let {
            currentPersonaName = it
        }

        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission missing; stopping BuddyOverlayService")
            stopAndCleanup()
            return START_NOT_STICKY
        }

        startAsForeground()

        if (overlayView == null) {
            showOverlay()
        } else {
            updateOverlay()
        }

        return START_STICKY
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val hasMic = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                val fgsType = if (hasMic) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                }
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start foreground buddy service", e)
            stopAndCleanup()
        }
    }

    private fun overlayWindowType(): Int {
        @Suppress("DEPRECATION")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun showOverlay() {
        val wm = windowManager ?: run {
            stopAndCleanup()
            return
        }
        val density = resources.displayMetrics.density
        val widthPx = (currentSize.widthDp * density).toInt()
        val heightPx = (currentSize.heightDp * density).toInt()
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenW - widthPx - (16 * density).toInt()).coerceAtLeast(0)
            y = (screenH / 2 - heightPx / 2).coerceAtLeast((72 * density).toInt())
        }

        val view = BuddyOverlayView(
            context = this,
            buddyStyle = currentStyle,
            buddySuit = currentSuit,
            showCloseChip = true,
            interactive = true,
            onTapBuddy = { talkController?.toggleTalk() },
            onCloseTapped = { stopAndCleanup() },
            onDragBy = { dx, dy -> dragOverlayBy(dx, dy) }
        )

        try {
            wm.addView(view, params)
            overlayView = view
            layoutParams = params
            BuddyOverlayState.setRunning(true)
            createSpeechBubble()
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException adding overlay window", e)
            stopAndCleanup()
        } catch (e: Exception) {
            Log.e(TAG, "Error adding overlay window", e)
            stopAndCleanup()
        }
    }

    private fun createSpeechBubble() {
        if (bubbleView != null) return
        val wm = windowManager ?: return
        val density = resources.displayMetrics.density
        val padH = (12 * density).toInt()
        val padV = (9 * density).toInt()
        val bubbleW = (240 * density).toInt().coerceAtMost((resources.displayMetrics.widthPixels * 0.72f).toInt())

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 16 * density
            setColor(Color.argb(236, 10, 15, 26))
            setStroke((1.5f * density).toInt().coerceAtLeast(2), borderColorForSuit())
        }
        bubbleBg = bg

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val statusTv = TextView(this).apply {
            text = currentPersonaName.uppercase()
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(borderColorForSuit())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        bubbleStatusText = statusTv

        val openBtn = TextView(this).apply {
            text = "OPEN"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(190, 212, 236))
            setPadding((8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt())
            setOnClickListener { openMainApp() }
        }

        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.rgb(255, 118, 132))
            setPadding((8 * density).toInt(), (2 * density).toInt(), (2 * density).toInt(), (2 * density).toInt())
            setOnClickListener { talkController?.dismissBubble() }
        }

        headerRow.addView(statusTv)
        headerRow.addView(openBtn)
        headerRow.addView(closeBtn)

        val bodyTv = TextView(this).apply {
            text = ""
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.WHITE)
            maxLines = 5
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, (4 * density).toInt(), 0, 0)
        }
        bubbleBodyText = bodyTv

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bg
            setPadding(padH, padV, padH, padV)
            visibility = View.GONE
            setOnClickListener { talkController?.toggleTalk() }
            addView(headerRow)
            addView(bodyTv)
        }

        val params = WindowManager.LayoutParams(
            bubbleW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        try {
            wm.addView(container, params)
            bubbleView = container
            bubbleParams = params
            positionSpeechBubble()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to attach speech bubble window", e)
        }
    }

    private fun borderColorForSuit(): Int = when {
        currentSuit.isSymbiote || currentSuit.hasSkullEmblem -> Color.WHITE
        currentSuit.isCosmic -> currentSuit.trimHi
        currentSuit.isEmperor -> currentSuit.primaryHi
        else -> currentSuit.coreGlow
    }

    private fun renderSpeechBubble(talkState: BuddyTalkState) {
        val container = bubbleView ?: return
        val statusTv = bubbleStatusText ?: return
        val bodyTv = bubbleBodyText ?: return
        val bg = bubbleBg ?: return
        val density = resources.displayMetrics.density

        if (!talkState.bubbleVisible) {
            container.visibility = View.GONE
            return
        }

        val accent = when (talkState.phase) {
            BuddyTalkPhase.ERROR -> Color.rgb(255, 92, 110)
            BuddyTalkPhase.LISTENING -> Color.rgb(72, 238, 255)
            BuddyTalkPhase.THINKING -> Color.rgb(255, 206, 86)
            BuddyTalkPhase.SPEAKING -> borderColorForSuit()
            BuddyTalkPhase.IDLE -> borderColorForSuit()
        }
        val statusLabel = when (talkState.phase) {
            BuddyTalkPhase.LISTENING -> "${currentPersonaName.uppercase()} • LISTENING"
            BuddyTalkPhase.THINKING -> "${currentPersonaName.uppercase()} • THINKING"
            BuddyTalkPhase.SPEAKING -> "${currentPersonaName.uppercase()} • SPEAKING"
            BuddyTalkPhase.ERROR -> "VOICE LINK"
            BuddyTalkPhase.IDLE -> "${currentPersonaName.uppercase()} • TAP TO TALK"
        }

        bg.setStroke((1.5f * density).toInt().coerceAtLeast(2), accent)
        statusTv.setTextColor(accent)
        statusTv.text = statusLabel
        bodyTv.text = talkState.text
        container.visibility = View.VISIBLE
        positionSpeechBubble()
    }

    private fun positionSpeechBubble() {
        val wm = windowManager ?: return
        val container = bubbleView ?: return
        val bParams = bubbleParams ?: return
        val oParams = layoutParams ?: return
        if (container.visibility != View.VISIBLE) return

        val density = resources.displayMetrics.density
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        val margin = (8 * density).toInt()
        val estBubbleH = if (container.height > 0) container.height else (88 * density).toInt()

        val desiredX = (oParams.x + oParams.width / 2 - bParams.width / 2)
            .coerceIn(margin, (screenW - bParams.width - margin).coerceAtLeast(margin))
        val aboveY = oParams.y - estBubbleH - (6 * density).toInt()
        val desiredY = if (aboveY >= (36 * density).toInt()) {
            aboveY
        } else {
            (oParams.y + oParams.height + (6 * density).toInt()).coerceAtMost(screenH - estBubbleH - margin)
        }

        bParams.x = desiredX
        bParams.y = desiredY.coerceAtLeast(margin)
        try {
            wm.updateViewLayout(container, bParams)
        } catch (e: Exception) {
            Log.w(TAG, "Failed repositioning speech bubble", e)
        }
    }

    private fun updateOverlay() {
        val wm = windowManager ?: return
        val view = overlayView ?: return
        val params = layoutParams ?: return

        val density = resources.displayMetrics.density
        val widthPx = (currentSize.widthDp * density).toInt()
        val heightPx = (currentSize.heightDp * density).toInt()
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels

        view.buddyStyle = currentStyle
        view.buddySuit = currentSuit
        view.invalidate()

        params.width = widthPx
        params.height = heightPx
        params.x = params.x.coerceIn(0, (screenW - widthPx).coerceAtLeast(0))
        params.y = params.y.coerceIn(0, (screenH - heightPx).coerceAtLeast(0))

        try {
            wm.updateViewLayout(view, params)
            positionSpeechBubble()
            val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
            nm?.notify(NOTIFICATION_ID, buildNotification())
        } catch (e: Exception) {
            Log.w(TAG, "Failed updating overlay layout", e)
        }
    }

    private fun dragOverlayBy(dx: Float, dy: Float) {
        val wm = windowManager ?: return
        val view = overlayView ?: return
        val params = layoutParams ?: return

        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        params.x = (params.x + dx.toInt()).coerceIn(0, (screenW - params.width).coerceAtLeast(0))
        params.y = (params.y + dy.toInt()).coerceIn(0, (screenH - params.height).coerceAtLeast(0))

        try {
            wm.updateViewLayout(view, params)
            positionSpeechBubble()
        } catch (e: Exception) {
            Log.w(TAG, "Failed moving overlay", e)
        }
    }

    private fun openMainApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
    }

    private fun stopAndCleanup() {
        talkController?.dismissBubble()
        removeOverlayViews()
        BuddyOverlayState.setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun removeOverlayViews() {
        bubbleView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (e: Exception) {
                Log.w(TAG, "Error removing speech bubble", e)
            }
            bubbleView = null
        }
        bubbleParams = null

        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (e: Exception) {
                Log.w(TAG, "Error removing overlay view", e)
            }
            overlayView = null
        }
        layoutParams = null
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Jarvis Screen Buddy",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls for the floating holographic screen buddy and lockscreen view"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val talkIntent = PendingIntent.getService(
            this,
            104,
            Intent(this, BuddyOverlayService::class.java).apply {
                action = ACTION_TALK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lockscreenIntent = PendingIntent.getActivity(
            this,
            102,
            LockscreenBuddyActivity.createIntent(
                context = this,
                style = currentStyle,
                suit = currentSuit,
                accentColor = currentAccent,
                personaName = currentPersonaName
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            103,
            Intent(this, BuddyOverlayService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$currentPersonaName Buddy Active")
            .setContentText("${currentSuit.displayName} • Tap buddy to talk")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Talk", talkIntent)
            .addAction(0, "Lockscreen", lockscreenIntent)
            .addAction(0, "Hide", stopIntent)
            .build()
    }

    override fun onDestroy() {
        removeOverlayViews()
        talkController?.release()
        talkController = null
        serviceScope.cancel()
        BuddyOverlayState.setRunning(false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.buddy.ACTION_START"
        const val ACTION_UPDATE = "com.example.buddy.ACTION_UPDATE"
        const val ACTION_TALK = "com.example.buddy.ACTION_TALK"
        const val ACTION_STOP = "com.example.buddy.ACTION_STOP"

        const val EXTRA_STYLE = "extra_buddy_style"
        const val EXTRA_SUIT = "extra_buddy_suit"
        const val EXTRA_SIZE = "extra_buddy_size"
        const val EXTRA_ACCENT_COLOR = "extra_buddy_accent"
        const val EXTRA_PERSONA_NAME = "extra_buddy_persona_name"

        fun startOrUpdate(
            context: Context,
            style: BuddyStyle,
            suit: BuddySuit,
            size: BuddySize,
            accentColor: Int,
            personaName: String,
            isUpdateOnly: Boolean = false
        ) {
            val intent = Intent(context, BuddyOverlayService::class.java).apply {
                action = if (isUpdateOnly) ACTION_UPDATE else ACTION_START
                putExtra(EXTRA_STYLE, style.name)
                putExtra(EXTRA_SUIT, suit.name)
                putExtra(EXTRA_SIZE, size.name)
                putExtra(EXTRA_ACCENT_COLOR, accentColor)
                putExtra(EXTRA_PERSONA_NAME, personaName)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, BuddyOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
