package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalHudColors
import com.example.ui.theme.TextPrimary

@Composable
fun HudGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    showCornerBrackets: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val hudColors = LocalHudColors.current
    val resolvedBorder = borderColor ?: hudColors.hairlineBorder
    val resolvedBg = backgroundColor ?: hudColors.glassSurface

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = resolvedBg,
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Box(
            modifier = if (showCornerBrackets) {
                Modifier.drawBehind {
                    val len = 14.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val c = hudColors.primary.copy(alpha = 0.72f)
                    // Top-left
                    drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke)
                    drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke)
                    // Top-right
                    drawLine(c, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke)
                    drawLine(c, Offset(size.width, 0f), Offset(size.width, len), stroke)
                    // Bottom-left
                    drawLine(c, Offset(0f, size.height), Offset(len, size.height), stroke)
                    drawLine(c, Offset(0f, size.height), Offset(0f, size.height - len), stroke)
                    // Bottom-right
                    drawLine(
                        c,
                        Offset(size.width, size.height),
                        Offset(size.width - len, size.height),
                        stroke
                    )
                    drawLine(
                        c,
                        Offset(size.width, size.height),
                        Offset(size.width, size.height - len),
                        stroke
                    )
                }
            } else Modifier
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun HudStatusPill(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    dotSize: Dp = 8.dp
) {
    val animatedDot by animateColorAsState(
        targetValue = dotColor,
        animationSpec = tween(250),
        label = "statusDotColor"
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = animatedDot.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, animatedDot.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(animatedDot)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
