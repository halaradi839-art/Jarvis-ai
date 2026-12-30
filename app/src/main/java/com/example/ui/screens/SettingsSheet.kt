package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import com.example.R
import com.example.buddy.BuddySettingsCard
import com.example.buddy.BuddySize
import com.example.buddy.BuddyStyle
import com.example.buddy.BuddySuit
import com.example.core.AppCheckStatus
import com.example.core.CustomApiConfig
import com.example.data.AiPersona
import com.example.data.UserSettings
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.HudTheme
import com.example.ui.theme.LocalHudColors
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun SettingsScreen(
    settings: UserSettings,
    customApiConfig: CustomApiConfig,
    onSaveCustomApiKey: (apiKey: String, modelOverride: String) -> Unit,
    onClearCustomApiKey: () -> Unit,
    onUpdateUserName: (String) -> Unit,
    onUpdatePhoneNumber: (String) -> Unit,
    onUpdateHudTheme: (HudTheme) -> Unit,
    onUpdateBuddyStyle: (BuddyStyle) -> Unit,
    onUpdateBuddySuit: (BuddySuit) -> Unit,
    onUpdateBuddySize: (BuddySize) -> Unit,
    onRequestNotifications: () -> Unit,
    onSelectPersona: (AiPersona) -> Unit,
    onPreviewVoice: (AiPersona) -> Unit,
    onUpdateTtsRate: (Float) -> Unit,
    onUpdateTtsPitch: (Float) -> Unit,
    onUpdateAutoSpeak: (Boolean) -> Unit,
    onUpdateHandsFreeLoop: (Boolean) -> Unit,
    onUpdateHaptics: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val hudColors = LocalHudColors.current
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
    var phoneDraft by remember(settings.phoneNumber) { mutableStateOf(settings.phoneNumber) }
    var apiKeyDraft by remember(customApiConfig.apiKey) { mutableStateOf(customApiConfig.apiKey) }
    var modelDraft by remember(customApiConfig.modelOverride) { mutableStateOf(customApiConfig.modelOverride) }
    var showApiKey by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.96f))
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = hudColors.primaryGlow
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.settings_title).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = hudColors.primaryGlow
                )
            }

            // Custom API Key Card (Bring Your Own Gemini API Key)
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                borderColor = if (customApiConfig.isEnabled) SignalEmerald.copy(alpha = 0.65f) else hudColors.hairlineBorder
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = null,
                        tint = if (customApiConfig.isEnabled) SignalEmerald else hudColors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CUSTOM GEMINI API KEY",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (customApiConfig.isEnabled) SignalEmerald else hudColors.primary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (customApiConfig.isEnabled) {
                        "Active: ${customApiConfig.maskedPreview} (bypassing Firebase App Check)"
                    } else {
                        "Optional: enter your own key from aistudio.google.com/apikey to bypass Firebase. Stored encrypted on this device only."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (customApiConfig.isEnabled) SignalEmerald else TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    label = { Text("Gemini API key") },
                    placeholder = { Text("AIza...", color = TextMuted) },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { showApiKey = !showApiKey },
                            modifier = Modifier.testTag("toggle_api_key_visibility")
                        ) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                                tint = TextSecondary
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = hudColors.primary,
                        unfocusedBorderColor = hudColors.hairlineBorder,
                        focusedLabelColor = hudColors.primaryGlow,
                        unfocusedLabelColor = TextSecondary,
                        cursorColor = hudColors.primary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_api_key_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = modelDraft,
                    onValueChange = { modelDraft = it },
                    label = { Text("Custom model (optional)") },
                    placeholder = { Text("Default: gemini-4-hydrogen", color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = hudColors.primary,
                        unfocusedBorderColor = hudColors.hairlineBorder,
                        focusedLabelColor = hudColors.primaryGlow,
                        unfocusedLabelColor = TextSecondary,
                        cursorColor = hudColors.primary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_model_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveCustomApiKey(apiKeyDraft, modelDraft) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = hudColors.primary,
                            contentColor = VoidBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_api_key_button")
                    ) {
                        Text(
                            text = "SAVE KEY",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    if (customApiConfig.isEnabled || apiKeyDraft.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                apiKeyDraft = ""
                                modelDraft = ""
                                onClearCustomApiKey()
                            },
                            border = BorderStroke(1.dp, hudColors.hairlineBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("clear_api_key_button")
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Full-body Pixel-Art Buddy & Suit Menu Card
            BuddySettingsCard(
                buddyStyle = settings.buddyStyle,
                buddySuit = settings.buddySuit,
                buddySize = settings.buddySize,
                personaName = settings.aiPersona.displayName,
                onStyleChange = onUpdateBuddyStyle,
                onSuitChange = onUpdateBuddySuit,
                onSizeChange = onUpdateBuddySize,
                onBeforeStartOverlay = onRequestNotifications
            )

            // AI Persona Roster Card
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Text(
                    text = "AI ASSISTANT ROSTER",
                    style = MaterialTheme.typography.labelLarge,
                    color = hudColors.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Switch between unique Stark-lab AI personalities, voices, and HUD signatures.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiPersona.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { persona ->
                                val selected = persona == settings.aiPersona
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) persona.defaultTheme.primary.copy(alpha = 0.2f)
                                            else VoidBlack.copy(alpha = 0.45f)
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) persona.defaultTheme.primary
                                            else hudColors.hairlineBorder,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectPersona(persona) }
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                        .testTag("settings_persona_${persona.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(persona.defaultTheme.primary)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = persona.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) persona.defaultTheme.primaryGlow else TextPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = persona.tagline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = persona.formattedCallerNumber(settings.contactCountryCode),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(
                                        onClick = { onPreviewVoice(persona) },
                                        modifier = Modifier.testTag("preview_persona_${persona.name.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Preview ${persona.displayName} voice",
                                            tint = if (selected) persona.defaultTheme.primaryGlow else TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Identity Card
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Text(
                    text = "IDENTITY & CONTACT",
                    style = MaterialTheme.typography.labelLarge,
                    color = hudColors.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = {
                        nameDraft = it
                        onUpdateUserName(it)
                    },
                    label = { Text(stringResource(R.string.settings_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = hudColors.primary,
                        unfocusedBorderColor = hudColors.hairlineBorder,
                        focusedLabelColor = hudColors.primaryGlow,
                        unfocusedLabelColor = TextSecondary,
                        cursorColor = hudColors.primary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = phoneDraft,
                    onValueChange = {
                        phoneDraft = it
                        onUpdatePhoneNumber(it)
                    },
                    label = { Text(stringResource(R.string.settings_phone_label)) },
                    placeholder = { Text("+1 555 010 9900", color = TextMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = hudColors.primary,
                        unfocusedBorderColor = hudColors.hairlineBorder,
                        focusedLabelColor = hudColors.primaryGlow,
                        unfocusedLabelColor = TextSecondary,
                        cursorColor = hudColors.primary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_phone_input")
                )
            }

            // Holographic Theme Picker
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_theme_label).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = hudColors.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HudTheme.entries.forEach { theme ->
                        val selected = theme == settings.hudTheme
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onUpdateHudTheme(theme) }
                                .padding(6.dp)
                                .testTag("theme_option_${theme.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(theme.primary.copy(alpha = 0.25f))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) theme.primary else theme.primary.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(theme.primary)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = VoidBlack,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = theme.displayName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) theme.primaryGlow else TextSecondary
                            )
                        }
                    }
                }
            }

            // Vocal Synthesis Tuning
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Text(
                    text = "VOCAL SYNTHESIS",
                    style = MaterialTheme.typography.labelLarge,
                    color = hudColors.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_voice_rate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "%.2fx".format(settings.ttsRate),
                        style = MaterialTheme.typography.labelLarge,
                        color = hudColors.primaryGlow
                    )
                }
                Slider(
                    value = settings.ttsRate,
                    onValueChange = onUpdateTtsRate,
                    valueRange = 0.7f..1.4f,
                    colors = SliderDefaults.colors(
                        thumbColor = hudColors.primary,
                        activeTrackColor = hudColors.primary,
                        inactiveTrackColor = hudColors.primary.copy(alpha = 0.2f)
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_voice_pitch),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "%.2f".format(settings.ttsPitch),
                        style = MaterialTheme.typography.labelLarge,
                        color = hudColors.primaryGlow
                    )
                }
                Slider(
                    value = settings.ttsPitch,
                    onValueChange = onUpdateTtsPitch,
                    valueRange = 0.7f..1.3f,
                    colors = SliderDefaults.colors(
                        thumbColor = hudColors.primary,
                        activeTrackColor = hudColors.primary,
                        inactiveTrackColor = hudColors.primary.copy(alpha = 0.2f)
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onTestVoice,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = hudColors.primary.copy(alpha = 0.16f),
                        contentColor = hudColors.primaryGlow
                    ),
                    border = BorderStroke(1.dp, hudColors.primary.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_test_voice),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Behavior Toggles
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Text(
                    text = "SYSTEM PROTOCOLS",
                    style = MaterialTheme.typography.labelLarge,
                    color = hudColors.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    title = stringResource(R.string.settings_auto_speak),
                    subtitle = "Speak Jarvis replies aloud automatically",
                    checked = settings.autoSpeak,
                    onCheckedChange = onUpdateAutoSpeak
                )
                ToggleRow(
                    title = stringResource(R.string.settings_hands_free),
                    subtitle = "Re-open mic after Jarvis speaks during calls",
                    checked = settings.handsFreeCallLoop,
                    onCheckedChange = onUpdateHandsFreeLoop
                )
                ToggleRow(
                    title = stringResource(R.string.settings_haptics),
                    subtitle = "Tactile pulse on controls and incoming calls",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onUpdateHaptics
                )
            }

            if (BuildConfig.DEBUG) {
                val context = LocalContext.current
                var useDeviceDebug by remember {
                    mutableStateOf(AppCheckStatus.isDeviceDebugModeEnabled(context))
                }
                var debugToken by remember {
                    mutableStateOf(
                        if (useDeviceDebug || AppCheckStatus.activeProviderLabel.startsWith("Debug")) {
                            runCatching { AppCheckStatus.readOrCreateDeviceDebugToken(context) }.getOrNull().orEmpty()
                        } else {
                            ""
                        }
                    )
                }
                HudGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Text(
                        text = "FIREBASE APP CHECK",
                        style = MaterialTheme.typography.labelLarge,
                        color = hudColors.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Active mode: ${AppCheckStatus.activeProviderLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ToggleRow(
                        title = "Use Phone Debug Token",
                        subtitle = "For sideloaded APKs (restart app after toggling)",
                        checked = useDeviceDebug,
                        onCheckedChange = { enabled ->
                            useDeviceDebug = enabled
                            debugToken = AppCheckStatus.setDeviceDebugMode(context, enabled).orEmpty()
                            Toast.makeText(
                                context,
                                if (enabled) "Debug token mode ON — copy token, add to Firebase, then restart app."
                                else "Restart app to switch back to reCAPTCHA Enterprise.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    )
                    if (debugToken.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = debugToken,
                            style = MaterialTheme.typography.labelSmall,
                            color = hudColors.primaryGlow
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("App Check Debug Token", debugToken))
                                Toast.makeText(context, "Debug token copied", Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, hudColors.primary.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("copy_appcheck_token_button")
                        ) {
                            Text(
                                text = "COPY DEBUG TOKEN",
                                style = MaterialTheme.typography.labelLarge,
                                color = hudColors.primaryGlow
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val hudColors = LocalHudColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidBlack,
                checkedTrackColor = hudColors.primary,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = hudColors.glassSurface
            )
        )
    }
}
