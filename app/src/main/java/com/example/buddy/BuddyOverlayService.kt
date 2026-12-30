package com.example.buddy

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

    private var windowManager: WindowManager? = null
    private var overlayView: BuddyOverlayView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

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
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        if (action == ACTION_STOP) {
            stopAndCleanup()
            return START_NOT_STICKY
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
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start foreground buddy service", e)
            stopAndCleanup()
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

        @Suppress("DEPRECATION")
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            windowType,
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
            onTapBuddy = { openMainApp() },
            onCloseTapped = { stopAndCleanup() },
            onDragBy = { dx, dy -> dragOverlayBy(dx, dy) }
        )

        try {
            wm.addView(view, params)
            overlayView = view
            layoutParams = params
            BuddyOverlayState.setRunning(true)
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException adding overlay window", e)
            stopAndCleanup()
        } catch (e: Exception) {
            Log.e(TAG, "Error adding overlay window", e)
            stopAndCleanup()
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
        removeOverlayView()
        BuddyOverlayState.setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun removeOverlayView() {
        val view = overlayView
        if (view != null) {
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
            .setContentText("${currentSuit.displayName} • Tap Lockscreen View while locked")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Lockscreen View", lockscreenIntent)
            .addAction(0, "Hide Buddy", stopIntent)
            .build()
    }

    override fun onDestroy() {
        removeOverlayView()
        BuddyOverlayState.setRunning(false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.buddy.ACTION_START"
        const val ACTION_UPDATE = "com.example.buddy.ACTION_UPDATE"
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
