package com.example.buddy

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.MainActivity
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-body pixel-art companion activity displayed cleanly over the Android lockscreen.
 * Includes a live horizontal Suit Menu strip featuring Crimson Gold, King in Black, and more.
 */
class LockscreenBuddyActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val initialStyle = BuddyStyle.fromName(intent?.getStringExtra(EXTRA_STYLE))
        val initialSuit = BuddySuit.fromName(intent?.getStringExtra(EXTRA_SUIT))
        val accentColor = intent?.getIntExtra(EXTRA_ACCENT_COLOR, AndroidColor.rgb(0, 229, 255))
            ?: AndroidColor.rgb(0, 229, 255)
        val personaName = intent?.getStringExtra(EXTRA_PERSONA_NAME)?.takeIf { it.isNotBlank() }
            ?: "J.A.R.V.I.S."

        setContent {
            LockscreenBuddyContent(
                initialStyle = initialStyle,
                initialSuit = initialSuit,
                accentColor = accentColor,
                personaName = personaName,
                onOpenJarvis = {
                    val openIntent = Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    startActivity(openIntent)
                    finish()
                },
                onClose = { finish() }
            )
        }
    }

    companion object {
        const val EXTRA_STYLE = "extra_lockscreen_buddy_style"
        const val EXTRA_SUIT = "extra_lockscreen_buddy_suit"
        const val EXTRA_ACCENT_COLOR = "extra_lockscreen_buddy_accent"
        const val EXTRA_PERSONA_NAME = "extra_lockscreen_buddy_persona"

        fun createIntent(
            context: Context,
            style: BuddyStyle,
            suit: BuddySuit,
            accentColor: Int,
            personaName: String
        ): Intent = Intent(context, LockscreenBuddyActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_STYLE, style.name)
            putExtra(EXTRA_SUIT, suit.name)
            putExtra(EXTRA_ACCENT_COLOR, accentColor)
            putExtra(EXTRA_PERSONA_NAME, personaName)
        }
    }
}

@Composable
private fun LockscreenBuddyContent(
    initialStyle: BuddyStyle,
    initialSuit: BuddySuit,
    accentColor: Int,
    personaName: String,
    onOpenJarvis: () -> Unit,
    onClose: () -> Unit
) {
    var activeStyle by remember { mutableStateOf(initialStyle) }
    var activeSuit by remember { mutableStateOf(initialSuit) }
    var clockText by remember { mutableStateOf(formatTimeNow()) }
    var dateText by remember { mutableStateOf(formatDateNow()) }
    val composeAccent = remember(activeSuit, accentColor) {
        when {
            activeSuit.isSymbiote || activeSuit.hasSkullEmblem -> Color.White
            activeSuit.isCosmic -> Color(activeSuit.trimHi)
            activeSuit.isEmperor -> Color(activeSuit.primaryHi)
            else -> Color(activeSuit.coreGlow)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatTimeNow()
            dateText = formatDateNow()
            delay(15_000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = when {
                        activeSuit.isSymbiote || activeSuit.hasSkullEmblem -> listOf(Color(0xFF050508), Color(0xFF14141D), Color(0xFF06060A))
                        activeSuit.isCosmic -> listOf(Color(0xFF0A071E), Color(0xFF1E1546), Color(0xFF09061A))
                        activeSuit.hasHoodedCloak -> listOf(Color(0xFF06130C), Color(0xFF143020), Color(0xFF050E09))
                        activeSuit.hasLightning -> listOf(Color(0xFF08111F), Color(0xFF162C4E), Color(0xFF060D18))
                        activeSuit.isEmperor || activeSuit.hasCape -> listOf(Color(0xFF14070B), Color(0xFF33141E), Color(0xFF100609))
                        else -> listOf(VoidBlack, DeepSlate, VoidBlack)
                    }
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = clockText,
                fontSize = 54.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                letterSpacing = 2.sp
            )
            Text(
                text = dateText.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelLarge,
                color = composeAccent.copy(alpha = 0.85f),
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$personaName • ${activeSuit.displayName.uppercase(Locale.getDefault())}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            // Full-body crisp pixel-art interactive buddy
            AndroidView(
                factory = { ctx ->
                    BuddyOverlayView(
                        context = ctx,
                        buddyStyle = activeStyle,
                        buddySuit = activeSuit,
                        showCloseChip = false,
                        interactive = true,
                        onTapBuddy = { /* Wave triggered in view */ }
                    )
                },
                update = { view ->
                    view.buddyStyle = activeStyle
                    view.buddySuit = activeSuit
                    view.invalidate()
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .testTag("lockscreen_buddy_canvas")
            )

            // Horizontal Suit Menu strip right on lockscreen
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 10.dp)
            ) {
                BuddySuit.entries.forEach { suit ->
                    val selected = suit == activeSuit
                    val borderTint = if (suit.isSymbiote) Color.White else Color(suit.coreGlow)
                    Surface(
                        color = if (selected) borderTint.copy(alpha = 0.18f) else DeepSlate.copy(alpha = 0.72f),
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) borderTint else Color.White.copy(alpha = 0.16f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { activeSuit = suit }
                            .testTag("lockscreen_suit_${suit.name.lowercase()}")
                    ) {
                        Text(
                            text = suit.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) borderTint else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            // Style pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                BuddyStyle.entries.forEach { style ->
                    val selected = style == activeStyle
                    Surface(
                        color = if (selected) composeAccent.copy(alpha = 0.2f) else DeepSlate.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) composeAccent else Color.White.copy(alpha = 0.15f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeStyle = style }
                            .testTag("lockscreen_style_${style.name.lowercase()}")
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) composeAccent else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            // Action row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onOpenJarvis,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = composeAccent,
                        contentColor = VoidBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("lockscreen_open_jarvis")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Talk to Jarvis",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                OutlinedButton(
                    onClick = onClose,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("lockscreen_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close lockscreen buddy",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun formatTimeNow(): String =
    SimpleDateFormat("h:mm", Locale.getDefault()).format(Date())

private fun formatDateNow(): String =
    SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
