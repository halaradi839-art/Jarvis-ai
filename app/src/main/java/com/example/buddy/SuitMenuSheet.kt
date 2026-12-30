package com.example.buddy

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserSettings
import com.example.ui.theme.LocalHudColors
import com.example.ui.theme.VoidBlack

/**
 * Dedicated full-screen Suit Menu / Armory overlay launched in 1 tap from the Core header.
 */
@Composable
fun SuitMenuScreen(
    settings: UserSettings,
    onStyleChange: (BuddyStyle) -> Unit,
    onSuitChange: (BuddySuit) -> Unit,
    onSizeChange: (BuddySize) -> Unit,
    onRequestNotifications: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val hudColors = LocalHudColors.current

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("suit_menu_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = hudColors.primaryGlow
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "SUIT MENU // ARMORY",
                    style = MaterialTheme.typography.titleLarge,
                    color = hudColors.primaryGlow
                )
            }

            BuddySettingsCard(
                buddyStyle = settings.buddyStyle,
                buddySuit = settings.buddySuit,
                buddySize = settings.buddySize,
                personaName = settings.aiPersona.displayName,
                onStyleChange = onStyleChange,
                onSuitChange = onSuitChange,
                onSizeChange = onSizeChange,
                onBeforeStartOverlay = onRequestNotifications
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
