package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class JarvisHudColors(
    val theme: HudTheme,
    val primary: Color,
    val primaryGlow: Color,
    val primaryDim: Color,
    val secondary: Color,
    val glassSurface: Color,
    val hairlineBorder: Color,
    val online: Color,
    val alert: Color,
    val danger: Color
)

val LocalHudColors = staticCompositionLocalOf {
    JarvisHudColors(
        theme = HudTheme.CYAN,
        primary = HudTheme.CYAN.primary,
        primaryGlow = HudTheme.CYAN.primaryGlow,
        primaryDim = HudTheme.CYAN.primaryDim,
        secondary = HudTheme.CYAN.secondary,
        glassSurface = HudGlass,
        hairlineBorder = HudBorder,
        online = SignalEmerald,
        alert = SignalAmber,
        danger = SignalCrimson
    )
}

private val JarvisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    hudTheme: HudTheme = HudTheme.CYAN,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = hudTheme.primary,
        onPrimary = VoidBlack,
        primaryContainer = hudTheme.container,
        onPrimaryContainer = hudTheme.primaryGlow,
        secondary = hudTheme.secondary,
        onSecondary = VoidBlack,
        secondaryContainer = Color(0xFF2B2212),
        onSecondaryContainer = SignalAmber,
        tertiary = SignalEmerald,
        onTertiary = VoidBlack,
        background = VoidBlack,
        onBackground = TextPrimary,
        surface = DeepSlate,
        onSurface = TextPrimary,
        surfaceVariant = HudSurface,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = VoidBlack,
        surfaceContainerLow = DeepSlate,
        surfaceContainer = HudSurface,
        surfaceContainerHigh = HudSurfaceHigh,
        surfaceContainerHighest = Color(0xFF172F4A),
        outline = HudBorder,
        outlineVariant = Color(0xFF132C40),
        error = SignalCrimson,
        onError = VoidBlack
    )

    val hudColors = JarvisHudColors(
        theme = hudTheme,
        primary = hudTheme.primary,
        primaryGlow = hudTheme.primaryGlow,
        primaryDim = hudTheme.primaryDim,
        secondary = hudTheme.secondary,
        glassSurface = HudGlass,
        hairlineBorder = hudTheme.primary.copy(alpha = 0.28f),
        online = SignalEmerald,
        alert = SignalAmber,
        danger = SignalCrimson
    )

    CompositionLocalProvider(LocalHudColors provides hudColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JarvisTypography,
            shapes = JarvisShapes,
            content = content
        )
    }
}
