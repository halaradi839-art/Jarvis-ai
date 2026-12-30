package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiPersona
import com.example.data.CallLogEntity
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SimCard
import com.example.ui.ScheduledCallback
import com.example.ui.components.HudGlassCard
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalHudColors
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CALLBACK_DELAYS = listOf(
    5 to "5 sec",
    15 to "15 sec",
    30 to "30 sec",
    60 to "1 min",
    300 to "5 min"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CallsScreen(
    activePersona: AiPersona,
    isPhoneAccountEnabled: Boolean,
    scheduledCallback: ScheduledCallback?,
    savedPhoneNumber: String,
    callLogs: List<CallLogEntity>,
    onSelectPersona: (AiPersona) -> Unit,
    onCallNow: (topic: String) -> Unit,
    onScheduleCall: (delaySeconds: Int, topic: String) -> Unit,
    onCancelCallback: () -> Unit,
    onOpenPhoneAccountSettings: () -> Unit,
    onPreviewVoice: () -> Unit,
    onSaveContact: (AiPersona) -> Unit,
    onCallContact: (AiPersona) -> Unit,
    isWhatsAppInstalled: Boolean,
    isWhatsAppAccessEnabled: Boolean,
    whatsappBotNumber: String,
    whatsappAutoReply: Boolean,
    whatsappReadAloud: Boolean,
    onOpenWhatsAppAccessSettings: () -> Unit,
    onSaveWhatsAppBotNumber: (String) -> Unit,
    onToggleWhatsAppAutoReply: (Boolean) -> Unit,
    onToggleWhatsAppReadAloud: (Boolean) -> Unit,
    onOpenWhatsAppChat: (String) -> Unit,
    onShareLatestReplyToWhatsApp: () -> Unit,
    onOpenSystemDialer: (phoneNumber: String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hudColors = LocalHudColors.current
    val clipboard = LocalClipboardManager.current
    var topicInput by rememberSaveable { mutableStateOf("") }
    var showAllContacts by rememberSaveable { mutableStateOf(false) }
    var waNumberDraft by rememberSaveable(whatsappBotNumber) { mutableStateOf(whatsappBotNumber) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Header
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "CALLBACK HUB",
                        style = MaterialTheme.typography.titleLarge,
                        color = hudColors.primaryGlow
                    )
                    Text(
                        text = "${activePersona.displayName} · ${activePersona.callerNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("calls_settings_button")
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

        // 1-Tap AI Caller Switcher Strip
        item(key = "persona_picker") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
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
                        modifier = Modifier.testTag("calls_persona_chip_${persona.name.lowercase()}")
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
        }

        // Active Countdown Banner
        item(key = "countdown_card") {
            AnimatedVisibility(visible = scheduledCallback != null) {
                scheduledCallback?.let { cb ->
                    val progress = if (cb.totalSeconds > 0) {
                        cb.remainingSeconds.toFloat() / cb.totalSeconds.toFloat()
                    } else 0f
                    HudGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                        borderColor = SignalAmber.copy(alpha = 0.7f),
                        backgroundColor = SignalAmber.copy(alpha = 0.1f),
                        showCornerBrackets = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ARMED CALLBACK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalAmber
                                )
                                Text(
                                    text = formatDuration(cb.remainingSeconds),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = cb.topic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onCancelCallback,
                                modifier = Modifier.testTag("cancel_scheduled_call_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_cancel_timer),
                                    tint = SignalAmber
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = SignalAmber,
                            trackColor = SignalAmber.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                    }
                }
            }
        }

        // Instant & Scheduled Callback Launcher
        item(key = "launcher") {
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                showCornerBrackets = true
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PhoneInTalk,
                        contentDescription = null,
                        tint = hudColors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "HAVE ${activePersona.shortName.uppercase()} CALL YOU",
                        style = MaterialTheme.typography.labelLarge,
                        color = hudColors.primaryGlow
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Calls from ${activePersona.callerNumber} with ${activePersona.shortName}'s voice and live two-way conversation.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.callback_topic_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = hudColors.primary,
                        unfocusedBorderColor = hudColors.hairlineBorder,
                        cursorColor = hudColors.primary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("call_topic_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onCallNow(topicInput) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = hudColors.primary,
                            contentColor = VoidBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("call_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CALL ME NOW",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = onPreviewVoice,
                        border = BorderStroke(1.dp, hudColors.primary.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = hudColors.primaryGlow),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("preview_active_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Preview AI voice",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                // Native Android Phone App Calling Account Card
                HudGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (isPhoneAccountEnabled) SignalEmerald.copy(alpha = 0.6f)
                    else hudColors.secondary.copy(alpha = 0.55f),
                    backgroundColor = if (isPhoneAccountEnabled) SignalEmerald.copy(alpha = 0.1f)
                    else hudColors.secondary.copy(alpha = 0.08f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SimCard,
                                contentDescription = null,
                                tint = if (isPhoneAccountEnabled) SignalEmerald else hudColors.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isPhoneAccountEnabled) "PHONE APP CALLING: ON" else "RING IN PHONE APP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPhoneAccountEnabled) SignalEmerald else hudColors.secondary
                                )
                                Text(
                                    text = if (isPhoneAccountEnabled) {
                                        "Calls route through your system Phone screen."
                                    } else {
                                        "Enable 'Jarvis Reborn Network' in Calling Accounts."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 2
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenPhoneAccountSettings,
                            border = BorderStroke(
                                1.dp,
                                (if (isPhoneAccountEnabled) SignalEmerald else hudColors.secondary).copy(alpha = 0.65f)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isPhoneAccountEnabled) SignalEmerald else hudColors.secondary
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("enable_phone_account_button")
                        ) {
                            Text(
                                text = if (isPhoneAccountEnabled) "Manage" else "Enable",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SCHEDULE CALLBACK",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CALLBACK_DELAYS.forEach { (secs, label) ->
                        OutlinedButton(
                            onClick = { onScheduleCall(secs, topicInput) },
                            border = BorderStroke(1.dp, hudColors.hairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = hudColors.primaryGlow),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("schedule_call_${secs}s")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // AI Phone Contacts Directory (Save to Phone Contacts & Dial from Phone App)
        item(key = "ai_contacts_card") {
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                borderColor = activePersona.defaultTheme.primary.copy(alpha = 0.55f),
                showCornerBrackets = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Contacts,
                            contentDescription = null,
                            tint = activePersona.defaultTheme.primaryGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "PHONE CONTACT NUMBER",
                            style = MaterialTheme.typography.labelLarge,
                            color = activePersona.defaultTheme.primaryGlow
                        )
                    }
                    OutlinedButton(
                        onClick = { showAllContacts = !showAllContacts },
                        border = BorderStroke(1.dp, hudColors.hairlineBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("toggle_all_contacts_button")
                    ) {
                        Text(
                            text = if (showAllContacts) "Hide All" else "All 6",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Save ${activePersona.displayName} to your Contacts app, then enable 'Jarvis Reborn Network' in Calling Accounts to dial them directly from your Phone app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = VoidBlack.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, activePersona.defaultTheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activePersona.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = activePersona.defaultTheme.primaryGlow
                            )
                            Text(
                                text = activePersona.callerNumber,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(activePersona.callerNumber))
                            },
                            modifier = Modifier.testTag("copy_persona_number_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy ${activePersona.displayName} phone number",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveContact(activePersona) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activePersona.defaultTheme.primary,
                            contentColor = VoidBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_contact_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save Contact",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { onOpenSystemDialer(activePersona.callerNumber) },
                        border = BorderStroke(1.dp, activePersona.defaultTheme.primary.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = activePersona.defaultTheme.primaryGlow),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dial_contact_in_phone_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Dialpad,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open in Phone",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
                AnimatedVisibility(visible = showAllContacts) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiPersona.entries.forEach { persona ->
                            Surface(
                                color = hudColors.glassSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, persona.defaultTheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = persona.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = persona.defaultTheme.primaryGlow,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${persona.callerNumber} · ${persona.tagline}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onSaveContact(persona) },
                                            modifier = Modifier.testTag("save_contact_${persona.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PersonAdd,
                                                contentDescription = "Save ${persona.displayName} contact",
                                                tint = persona.defaultTheme.primaryGlow,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onCallContact(persona) },
                                            modifier = Modifier.testTag("call_contact_${persona.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Call,
                                                contentDescription = "Call ${persona.displayName}",
                                                tint = SignalEmerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // WhatsApp Voice & Auto-Reply Bridge
        item(key = "whatsapp_bridge_card") {
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                borderColor = SignalEmerald.copy(alpha = 0.55f),
                backgroundColor = SignalEmerald.copy(alpha = 0.06f),
                showCornerBrackets = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = null,
                            tint = SignalEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "WHATSAPP VOICE & REPLY BRIDGE",
                            style = MaterialTheme.typography.labelLarge,
                            color = SignalEmerald
                        )
                    }
                    Surface(
                        color = (if (isWhatsAppAccessEnabled) SignalEmerald else SignalAmber).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = when {
                                isWhatsAppAccessEnabled -> "LINKED"
                                isWhatsAppInstalled -> "READY"
                                else -> "NOT FOUND"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isWhatsAppAccessEnabled) SignalEmerald else SignalAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "WhatsApp blocks third-party apps from joining private WhatsApp voice calls. Use Talk Live below for instant two-way voice calls, or enable WhatsApp Auto-Reply so ${activePersona.shortName} reads alerts aloud and replies to your WhatsApp messages directly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onCallContact(activePersona) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalEmerald,
                        contentColor = VoidBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("whatsapp_talk_live_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhoneInTalk,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Talk Live With ${activePersona.shortName}",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = VoidBlack.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        (if (isWhatsAppAccessEnabled) SignalEmerald else hudColors.hairlineBorder).copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (isWhatsAppAccessEnabled) SignalEmerald else hudColors.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isWhatsAppAccessEnabled) "Notification Access: ON" else "Enable Notification Access",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Lets ${activePersona.shortName} answer WhatsApp messages via reply action.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenWhatsAppAccessSettings,
                                border = BorderStroke(
                                    1.dp,
                                    (if (isWhatsAppAccessEnabled) SignalEmerald else hudColors.secondary).copy(alpha = 0.65f)
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (isWhatsAppAccessEnabled) SignalEmerald else hudColors.secondary
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("whatsapp_access_settings_button")
                            ) {
                                Text(
                                    text = if (isWhatsAppAccessEnabled) "Manage" else "Allow",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI Auto-Reply on WhatsApp",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Sends real ${activePersona.shortName} replies to incoming chats.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = whatsappAutoReply,
                                onCheckedChange = onToggleWhatsAppAutoReply,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = VoidBlack,
                                    checkedTrackColor = SignalEmerald
                                ),
                                modifier = Modifier.testTag("whatsapp_auto_reply_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Read WhatsApp Calls & Chats Aloud",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Speaks incoming WhatsApp alerts and replies out loud.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = whatsappReadAloud,
                                onCheckedChange = onToggleWhatsAppReadAloud,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = VoidBlack,
                                    checkedTrackColor = SignalEmerald
                                ),
                                modifier = Modifier.testTag("whatsapp_read_aloud_switch")
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = waNumberDraft,
                    onValueChange = { waNumberDraft = it },
                    placeholder = {
                        Text(
                            text = "Real WhatsApp / Bot number (e.g. +1 555 123 4567)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SignalEmerald,
                        unfocusedBorderColor = hudColors.hairlineBorder,
                        cursorColor = SignalEmerald,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("whatsapp_bot_number_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSaveWhatsAppBotNumber(waNumberDraft)
                            if (waNumberDraft.filter { it.isDigit() }.length >= 7) {
                                onOpenWhatsAppChat(waNumberDraft)
                            }
                        },
                        border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalEmerald),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whatsapp_open_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open Chat",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onShareLatestReplyToWhatsApp,
                        border = BorderStroke(1.dp, hudColors.hairlineBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = hudColors.primaryGlow),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whatsapp_share_reply_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Share Reply",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Real Carrier Phone Dialer Bridge
        item(key = "dialer_bridge") {
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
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
                            imageVector = Icons.Filled.Dialpad,
                            contentDescription = null,
                            tint = hudColors.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "SYSTEM PHONE DIALER",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = if (savedPhoneNumber.isNotBlank()) {
                                    "Saved: $savedPhoneNumber"
                                } else {
                                    "Add your number in Settings for quick carrier dial"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onOpenSystemDialer(savedPhoneNumber) },
                        border = BorderStroke(1.dp, hudColors.secondary.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = hudColors.secondary),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("open_dialer_button")
                    ) {
                        Text(
                            text = "Dial",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // History Section Header
        item(key = "history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = hudColors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "RECENT CALL LOG",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }
        }

        if (callLogs.isEmpty()) {
            item(key = "empty_calls") {
                HudGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.empty_calls_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.empty_calls_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        } else {
            items(callLogs, key = { it.id }) { log ->
                CallLogRow(log = log)
            }
        }
    }
}

@Composable
private fun CallLogRow(log: CallLogEntity) {
    val hudColors = LocalHudColors.current
    val timeFormat = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault())
    val (icon, tint) = when (log.status) {
        "COMPLETED" -> Icons.Filled.PhoneInTalk to SignalEmerald
        "DECLINED" -> Icons.Filled.CallMissed to SignalCrimson
        "CANCELLED" -> Icons.Filled.Close to SignalAmber
        else -> Icons.AutoMirrored.Filled.CallMade to hudColors.primaryGlow
    }
    HudGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = log.topic,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${log.status} · ${timeFormat.format(Date(log.timestamp))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            if (log.durationSeconds > 0) {
                Text(
                    text = formatDuration(log.durationSeconds),
                    style = MaterialTheme.typography.labelLarge,
                    color = hudColors.primaryGlow
                )
            }
        }
    }
}
