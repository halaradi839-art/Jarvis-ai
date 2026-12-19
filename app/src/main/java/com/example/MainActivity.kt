package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.core.configureAppCheck
import com.example.ui.JarvisApp
import com.example.ui.JarvisViewModel
import com.example.voice.EXTRA_ACCEPT_CALL
import com.example.voice.EXTRA_CALL_TOPIC

class MainActivity : ComponentActivity() {

    private val viewModel: JarvisViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable dark-styled edge-to-edge system bars matching obsidian HUD
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        handleIncomingCallIntent(intent)

        setContent {
            JarvisApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingCallIntent(intent)
    }

    private fun handleIncomingCallIntent(intent: Intent?) {
        val topic = intent?.getStringExtra(EXTRA_CALL_TOPIC)
        val autoAccept = intent?.getBooleanExtra(EXTRA_ACCEPT_CALL, false) ?: false
        if (topic != null || autoAccept) {
            viewModel.handleNotificationCallIntent(topic, autoAccept)
            intent?.removeExtra(EXTRA_CALL_TOPIC)
            intent?.removeExtra(EXTRA_ACCEPT_CALL)
        }
    }
}
