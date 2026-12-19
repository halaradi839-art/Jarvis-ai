package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.LocalHudColors
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class JarvisVisualState {
    STANDBY,
    LISTENING,
    THINKING,
    SPEAKING,
    RINGING,
    IN_CALL,
    ERROR
}

@Composable
fun HolographicCore(
    state: JarvisVisualState,
    audioLevel: Float,
    spectrum: List<Float>,
    contentDesc: String,
    modifier: Modifier = Modifier
) {
    val hudColors = LocalHudColors.current
    var elapsed by remember { mutableFloatStateOf(0f) }
    var smoothedLevel by remember { mutableFloatStateOf(0f) }
    var currentSpectrum by remember { mutableStateOf(spectrum) }

    LaunchedEffect(spectrum) {
        currentSpectrum = spectrum
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                val speed = when (state) {
                    JarvisVisualState.STANDBY -> 1.0f
                    JarvisVisualState.LISTENING -> 1.65f
                    JarvisVisualState.THINKING -> 2.75f
                    JarvisVisualState.SPEAKING -> 1.9f
                    JarvisVisualState.RINGING -> 2.3f
                    JarvisVisualState.IN_CALL -> 1.75f
                    JarvisVisualState.ERROR -> 0.8f
                }
                elapsed += dt * speed
                val target = audioLevel.coerceIn(0f, 1f)
                val lerpRate = if (target > smoothedLevel) 0.28f else 0.12f
                smoothedLevel += (target - smoothedLevel) * lerpRate
            }
        }
    }

    val coreColor = when (state) {
        JarvisVisualState.STANDBY -> hudColors.primary
        JarvisVisualState.LISTENING -> hudColors.primaryGlow
        JarvisVisualState.THINKING -> SignalAmber
        JarvisVisualState.SPEAKING -> hudColors.primary
        JarvisVisualState.RINGING -> SignalAmber
        JarvisVisualState.IN_CALL -> SignalEmerald
        JarvisVisualState.ERROR -> SignalCrimson
    }
    val secondaryColor = when (state) {
        JarvisVisualState.RINGING -> SignalEmerald
        JarvisVisualState.IN_CALL -> hudColors.primary
        JarvisVisualState.THINKING -> hudColors.primary
        else -> hudColors.secondary
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = contentDesc }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = min(size.width, size.height) * 0.44f
        val breathe = 0.5f + 0.5f * sin(elapsed * 1.4f)
        val energy = when (state) {
            JarvisVisualState.SPEAKING, JarvisVisualState.LISTENING, JarvisVisualState.IN_CALL ->
                (0.18f + smoothedLevel * 0.82f)
            JarvisVisualState.THINKING -> 0.45f + 0.25f * sin(elapsed * 2.2f)
            JarvisVisualState.RINGING -> 0.5f + 0.5f * sin(elapsed * 3.0f)
            JarvisVisualState.ERROR -> 0.3f + 0.25f * sin(elapsed * 2.8f)
            JarvisVisualState.STANDBY -> 0.12f + 0.08f * breathe
        }.coerceIn(0.05f, 1f)

        // 1. Deep plasma aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    coreColor.copy(alpha = 0.26f + 0.16f * energy),
                    coreColor.copy(alpha = 0.09f + 0.06f * energy),
                    Color.Transparent
                ),
                center = center,
                radius = radius * (1.28f + 0.12f * energy)
            ),
            radius = radius * (1.28f + 0.12f * energy),
            center = center
        )

        // 2. Expanding sonar shockwave pulses for ringing / listening / speaking
        if (state == JarvisVisualState.RINGING ||
            state == JarvisVisualState.LISTENING ||
            state == JarvisVisualState.SPEAKING
        ) {
            val waves = if (state == JarvisVisualState.RINGING) 3 else 2
            repeat(waves) { i ->
                val p = ((elapsed * 0.42f + i.toFloat() / waves) % 1f)
                val waveRadius = radius * (0.58f + p * 0.62f)
                val alpha = (1f - p) * (if (state == JarvisVisualState.RINGING) 0.55f else 0.28f * energy + 0.1f)
                drawCircle(
                    color = coreColor.copy(alpha = alpha.coerceIn(0f, 1f)),
                    radius = waveRadius,
                    center = center,
                    style = Stroke(width = 1.6f + (1f - p) * 2.4f)
                )
            }
        }

        // 3. Outer azimuth degree reticle ring
        drawReticleRing(
            center = center,
            outerRadius = radius * 1.02f,
            rotationDeg = elapsed * 6f,
            color = coreColor.copy(alpha = 0.42f),
            accentColor = secondaryColor.copy(alpha = 0.7f)
        )

        // 4. Outer segmented arc-reactor ring (clockwise)
        rotate(degrees = elapsed * 18f, pivot = center) {
            val arcRadius = radius * 0.89f
            val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val segments = listOf(0f to 58f, 84f to 42f, 150f to 70f, 244f to 46f, 312f to 28f)
            segments.forEachIndexed { idx, (start, sweep) ->
                val strokeW = if (idx % 2 == 0) 4.2f else 2.2f
                drawArc(
                    color = if (idx == 0) secondaryColor.copy(alpha = 0.82f)
                    else coreColor.copy(alpha = 0.68f),
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        // 5. Radial 64-bar holographic audio spectrum ring
        drawRadialSpectrum(
            center = center,
            baseRadius = radius * 0.74f,
            maxBarLength = radius * (0.14f + 0.14f * energy),
            spectrum = currentSpectrum,
            elapsed = elapsed,
            energy = energy,
            primaryColor = coreColor,
            secondaryColor = secondaryColor
        )

        // 6. Counter-rotating inner precision segmented ring
        rotate(degrees = -elapsed * 28f, pivot = center) {
            val innerR = radius * 0.64f
            val topLeft = Offset(center.x - innerR, center.y - innerR)
            val innerSize = Size(innerR * 2f, innerR * 2f)
            for (i in 0 until 6) {
                drawArc(
                    color = coreColor.copy(alpha = if (i % 2 == 0) 0.78f else 0.34f),
                    startAngle = i * 60f + 8f,
                    sweepAngle = 40f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = innerSize,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
            }
        }

        // 7. 3D Gyroscope tilted orbital ellipses
        for (i in 0 until 2) {
            val tiltDeg = if (i == 0) elapsed * 34f + 22f else -elapsed * 27f - 48f
            val ellipseW = radius * (0.98f + 0.08f * energy)
            val ellipseH = radius * (0.34f + 0.12f * sin(elapsed + i))
            rotate(degrees = tiltDeg, pivot = center) {
                drawOval(
                    color = (if (i == 0) coreColor else secondaryColor).copy(alpha = 0.24f + 0.15f * energy),
                    topLeft = Offset(center.x - ellipseW / 2f, center.y - ellipseH / 2f),
                    size = Size(ellipseW, ellipseH),
                    style = Stroke(width = 1.6f)
                )
                // Traveling orbital node bead
                val angle = elapsed * (if (i == 0) 2.2f else -1.8f) + i * 2.1f
                val nodeX = center.x + (ellipseW / 2f) * cos(angle)
                val nodeY = center.y + (ellipseH / 2f) * sin(angle)
                drawCircle(
                    color = if (i == 0) coreColor else secondaryColor,
                    radius = 4.2f + 2f * energy,
                    center = Offset(nodeX, nodeY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = 1.8f,
                    center = Offset(nodeX, nodeY)
                )
            }
        }

        // 8. Central energy iris & plasma diamond core
        val irisRadius = radius * (0.36f + 0.08f * energy + 0.02f * breathe)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    coreColor.copy(alpha = 0.85f),
                    coreColor.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = center,
                radius = irisRadius * 1.35f
            ),
            radius = irisRadius * 1.35f,
            center = center
        )

        // Inner crisp tech rings
        drawCircle(
            color = coreColor.copy(alpha = 0.85f),
            radius = irisRadius * 0.92f,
            center = center,
            style = Stroke(width = 2.4f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = irisRadius * 0.54f,
            center = center,
            style = Stroke(width = 1.4f)
        )

        // Rotating 4-point holographic star core
        rotate(degrees = elapsed * 20f, pivot = center) {
            val d = irisRadius * (0.44f + 0.10f * energy)
            val w = d * 0.28f
            val path = Path().apply {
                moveTo(center.x, center.y - d)
                quadraticTo(center.x + w * 0.5f, center.y - w * 0.5f, center.x + d, center.y)
                quadraticTo(center.x + w * 0.5f, center.y + w * 0.5f, center.x, center.y + d)
                quadraticTo(center.x - w * 0.5f, center.y + w * 0.5f, center.x - d, center.y)
                quadraticTo(center.x - w * 0.5f, center.y - w * 0.5f, center.x, center.y - d)
                close()
            }
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }
}

private fun DrawScope.drawReticleRing(
    center: Offset,
    outerRadius: Float,
    rotationDeg: Float,
    color: Color,
    accentColor: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val tickCount = 72
        for (i in 0 until tickCount) {
            val angleRad = (i * (360f / tickCount)) * (PI / 180.0)
            val isMajor = i % 9 == 0
            val isMedium = i % 3 == 0
            val len = when {
                isMajor -> 14f
                isMedium -> 8f
                else -> 4f
            }
            val startR = outerRadius - len
            val sx = center.x + startR * cos(angleRad).toFloat()
            val sy = center.y + startR * sin(angleRad).toFloat()
            val ex = center.x + outerRadius * cos(angleRad).toFloat()
            val ey = center.y + outerRadius * sin(angleRad).toFloat()
            drawLine(
                color = if (isMajor) accentColor else color,
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = if (isMajor) 2.6f else 1.2f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawRadialSpectrum(
    center: Offset,
    baseRadius: Float,
    maxBarLength: Float,
    spectrum: List<Float>,
    elapsed: Float,
    energy: Float,
    primaryColor: Color,
    secondaryColor: Color
) {
    val barCount = 64
    val sourceSize = spectrum.size.coerceAtLeast(1)
    for (i in 0 until barCount) {
        val angleRad = (i * (360f / barCount) - 90f) * (PI / 180.0)
        // Mirror around vertical axis for organic balanced symmetry
        val mirroredIdx = if (i < barCount / 2) i else (barCount - 1 - i)
        val specVal = if (spectrum.isNotEmpty()) {
            spectrum[(mirroredIdx * sourceSize / (barCount / 2)).coerceIn(0, sourceSize - 1)]
        } else {
            0.08f
        }
        val idleWave = 0.08f + 0.06f * sin(elapsed * 2.1f + i * 0.35f)
        val magnitude = ((specVal * 0.78f + idleWave * 0.22f) * (0.45f + 0.75f * energy))
            .coerceIn(0.05f, 1f)
        val barLen = maxBarLength * magnitude
        val startX = center.x + baseRadius * cos(angleRad).toFloat()
        val startY = center.y + baseRadius * sin(angleRad).toFloat()
        val endX = center.x + (baseRadius + barLen) * cos(angleRad).toFloat()
        val endY = center.y + (baseRadius + barLen) * sin(angleRad).toFloat()
        val barColor = if (magnitude > 0.74f) secondaryColor else primaryColor.copy(
            alpha = (0.38f + 0.58f * magnitude).coerceIn(0f, 1f)
        )
        drawLine(
            color = barColor,
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun HoloWaveformBar(
    spectrum: List<Float>,
    activeColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isActive) {
        var last = 0L
        while (isActive) {
            withFrameNanos { nanos ->
                if (last == 0L) last = nanos
                val dt = ((nanos - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = nanos
                phase += dt * 5f
            }
        }
    }

    Canvas(modifier = modifier) {
        val count = 28
        val spacing = size.width / count
        val barWidth = (spacing * 0.52f).coerceAtLeast(3f)
        val midY = size.height / 2f
        val maxH = size.height * 0.88f

        for (i in 0 until count) {
            val idx = if (spectrum.isNotEmpty()) {
                (i * spectrum.size / count).coerceIn(0, spectrum.lastIndex)
            } else 0
            val raw = spectrum.getOrElse(idx) { 0.08f }
            val envelope = 1f - kotlin.math.abs((i - count / 2f) / (count / 2f)) * 0.55f
            val h = if (isActive) {
                val wave = 0.2f + 0.8f * kotlin.math.abs(sin(phase + i * 0.48f))
                (maxH * (0.14f + (raw * 0.65f + wave * 0.25f) * envelope)).coerceIn(4f, maxH)
            } else {
                (maxH * 0.12f * envelope).coerceAtLeast(4f)
            }
            val x = i * spacing + spacing / 2f
            drawLine(
                color = activeColor.copy(alpha = if (isActive) (0.45f + 0.55f * envelope) else 0.28f),
                start = Offset(x, midY - h / 2f),
                end = Offset(x, midY + h / 2f),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}
