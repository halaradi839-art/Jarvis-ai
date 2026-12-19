package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MessageEntity
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.LocalHudColors
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_PROMPTS = listOf(
    "Switch to Edith",
    "Activate Dum-E",
    "Call me in 10 seconds",
    "Switch to Friday",
    "Tell me a clever tech joke"
)

@Composable
fun CommsScreen(
    messages: List<MessageEntity>,
    activePersonaName: String,
    streamingText: String,
    isListening: Boolean,
    isProcessing: Boolean,
    onSendCommand: (String) -> Unit,
    onToggleMic: () -> Unit,
    onReplayMessage: (String) -> Unit,
    onClearLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hudColors = LocalHudColors.current
    val context = LocalContext.current
    var draft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText.length) {
        val target = messages.size + if (streamingText.isNotBlank()) 1 else 0
        if (target > 0) {
            listState.animateScrollToItem(target - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "COMMS LOG",
                    style = MaterialTheme.typography.titleLarge,
                    color = hudColors.primaryGlow
                )
                Text(
                    text = "${messages.size} TRANSMISSIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearLog,
                    modifier = Modifier.testTag("clear_comms_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_clear_log),
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick-prompt horizontal chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_PROMPTS.forEachIndexed { idx, prompt ->
                AssistChip(
                    onClick = { onSendCommand(prompt) },
                    label = {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = hudColors.glassSurface,
                        labelColor = hudColors.primaryGlow
                    ),
                    border = BorderStroke(1.dp, hudColors.hairlineBorder),
                    modifier = Modifier.testTag("quick_prompt_$idx")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Transcript List or Empty State
        if (messages.isEmpty() && streamingText.isBlank()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Forum,
                        contentDescription = null,
                        tint = hudColors.primary.copy(alpha = 0.45f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.empty_comms_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.empty_comms_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    MessageBubble(
                        message = msg,
                        onReplay = { onReplayMessage(msg.text) },
                        onCopy = { copyToClipboard(context, msg.text) }
                    )
                }
                if (streamingText.isNotBlank() || isProcessing) {
                    item(key = "streaming_bubble") {
                        MessageBubble(
                            message = MessageEntity(
                                id = -1L,
                                role = "jarvis",
                                text = streamingText.ifBlank { "Analyzing directive…" },
                                personaName = activePersonaName
                            ),
                            onReplay = {},
                            onCopy = {},
                            isStreaming = true
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Composer Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onToggleMic,
                shape = CircleShape,
                color = if (isListening) SignalCrimson else hudColors.primary.copy(alpha = 0.16f),
                border = BorderStroke(
                    1.dp,
                    if (isListening) SignalCrimson else hudColors.primary.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("comms_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isListening) {
                            stringResource(R.string.action_stop_listening)
                        } else {
                            stringResource(R.string.action_speak)
                        },
                        tint = if (isListening) VoidBlack else hudColors.primaryGlow,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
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
                        if (draft.isNotBlank()) {
                            onSendCommand(draft)
                            draft = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("comms_input_field")
            )

            Surface(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSendCommand(draft)
                        draft = ""
                    }
                },
                shape = CircleShape,
                color = if (draft.isNotBlank()) hudColors.primary else hudColors.glassSurface,
                border = BorderStroke(1.dp, hudColors.hairlineBorder),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("comms_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.action_send),
                        tint = if (draft.isNotBlank()) VoidBlack else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: MessageEntity,
    onReplay: () -> Unit,
    onCopy: () -> Unit,
    isStreaming: Boolean = false
) {
    val hudColors = LocalHudColors.current
    val isUser = message.role == "user"
    val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        HudGlassCard(
            modifier = Modifier.widthIn(max = 320.dp),
            borderColor = when {
                message.isError -> SignalCrimson.copy(alpha = 0.7f)
                isUser -> hudColors.primary.copy(alpha = 0.45f)
                else -> hudColors.hairlineBorder
            },
            backgroundColor = when {
                message.isError -> SignalCrimson.copy(alpha = 0.12f)
                isUser -> hudColors.primary.copy(alpha = 0.14f)
                else -> hudColors.glassSurface
            },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isUser) "YOU" else message.personaName,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        message.isError -> SignalCrimson
                        isUser -> hudColors.primaryGlow
                        else -> hudColors.primary
                    }
                )
                if (message.isFromCall) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = SignalEmerald,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "CALL",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalEmerald
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (!isStreaming) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (message.isError) SignalCrimson else TextPrimary
            )
            if (!isUser && !isStreaming && !message.isError) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onReplay) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.action_replay),
                            tint = hudColors.primaryGlow,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Jarvis message", text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}
