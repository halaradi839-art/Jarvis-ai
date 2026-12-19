package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CallLogEntity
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
    scheduledCallback: ScheduledCallback?,
    savedPhoneNumber: String,
    callLogs: List<CallLogEntity>,
    onCallNow: (topic: String) -> Unit,
    onScheduleCall: (delaySeconds: Int, topic: String) -> Unit,
    onCancelCallback: () -> Unit,
    onOpenSystemDialer: (phoneNumber: String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hudColors = LocalHudColors.current
    var topicInput by rememberSaveable { mutableStateOf("") }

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
                        text = "INCOMING AI VOICE LINE",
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
                        text = "HAVE JARVIS CALL YOU",
                        style = MaterialTheme.typography.labelLarge,
                        color = hudColors.primaryGlow
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Trigger a live voice call with ringtone, vibration, holographic caller screen, and two-way Gemini conversation.",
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
                Button(
                    onClick = { onCallNow(topicInput) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = hudColors.primary,
                        contentColor = VoidBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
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
