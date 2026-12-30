package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiPersona
import com.example.ui.JarvisUiState
import com.example.ui.components.HoloWaveformBar
import com.example.ui.components.HolographicCore
import com.example.ui.components.HudGlassCard
import com.example.ui.components.HudStatusPill
import com.example.ui.components.JarvisVisualState
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalHudColors
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun CoreScreen(
    uiState: JarvisUiState,
    activePersona: AiPersona,
    userName: String,
    isListening: Boolean,
    isSpeaking: Boolean,
    partialTranscript: String,
    audioLevel: Float,
    spectrum: List<Float>,
    onCoreTap: () -> Unit,
    onSelectPersona: (AiPersona) -> Unit,
    onSendCommand: (String) -> Unit,
    onCallMeNow: () -> Unit,
    onCancelCallback: () -> Unit,
    onOpenSuitMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    onReplayLatest: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hudColors = LocalHudColors.current
    var commandInput by rememberSaveable { mutableStateOf("") }

    val (statusLabel, statusColor) = when (uiState.visualState) {
        JarvisVisualState.STANDBY -> stringResource(R.string.status_standby) to hudColors.online
        JarvisVisualState.LISTENING -> stringResource(R.string.status_listening) to hudColors.primaryGlow
        JarvisVisualState.THINKING -> stringResource(R.string.status_thinking) to SignalAmber
        JarvisVisualState.SPEAKING -> stringResource(R.string.status_speaking) to hudColors.primary
        JarvisVisualState.RINGING -> stringResource(R.string.status_ringing) to SignalAmber
        JarvisVisualState.IN_CALL -> stringResource(R.string.status_in_call) to SignalEmerald
        JarvisVisualState.ERROR -> stringResource(R.string.status_error) to SignalCrimson
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top HUD Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activePersona.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = hudColors.primaryGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activePersona.tagline.uppercase()} // ${userName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HudStatusPill(
                    label = statusLabel,
                    dotColor = statusColor
                )
                IconButton(
                    onClick = onOpenSuitMenu,
                    modifier = Modifier.testTag("open_suit_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Open Suit Menu",
                        tint = hudColors.primaryGlow,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 1-Tap AI Persona Switcher Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AiPersona.entries.forEach { persona ->
                val isSelected = persona == activePersona
                Surface(
                    onClick = { onSelectPersona(persona) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) persona.defaultTheme.primary.copy(alpha = 0.22f)
                    else hudColors.glassSurface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) persona.defaultTheme.primary
                        else hudColors.hairlineBorder
                    ),
                    modifier = Modifier.testTag("persona_chip_${persona.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = persona.shortName.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) persona.defaultTheme.primaryGlow else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Active Scheduled Callback Banner
        AnimatedVisibility(
            visible = uiState.scheduledCallback != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.scheduledCallback?.let { callback ->
                HudGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(bottom = 8.dp),
                    borderColor = SignalAmber.copy(alpha = 0.6f),
                    backgroundColor = SignalAmber.copy(alpha = 0.1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "CALLBACK IN ${formatDuration(callback.remainingSeconds)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SignalAmber
                                )
                                Text(
                                    text = callback.topic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onCancelCallback,
                            modifier = Modifier.testTag("cancel_callback_banner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.action_cancel_timer),
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Centerpiece Real-Time Holographic Core
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth(0.84f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCoreTap
                )
                .testTag("holographic_core_button"),
            contentAlignment = Alignment.Center
        ) {
            HolographicCore(
                state = uiState.visualState,
                audioLevel = audioLevel,
                spectrum = spectrum,
                contentDesc = stringResource(R.string.cd_holo_core)
            )
        }

        // Live Audio Waveform Strip
        HoloWaveformBar(
            spectrum = spectrum,
            activeColor = when (uiState.visualState) {
                JarvisVisualState.THINKING -> SignalAmber
                JarvisVisualState.ERROR -> SignalCrimson
                else -> hudColors.primary
            },
            isActive = isListening || isSpeaking || uiState.isProcessing,
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .widthIn(max = 320.dp)
                .height(26.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Live Partial Transcript Ribbon
        Text(
            text = when {
                isListening && partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                isListening -> "Listening… speak your directive"
                uiState.isProcessing -> "Synthesizing response…"
                else -> "Tap the core to speak"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (isListening) hudColors.primaryGlow else TextMuted,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Live Response / Error HUD Card
        val displayMessage = uiState.errorBanner ?: uiState.streamingText.ifBlank { uiState.latestReply }
        val isError = uiState.errorBanner != null
        HudGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .testTag("latest_response_card"),
            borderColor = if (isError) SignalCrimson.copy(alpha = 0.65f) else hudColors.hairlineBorder,
            showCornerBrackets = true,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isError) "SYSTEM ALERT" else "${activePersona.shortName.uppercase()} OUTPUT",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isError) SignalCrimson else hudColors.primary
                )
                if (isError) {
                    IconButton(
                        onClick = onDismissError,
                        modifier = Modifier.testTag("dismiss_error_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = SignalCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onReplayLatest,
                        modifier = Modifier.testTag("replay_latest_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.action_replay),
                            tint = hudColors.primaryGlow,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Text(
                text = displayMessage,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isError) SignalCrimson.copy(alpha = 0.92f) else TextPrimary,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Action Row: Call Me | Mic Primary | Daily Briefing
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onCallMeNow,
                border = BorderStroke(1.dp, hudColors.secondary.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = hudColors.secondary),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.testTag("call_me_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_call_me),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }

            // Primary Voice Orb Control
            Surface(
                onClick = onCoreTap,
                shape = CircleShape,
                color = when {
                    isListening -> SignalCrimson
                    isSpeaking -> SignalAmber
                    else -> hudColors.primary
                },
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(64.dp)
                    .testTag("mic_toggle_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            isListening || isSpeaking -> Icons.Filled.Stop
                            else -> Icons.Filled.Mic
                        },
                        contentDescription = when {
                            isListening -> stringResource(R.string.action_stop_listening)
                            isSpeaking -> stringResource(R.string.action_stop_speaking)
                            else -> stringResource(R.string.action_speak)
                        },
                        tint = VoidBlack,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Button(
                onClick = { onSendCommand("Give me a crisp tactical briefing for today.") },
                colors = ButtonDefaults.buttonColors(
                    containerColor = hudColors.primary.copy(alpha = 0.16f),
                    contentColor = hudColors.primaryGlow
                ),
                border = BorderStroke(1.dp, hudColors.primary.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.testTag("briefing_chip_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Briefing",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Direct Text Directive Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = commandInput,
                onValueChange = { commandInput = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.command_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = hudColors.primary,
                    unfocusedBorderColor = hudColors.hairlineBorder,
                    focusedContainerColor = hudColors.glassSurface,
                    unfocusedContainerColor = hudColors.glassSurface,
                    cursorColor = hudColors.primary,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (commandInput.isNotBlank()) {
                            onSendCommand(commandInput)
                            commandInput = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("command_input_field")
            )

            Surface(
                onClick = {
                    if (commandInput.isNotBlank()) {
                        onSendCommand(commandInput)
                        commandInput = ""
                    }
                },
                shape = CircleShape,
                color = if (commandInput.isNotBlank()) hudColors.primary else hudColors.glassSurface,
                border = BorderStroke(1.dp, hudColors.hairlineBorder),
                modifier = Modifier
                    .size(50.dp)
                    .testTag("send_command_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.action_send),
                        tint = if (commandInput.isNotBlank()) VoidBlack else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
