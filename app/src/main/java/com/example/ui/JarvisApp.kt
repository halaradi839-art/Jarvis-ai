package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.buddy.SuitMenuScreen
import com.example.ui.screens.CallOverlay
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.CommsScreen
import com.example.ui.screens.CoreScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.JarvisTheme
import com.example.ui.theme.LocalHudColors
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun JarvisApp(viewModel: JarvisViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customApiConfig by viewModel.customApiConfig.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val spectrum by viewModel.spectrum.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleListening()
        } else {
            viewModel.postNotice(context.getString(R.string.mic_permission_denied))
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Callback UI works regardless; notification enhances background delivery */ }

    fun ensureMicAndToggle() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.toggleListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestNotifIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val buddyPermsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Overlay runs cleanly either way; mic enables direct talking */ }

    fun requestBuddyPermissions() {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (needed.isNotEmpty()) {
            buddyPermsLauncher.launch(needed.toTypedArray())
        }
    }

    LaunchedEffect(uiState.snackMessage) {
        val msg = uiState.snackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackMessage()
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshPhoneAccountStatus()
        onPauseOrDispose {}
    }

    // Back handler for secondary tabs
    BackHandler(
        enabled = uiState.activeTab != JarvisTab.CORE &&
            !uiState.isSettingsOpen &&
            !uiState.isSuitMenuOpen &&
            uiState.callState.phase == CallPhase.IDLE
    ) {
        viewModel.selectTab(JarvisTab.CORE)
    }

    JarvisTheme(hudTheme = settings.hudTheme) {
        val hudColors = LocalHudColors.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidBlack)
        ) {
            // Subtle generated holographic perspective backdrop
            Image(
                painter = painterResource(id = R.drawable.img_hud_backdrop_1797698049628),
                contentDescription = stringResource(R.string.cd_hud_backdrop),
                contentScale = ContentScale.Crop,
                alpha = 0.55f,
                modifier = Modifier.fillMaxSize()
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = DeepSlate.copy(alpha = 0.92f),
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                JarvisTab.entries.forEach { tab ->
                                    val selected = uiState.activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tab.icon(selected),
                                                contentDescription = tab.label()
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label(),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = hudColors.primaryGlow,
                                            selectedTextColor = hudColors.primaryGlow,
                                            indicatorColor = hudColors.primary.copy(alpha = 0.18f),
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = DeepSlate.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                JarvisTab.entries.forEach { tab ->
                                    val selected = uiState.activeTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tab.icon(selected),
                                                contentDescription = tab.label()
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label(),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = hudColors.primaryGlow,
                                            selectedTextColor = hudColors.primaryGlow,
                                            indicatorColor = hudColors.primary.copy(alpha = 0.18f),
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        ),
                                        modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Crossfade(
                                targetState = uiState.activeTab,
                                label = "tabCrossfade"
                            ) { tab ->
                                when (tab) {
                                    JarvisTab.CORE -> CoreScreen(
                                        uiState = uiState,
                                        activePersona = settings.aiPersona,
                                        userName = settings.userName,
                                        isListening = isListening,
                                        isSpeaking = isSpeaking,
                                        partialTranscript = partialTranscript,
                                        audioLevel = audioLevel,
                                        spectrum = spectrum,
                                        onCoreTap = { ensureMicAndToggle() },
                                        onSelectPersona = { viewModel.selectPersona(it) },
                                        onSendCommand = { cmd ->
                                            requestNotifIfNeeded()
                                            viewModel.submitPrompt(cmd)
                                        },
                                        onCallMeNow = {
                                            requestNotifIfNeeded()
                                            viewModel.triggerIncomingCallNow()
                                        },
                                        onCancelCallback = { viewModel.cancelScheduledCallback() },
                                        onOpenSuitMenu = { viewModel.openSuitMenu(true) },
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onReplayLatest = { viewModel.replayMessage(uiState.latestReply) },
                                        onDismissError = { viewModel.dismissError() }
                                    )

                                    JarvisTab.COMMS -> CommsScreen(
                                        messages = messages,
                                        activePersonaName = settings.aiPersona.displayName,
                                        streamingText = uiState.streamingText,
                                        isListening = isListening,
                                        isProcessing = uiState.isProcessing,
                                        onSendCommand = { cmd ->
                                            requestNotifIfNeeded()
                                            viewModel.submitPrompt(cmd)
                                        },
                                        onToggleMic = { ensureMicAndToggle() },
                                        onReplayMessage = { viewModel.replayMessage(it) },
                                        onClearLog = { viewModel.clearTranscript() }
                                    )

                                    JarvisTab.CALLS -> CallsScreen(
                                        activePersona = settings.aiPersona,
                                        isPhoneAccountEnabled = uiState.isPhoneAccountEnabled,
                                        scheduledCallback = uiState.scheduledCallback,
                                        savedPhoneNumber = settings.phoneNumber,
                                        callLogs = callLogs,
                                        onSelectPersona = { viewModel.selectPersona(it) },
                                        onCallNow = { topic ->
                                            requestNotifIfNeeded()
                                            viewModel.triggerIncomingCallNow(topic)
                                        },
                                        onScheduleCall = { secs, topic ->
                                            requestNotifIfNeeded()
                                            viewModel.scheduleCallback(secs, topic)
                                        },
                                        onCancelCallback = { viewModel.cancelScheduledCallback() },
                                        onOpenPhoneAccountSettings = { viewModel.openPhoneAccountSettings() },
                                        onPreviewVoice = { viewModel.previewPersonaVoice(settings.aiPersona) },
                                        onSaveContact = { viewModel.savePersonaContact(it) },
                                        onCallContact = { persona ->
                                            requestNotifIfNeeded()
                                            viewModel.startOutgoingContactCall(persona)
                                        },
                                        isWhatsAppInstalled = uiState.isWhatsAppInstalled,
                                        isWhatsAppAccessEnabled = uiState.isWhatsAppAccessEnabled,
                                        whatsappBotNumber = settings.whatsappBotNumber,
                                        whatsappAutoReply = settings.whatsappAutoReply,
                                        whatsappReadAloud = settings.whatsappReadAloud,
                                        onOpenWhatsAppAccessSettings = { viewModel.openWhatsAppAccessSettings() },
                                        onSaveWhatsAppBotNumber = { viewModel.updateWhatsAppBotNumber(it) },
                                        onToggleWhatsAppAutoReply = { viewModel.updateWhatsAppAutoReply(it) },
                                        onToggleWhatsAppReadAloud = { viewModel.updateWhatsAppReadAloud(it) },
                                        onOpenWhatsAppChat = { viewModel.openWhatsAppChat(it) },
                                        onShareLatestReplyToWhatsApp = { viewModel.shareLatestReplyToWhatsApp() },
                                        onOpenSystemDialer = { viewModel.openSystemDialer(it) },
                                        onOpenSettings = { viewModel.openSettings(true) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Settings full-screen calibration overlay
            AnimatedVisibility(
                visible = uiState.isSettingsOpen,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                SettingsScreen(
                    settings = settings,
                    customApiConfig = customApiConfig,
                    onSaveCustomApiKey = viewModel::saveCustomApiKey,
                    onClearCustomApiKey = viewModel::clearCustomApiKey,
                    onUpdateUserName = viewModel::updateUserName,
                    onUpdatePhoneNumber = viewModel::updatePhoneNumber,
                    onUpdateHudTheme = viewModel::updateHudTheme,
                    onUpdateBuddyStyle = viewModel::updateBuddyStyle,
                    onUpdateBuddySuit = viewModel::updateBuddySuit,
                    onUpdateBuddySize = viewModel::updateBuddySize,
                    onRequestNotifications = { requestBuddyPermissions() },
                    onSelectPersona = { viewModel.selectPersona(it) },
                    onPreviewVoice = { viewModel.previewPersonaVoice(it) },
                    onUpdateTtsRate = viewModel::updateTtsRate,
                    onUpdateTtsPitch = viewModel::updateTtsPitch,
                    onUpdateAutoSpeak = viewModel::updateAutoSpeak,
                    onUpdateHandsFreeLoop = viewModel::updateHandsFreeCallLoop,
                    onUpdateHaptics = viewModel::updateHaptics,
                    onTestVoice = viewModel::testVoice,
                    onClose = { viewModel.openSettings(false) }
                )
            }

            // 1-Tap Suit Menu / Armory full-screen overlay
            AnimatedVisibility(
                visible = uiState.isSuitMenuOpen,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                SuitMenuScreen(
                    settings = settings,
                    onStyleChange = viewModel::updateBuddyStyle,
                    onSuitChange = viewModel::updateBuddySuit,
                    onSizeChange = viewModel::updateBuddySize,
                    onRequestNotifications = { requestBuddyPermissions() },
                    onClose = { viewModel.openSuitMenu(false) }
                )
            }

            // Full-screen Incoming & Active Voice Call Overlay
            AnimatedVisibility(
                visible = uiState.callState.phase != CallPhase.IDLE,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                CallOverlay(
                    callState = uiState.callState,
                    visualState = uiState.visualState,
                    audioLevel = audioLevel,
                    spectrum = spectrum,
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    partialTranscript = partialTranscript,
                    onAccept = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        viewModel.acceptIncomingCall()
                    },
                    onDecline = viewModel::declineIncomingCall,
                    onEndCall = viewModel::endActiveCall,
                    onToggleMute = viewModel::toggleCallMute,
                    onToggleSpeaker = viewModel::toggleCallSpeaker,
                    onTalkTap = { ensureMicAndToggle() },
                    onSendCallMessage = { viewModel.submitPrompt(it, fromCall = true) }
                )
            }
        }
    }
}

@Composable
private fun JarvisTab.label(): String = when (this) {
    JarvisTab.CORE -> stringResource(R.string.nav_core)
    JarvisTab.COMMS -> stringResource(R.string.nav_comms)
    JarvisTab.CALLS -> stringResource(R.string.nav_calls)
}

private fun JarvisTab.icon(selected: Boolean) = when (this) {
    JarvisTab.CORE -> if (selected) Icons.Filled.Radar else Icons.Outlined.Radar
    JarvisTab.COMMS -> if (selected) Icons.Filled.Forum else Icons.Outlined.Forum
    JarvisTab.CALLS -> if (selected) Icons.Filled.Call else Icons.Outlined.Call
}
