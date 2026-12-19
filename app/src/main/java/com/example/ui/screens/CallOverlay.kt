package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.CallPhase
import com.example.ui.CallState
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
fun CallOverlay(
    callState: CallState,
    visualState: JarvisVisualState,
    audioLevel: Float,
    spectrum: List<Float>,
    isListening: Boolean,
    isSpeaking: Boolean,
    partialTranscript: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onTalkTap: () -> Unit,
    onSendCallMessage: (String) -> Unit
) {
    if (callState.phase == CallPhase.IDLE) return

    BackHandler {
        if (callState.phase == CallPhase.RINGING) onDecline() else onEndCall()
    }

    val hudColors = LocalHudColors.current
    var showTextReply by rememberSaveable { mutableStateOf(false) }
    var callTextDraft by rememberSaveable { mutableStateOf("") }

    val accent = if (callState.phase == CallPhase.RINGING) SignalAmber else SignalEmerald

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF040B14),
                        accent.copy(alpha = 0.14f),
                        VoidBlack
                    )
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Caller ID & Timer
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HudStatusPill(
                    label = if (callState.phase == CallPhase.RINGING) {
                        stringResource(R.string.status_ringing)
                    } else {
                        "ENCRYPTED · ${formatDuration(callState.durationSeconds)}"
                    },
                    dotColor = accent
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = callState.callerName,
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${callState.callerNumber} · ${if (callState.viaNativePhoneApp) "PHONE APP" else "DIRECT LINK"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = callState.topic,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Center Holographic Visualizer + Live Caption
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    HolographicCore(
                        state = if (callState.phase == CallPhase.RINGING) {
                            JarvisVisualState.RINGING
                        } else {
                            visualState
                        },
                        audioLevel = audioLevel,
                        spectrum = spectrum,
                        contentDesc = stringResource(R.string.cd_holo_core)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                HoloWaveformBar(
                    spectrum = spectrum,
                    activeColor = accent,
                    isActive = callState.phase == CallPhase.RINGING || isListening || isSpeaking,
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .widthIn(max = 280.dp)
                        .height(26.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (callState.phase == CallPhase.ACTIVE) {
                    HudGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        borderColor = accent.copy(alpha = 0.45f),
                        showCornerBrackets = true,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = when {
                                isListening && partialTranscript.isNotBlank() -> "YOU: \"$partialTranscript\""
                                isListening -> "LISTENING ON SECURE LINE…"
                                else -> callState.liveCaption.ifBlank { "Channel open. Speak anytime." }
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isListening) hudColors.primaryGlow else TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Text(
                        text = "Incoming holographic voice link…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom Call Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                if (callState.phase == CallPhase.RINGING) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallRoundButton(
                            icon = Icons.Filled.CallEnd,
                            label = "Decline",
                            containerColor = SignalCrimson,
                            iconTint = VoidBlack,
                            contentDesc = stringResource(R.string.action_decline_call),
                            sizeDp = 72,
                            testTag = "decline_call_button",
                            onClick = onDecline
                        )
                        CallRoundButton(
                            icon = Icons.Filled.Call,
                            label = "Answer",
                            containerColor = SignalEmerald,
                            iconTint = VoidBlack,
                            contentDesc = stringResource(R.string.action_accept_call),
                            sizeDp = 72,
                            testTag = "accept_call_button",
                            onClick = onAccept
                        )
                    }
                } else {
                    AnimatedVisibility(visible = showTextReply) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = callTextDraft,
                                onValueChange = { callTextDraft = it },
                                placeholder = {
                                    Text(
                                        text = "Type during call…",
                                        color = TextMuted,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = hudColors.hairlineBorder,
                                    focusedContainerColor = hudColors.glassSurface,
                                    unfocusedContainerColor = hudColors.glassSurface,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (callTextDraft.isNotBlank()) {
                                            onSendCallMessage(callTextDraft)
                                            callTextDraft = ""
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("call_text_input")
                            )
                            Surface(
                                onClick = {
                                    if (callTextDraft.isNotBlank()) {
                                        onSendCallMessage(callTextDraft)
                                        callTextDraft = ""
                                    }
                                },
                                shape = CircleShape,
                                color = accent,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = stringResource(R.string.action_send),
                                        tint = VoidBlack,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallRoundButton(
                            icon = if (callState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = if (callState.isMuted) "Muted" else "Talk",
                            containerColor = when {
                                callState.isMuted -> SignalCrimson.copy(alpha = 0.25f)
                                isListening -> hudColors.primary
                                else -> hudColors.glassSurface
                            },
                            iconTint = if (isListening) VoidBlack else TextPrimary,
                            contentDesc = stringResource(R.string.action_mute),
                            sizeDp = 56,
                            borderColor = if (callState.isMuted) SignalCrimson else hudColors.hairlineBorder,
                            testTag = "call_talk_button",
                            onClick = { if (callState.isMuted) onToggleMute() else onTalkTap() }
                        )
                        CallRoundButton(
                            icon = if (callState.isSpeakerEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            label = "Voice",
                            containerColor = if (callState.isSpeakerEnabled) {
                                hudColors.glassSurface
                            } else {
                                SignalAmber.copy(alpha = 0.25f)
                            },
                            iconTint = if (callState.isSpeakerEnabled) TextPrimary else SignalAmber,
                            contentDesc = stringResource(R.string.action_speaker),
                            sizeDp = 56,
                            borderColor = hudColors.hairlineBorder,
                            testTag = "call_speaker_button",
                            onClick = onToggleSpeaker
                        )
                        CallRoundButton(
                            icon = Icons.Filled.Keyboard,
                            label = "Type",
                            containerColor = if (showTextReply) hudColors.primary.copy(alpha = 0.28f) else hudColors.glassSurface,
                            iconTint = TextPrimary,
                            contentDesc = "Toggle call keyboard",
                            sizeDp = 56,
                            borderColor = hudColors.hairlineBorder,
                            testTag = "call_keyboard_toggle",
                            onClick = { showTextReply = !showTextReply }
                        )
                        CallRoundButton(
                            icon = Icons.Filled.CallEnd,
                            label = "End",
                            containerColor = SignalCrimson,
                            iconTint = VoidBlack,
                            contentDesc = stringResource(R.string.action_end_call),
                            sizeDp = 56,
                            testTag = "end_call_button",
                            onClick = onEndCall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CallRoundButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    iconTint: Color,
    contentDesc: String,
    sizeDp: Int,
    borderColor: Color? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            border = borderColor?.let { BorderStroke(1.dp, it) },
            modifier = Modifier
                .size(sizeDp.dp)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = iconTint,
                    modifier = Modifier.size((sizeDp * 0.44f).dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}
