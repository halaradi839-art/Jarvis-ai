package com.example.buddy

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.LocalHudColors
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun BuddySettingsCard(
    buddyStyle: BuddyStyle,
    buddySuit: BuddySuit,
    buddySize: BuddySize,
    personaName: String,
    onStyleChange: (BuddyStyle) -> Unit,
    onSuitChange: (BuddySuit) -> Unit,
    onSizeChange: (BuddySize) -> Unit,
    onBeforeStartOverlay: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hudColors = LocalHudColors.current
    val accentArgb = hudColors.primary.toArgb()
    val isOverlayRunning by BuddyOverlayState.isRunning.collectAsStateWithLifecycle()
    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    LifecycleResumeEffect(Unit) {
        hasOverlayPermission = Settings.canDrawOverlays(context)
        onPauseOrDispose {}
    }

    HudGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
        borderColor = when {
            isOverlayRunning -> SignalEmerald.copy(alpha = 0.65f)
            buddySuit.isSymbiote -> Color.White.copy(alpha = 0.45f)
            else -> hudColors.hairlineBorder
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PIXEL BUDDY & SUIT MENU",
                style = MaterialTheme.typography.labelLarge,
                color = if (isOverlayRunning) SignalEmerald else hudColors.primary
            )
            Text(
                text = if (isOverlayRunning) "ACTIVE" else if (hasOverlayPermission) "READY" else "NEEDS PERMISSION",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverlayRunning) SignalEmerald else TextMuted
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Sharp comic pixel-art full-body buddy for all apps and home screen. Now featuring 18 suits including Doom, Infamous, 2099, Superior, Iron Thor, Punisher WM & more.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Live animated hi-bit pixel-art stage
        val stageColors = when {
            buddySuit.isSymbiote -> listOf(Color(0xFF0A0A0F), Color(0xFF20202D), Color(0xFF09090D))
            buddySuit.isCosmic -> listOf(Color(0xFF100C28), Color(0xFF281D56), Color(0xFF0C091F))
            buddySuit.hasHoodedCloak -> listOf(Color(0xFF0D2016), Color(0xFF1C3F2B), Color(0xFF0A1710))
            buddySuit.hasLightning -> listOf(Color(0xFF10192B), Color(0xFF23385A), Color(0xFF0D1422))
            buddySuit.hasSkullEmblem -> listOf(Color(0xFF111216), Color(0xFF252830), Color(0xFF0D0E12))
            buddySuit.isEmperor -> listOf(Color(0xFF241016), Color(0xFF421C26), Color(0xFF180A0F))
            buddySuit.hasCape -> listOf(Color(0xFF1D0C12), Color(0xFF381620), Color(0xFF13080C))
            buddySuit.hasHeavyVents -> listOf(Color(0xFF21160F), Color(0xFF3D2818), Color(0xFF160E0A))
            else -> listOf(Color(0xFF2C3B47), Color(0xFF4F6676), Color(0xFF27343F))
        }
        val badgeColor = when {
            buddySuit.isSymbiote || buddySuit.hasSkullEmblem -> Color.White
            buddySuit.isCosmic -> Color(buddySuit.trimHi)
            buddySuit.isEmperor -> Color(buddySuit.primaryHi)
            else -> Color(buddySuit.coreGlow)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(264.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(colors = stageColors))
                .border(
                    width = 1.dp,
                    color = if (buddySuit.isSymbiote || buddySuit.isCosmic || buddySuit.isEmperor) {
                        badgeColor.copy(alpha = 0.42f)
                    } else {
                        hudColors.hairlineBorder
                    },
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    BuddyOverlayView(
                        context = ctx,
                        buddyStyle = buddyStyle,
                        buddySuit = buddySuit,
                        showCloseChip = false,
                        interactive = true,
                        onTapBuddy = { /* Wave boost handled inside view */ }
                    )
                },
                update = { view ->
                    view.buddyStyle = buddyStyle
                    view.buddySuit = buddySuit
                    view.invalidate()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(254.dp)
                    .testTag("buddy_live_preview")
            )

            // Active suit badge overlay inside preview stage
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(VoidBlack.copy(alpha = 0.74f))
                    .border(
                        1.dp,
                        badgeColor.copy(alpha = 0.65f),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = buddySuit.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "SUIT MENU / ARMORY (${BuddySuit.entries.size} SUITS)",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        SuitMenuGrid(
            selectedSuit = buddySuit,
            onSuitSelected = onSuitChange
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "CHARACTER MODE",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuddyStyle.entries.forEach { style ->
                val selected = style == buddyStyle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) hudColors.primary.copy(alpha = 0.2f)
                            else VoidBlack.copy(alpha = 0.45f)
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) hudColors.primary else hudColors.hairlineBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onStyleChange(style) }
                        .padding(horizontal = 6.dp, vertical = 12.dp)
                        .testTag("buddy_style_${style.name.lowercase()}")
                ) {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) hudColors.primaryGlow else TextPrimary,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = style.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "FLOATING SIZE",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuddySize.entries.forEach { size ->
                val selected = size == buddySize
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) hudColors.primary.copy(alpha = 0.2f)
                            else VoidBlack.copy(alpha = 0.45f)
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) hudColors.primary else hudColors.hairlineBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSizeChange(size) }
                        .padding(vertical = 14.dp)
                        .testTag("buddy_size_${size.name.lowercase()}")
                ) {
                    Text(
                        text = size.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) hudColors.primaryGlow else TextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                if (isOverlayRunning) {
                    BuddyOverlayService.stop(context)
                } else if (!Settings.canDrawOverlays(context)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    runCatching { context.startActivity(intent) }.onFailure {
                        Toast.makeText(
                            context,
                            "Enable 'Display over other apps' for Jarvis AI in Android Settings.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    Toast.makeText(
                        context,
                        "Allow 'Display over other apps', then return and tap Show Over All Apps.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    onBeforeStartOverlay()
                    BuddyOverlayService.startOrUpdate(
                        context = context,
                        style = buddyStyle,
                        suit = buddySuit,
                        size = buddySize,
                        accentColor = accentArgb,
                        personaName = personaName
                    )
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isOverlayRunning) SignalEmerald.copy(alpha = 0.18f) else hudColors.primary,
                contentColor = if (isOverlayRunning) SignalEmerald else VoidBlack
            ),
            border = if (isOverlayRunning) BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.7f)) else null,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("toggle_screen_buddy_button")
        ) {
            Icon(
                imageVector = if (isOverlayRunning) Icons.Filled.VisibilityOff else Icons.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    isOverlayRunning -> "HIDE BUDDY"
                    hasOverlayPermission -> "SHOW OVER ALL APPS"
                    else -> "ALLOW & SHOW OVER ALL APPS"
                },
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                context.startActivity(
                    LockscreenBuddyActivity.createIntent(
                        context = context,
                        style = buddyStyle,
                        suit = buddySuit,
                        accentColor = accentArgb,
                        personaName = personaName
                    )
                )
            },
            border = BorderStroke(1.dp, hudColors.primary.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("preview_lockscreen_buddy_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = hudColors.primaryGlow,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "PREVIEW LOCKSCREEN BUDDY",
                style = MaterialTheme.typography.labelLarge,
                color = hudColors.primaryGlow
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Android blocks passive overlays over the secure lockscreen, so use the Lockscreen View notification action there.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}

@Composable
fun SuitMenuGrid(
    selectedSuit: BuddySuit,
    onSuitSelected: (BuddySuit) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BuddySuit.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { suit ->
                    val selected = suit == selectedSuit
                    val accent = when {
                        suit.isSymbiote || suit.hasSkullEmblem -> Color.White
                        suit.isCosmic -> Color(suit.trimHi)
                        suit.isEmperor -> Color(suit.primaryHi)
                        else -> Color(suit.coreGlow)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    selected && (suit.isSymbiote || suit.hasSkullEmblem) -> Color(0xFF1A1A24)
                                    selected && suit.isCosmic -> Color(0xFF1D163C)
                                    selected && suit.hasHoodedCloak -> Color(0xFF112C1D)
                                    selected && suit.isEmperor -> Color(0xFF31141E)
                                    selected -> Color(suit.primaryDark).copy(alpha = 0.58f)
                                    else -> VoidBlack.copy(alpha = 0.55f)
                                }
                            )
                            .border(
                                width = if (selected) 1.8.dp else 1.dp,
                                color = if (selected) accent else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSuitSelected(suit) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("suit_option_${suit.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 50.dp, height = 66.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        suit.isSymbiote || suit.hasSkullEmblem -> Color(0xFF0A0A10)
                                        suit.isCosmic -> Color(0xFF120E2C)
                                        suit.hasHoodedCloak -> Color(0xFF0E2217)
                                        suit.hasLightning -> Color(0xFF122038)
                                        suit.isEmperor -> Color(0xFF221016)
                                        suit.hasHeavyVents -> Color(0xFF20150E)
                                        else -> Color(0xFF334452)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    BuddyOverlayView(
                                        context = ctx,
                                        buddyStyle = BuddyStyle.EXO_MECH,
                                        buddySuit = suit,
                                        showCloseChip = false,
                                        showShadow = false,
                                        animate = false,
                                        interactive = false
                                    )
                                },
                                update = { view ->
                                    view.buddySuit = suit
                                    view.invalidate()
                                },
                                modifier = Modifier.size(width = 48.dp, height = 64.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = suit.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) accent else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected suit",
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = suit.tagline,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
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
