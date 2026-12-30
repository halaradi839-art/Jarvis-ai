package com.example.buddy

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.sin

/**
 * Pure Android Canvas renderer for two original full-body holographic buddies:
 * - Exo-Mech: sleek crimson-and-gold armored robotic companion with glowing cyan chest core.
 * - Inventor: smart-glasses futuristic engineer companion in a dark holographic tech jacket.
 * Shared across the system-wide floating overlay, lockscreen activity, and Settings preview.
 */
class BuddyRenderer {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val tempRect = RectF()
    private val tempPath = Path()

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: BuddyStyle,
        timeSec: Float,
        accentColor: Int,
        waveBoost: Float = 0f,
        showCloseChip: Boolean = false
    ) {
        if (width <= 0f || height <= 0f) return

        // Subtle holographic pedestal ring at feet
        val footY = height * 0.90f
        drawPedestal(canvas, width * 0.5f, footY, width * (if (style == BuddyStyle.DUO) 0.44f else 0.34f), accentColor, timeSec)

        when (style) {
            BuddyStyle.EXO_MECH -> {
                val charW = width * 0.86f
                val charH = height * 0.88f
                drawExoMech(
                    canvas = canvas,
                    cx = width * 0.5f,
                    bottomY = footY,
                    boxW = charW,
                    boxH = charH,
                    timeSec = timeSec,
                    accentColor = accentColor,
                    waveBoost = waveBoost
                )
            }
            BuddyStyle.INVENTOR -> {
                val charW = width * 0.84f
                val charH = height * 0.88f
                drawInventor(
                    canvas = canvas,
                    cx = width * 0.5f,
                    bottomY = footY,
                    boxW = charW,
                    boxH = charH,
                    timeSec = timeSec,
                    accentColor = accentColor,
                    waveBoost = waveBoost
                )
            }
            BuddyStyle.DUO -> {
                val eachW = width * 0.50f
                val eachH = height * 0.84f
                drawExoMech(
                    canvas = canvas,
                    cx = width * 0.28f,
                    bottomY = footY,
                    boxW = eachW,
                    boxH = eachH,
                    timeSec = timeSec,
                    accentColor = accentColor,
                    waveBoost = waveBoost
                )
                drawInventor(
                    canvas = canvas,
                    cx = width * 0.72f,
                    bottomY = footY,
                    boxW = eachW,
                    boxH = eachH,
                    timeSec = timeSec + 1.1f,
                    accentColor = accentColor,
                    waveBoost = waveBoost
                )
            }
        }

        if (showCloseChip) {
            val r = (width.coerceAtMost(height) * 0.085f).coerceIn(11f, 20f)
            val cx = width - r - 6f
            val cy = r + 6f
            fillPaint.shader = null
            fillPaint.color = Color.argb(210, 12, 20, 32)
            canvas.drawCircle(cx, cy, r, fillPaint)
            strokePaint.color = Color.argb(220, 255, 92, 114)
            strokePaint.strokeWidth = 2.5f
            canvas.drawCircle(cx, cy, r, strokePaint)
            val d = r * 0.42f
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 2.5f
            canvas.drawLine(cx - d, cy - d, cx + d, cy + d, strokePaint)
            canvas.drawLine(cx + d, cy - d, cx - d, cy + d, strokePaint)
        }
    }

    private fun drawPedestal(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        accentColor: Int,
        timeSec: Float
    ) {
        val pulse = 0.88f + 0.12f * sin(timeSec * 3.1f)
        val ry = rx * 0.22f
        glowPaint.shader = RadialGradient(
            cx, cy, rx * 1.1f,
            intArrayOf(
                Color.argb((110 * pulse).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        tempRect.set(cx - rx * 1.08f, cy - ry * 1.4f, cx + rx * 1.08f, cy + ry * 1.4f)
        canvas.drawOval(tempRect, glowPaint)
        glowPaint.shader = null

        strokePaint.color = Color.argb(190, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        strokePaint.strokeWidth = (rx * 0.045f).coerceAtLeast(1.8f)
        tempRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        canvas.drawOval(tempRect, strokePaint)
        strokePaint.color = Color.argb(100, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        tempRect.set(cx - rx * 0.72f, cy - ry * 0.65f, cx + rx * 0.72f, cy + ry * 0.65f)
        canvas.drawOval(tempRect, strokePaint)
    }

    private fun drawExoMech(
        canvas: Canvas,
        cx: Float,
        bottomY: Float,
        boxW: Float,
        boxH: Float,
        timeSec: Float,
        accentColor: Int,
        waveBoost: Float
    ) {
        val unit = boxH / 100f
        val bob = sin(timeSec * 2.6f) * unit * 2.2f
        val breathe = sin(timeSec * 2.1f) * unit * 0.6f
        val waveAngle = (-18f + sin(timeSec * 3.8f) * (10f + 22f * waveBoost) - 36f * waveBoost)
        val topY = bottomY - boxH * 0.94f + bob

        val crimson = Color.rgb(198, 30, 42)
        val crimsonDark = Color.rgb(122, 16, 26)
        val gold = Color.rgb(240, 192, 74)
        val goldDark = Color.rgb(176, 128, 34)
        val slate = Color.rgb(42, 48, 60)

        // Hover plasma jets under boots
        val jetPulse = 0.75f + 0.25f * sin(timeSec * 12f)
        for (side in listOf(-1f, 1f)) {
            val bootX = cx + side * unit * 7.8f
            val jetTop = bottomY - unit * 4.5f + bob * 0.4f
            glowPaint.shader = RadialGradient(
                bootX, jetTop + unit * 3.5f, unit * 5.8f * jetPulse,
                intArrayOf(Color.argb(200, 170, 245, 255), Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)), Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bootX, jetTop + unit * 3.2f, unit * 5.8f * jetPulse, glowPaint)
            glowPaint.shader = null
        }

        // Legs (thighs, knee plates, shins, boots)
        for (side in listOf(-1f, 1f)) {
            val hipX = cx + side * unit * 6.4f
            val ankleX = cx + side * unit * 7.8f
            val hipY = topY + unit * 52f
            val kneeY = topY + unit * 70f
            val ankleY = topY + unit * 87f

            // Thigh armor
            fillPaint.shader = LinearGradient(
                hipX - unit * 4.8f, hipY, hipX + unit * 4.8f, kneeY,
                gold, crimsonDark, Shader.TileMode.CLAMP
            )
            tempRect.set(hipX - unit * 4.6f, hipY, hipX + unit * 4.6f, kneeY)
            canvas.drawRoundRect(tempRect, unit * 2.8f, unit * 2.8f, fillPaint)
            fillPaint.shader = null

            // Crimson front thigh strip
            fillPaint.color = crimson
            tempRect.set(hipX - unit * 3.0f, hipY + unit * 2f, hipX + unit * 3.0f, kneeY - unit * 1.5f)
            canvas.drawRoundRect(tempRect, unit * 1.8f, unit * 1.8f, fillPaint)

            // Knee plate
            fillPaint.color = slate
            canvas.drawCircle(hipX + side * unit * 0.4f, kneeY, unit * 3.4f, fillPaint)
            fillPaint.color = gold
            canvas.drawCircle(hipX + side * unit * 0.4f, kneeY, unit * 2.0f, fillPaint)

            // Shin greave
            fillPaint.shader = LinearGradient(
                ankleX - unit * 4.2f, kneeY, ankleX + unit * 4.2f, ankleY,
                crimson, crimsonDark, Shader.TileMode.CLAMP
            )
            tempRect.set(ankleX - unit * 4.0f, kneeY + unit * 1.5f, ankleX + unit * 4.0f, ankleY)
            canvas.drawRoundRect(tempRect, unit * 2.4f, unit * 2.4f, fillPaint)
            fillPaint.shader = null

            // Boot
            fillPaint.color = goldDark
            tempRect.set(ankleX - unit * 5.0f, ankleY - unit * 2f, ankleX + unit * 5.0f, ankleY + unit * 4.5f)
            canvas.drawRoundRect(tempRect, unit * 2.2f, unit * 2.2f, fillPaint)
            fillPaint.color = crimson
            tempRect.set(ankleX - unit * 4.2f, ankleY - unit * 1.2f, ankleX + unit * 4.2f, ankleY + unit * 2.4f)
            canvas.drawRoundRect(tempRect, unit * 1.6f, unit * 1.6f, fillPaint)
        }

        // Left arm (relaxed power stance)
        drawExoArm(
            canvas = canvas,
            shoulderX = cx - unit * 14.2f,
            shoulderY = topY + unit * 27.5f + breathe,
            angleDeg = 14f + sin(timeSec * 2.6f) * 3.5f,
            unit = unit,
            crimson = crimson,
            gold = gold,
            slate = slate,
            accentColor = accentColor,
            glowPalm = false
        )

        // Right arm (articulated wave + glowing palm repulsor!)
        drawExoArm(
            canvas = canvas,
            shoulderX = cx + unit * 14.2f,
            shoulderY = topY + unit * 27.5f + breathe,
            angleDeg = waveAngle,
            unit = unit,
            crimson = crimson,
            gold = gold,
            slate = slate,
            accentColor = accentColor,
            glowPalm = true
        )

        // Waist / segmented abdomen
        fillPaint.color = slate
        tempRect.set(cx - unit * 9.5f, topY + unit * 43f, cx + unit * 9.5f, topY + unit * 53.5f)
        canvas.drawRoundRect(tempRect, unit * 2.6f, unit * 2.6f, fillPaint)
        fillPaint.color = gold
        for (i in 0..2) {
            val sy = topY + unit * (44.5f + i * 2.8f)
            tempRect.set(cx - unit * 8.2f, sy, cx + unit * 8.2f, sy + unit * 1.7f)
            canvas.drawRoundRect(tempRect, unit * 0.9f, unit * 0.9f, fillPaint)
        }

        // Armored chest / torso
        tempPath.reset()
        tempPath.moveTo(cx - unit * 13.5f, topY + unit * 24f + breathe)
        tempPath.lineTo(cx + unit * 13.5f, topY + unit * 24f + breathe)
        tempPath.lineTo(cx + unit * 10.6f, topY + unit * 45f)
        tempPath.lineTo(cx - unit * 10.6f, topY + unit * 45f)
        tempPath.close()
        fillPaint.shader = LinearGradient(
            cx, topY + unit * 23f, cx, topY + unit * 46f,
            crimson, crimsonDark, Shader.TileMode.CLAMP
        )
        canvas.drawPath(tempPath, fillPaint)
        fillPaint.shader = null
        strokePaint.color = gold
        strokePaint.strokeWidth = unit * 1.1f
        canvas.drawPath(tempPath, strokePaint)

        // Shoulder pauldrons
        for (side in listOf(-1f, 1f)) {
            fillPaint.color = crimson
            tempRect.set(
                cx + side * unit * 13.8f - unit * 5.2f,
                topY + unit * 21.8f + breathe,
                cx + side * unit * 13.8f + unit * 5.2f,
                topY + unit * 30.8f + breathe
            )
            canvas.drawOval(tempRect, fillPaint)
            strokePaint.color = gold
            strokePaint.strokeWidth = unit * 1.0f
            canvas.drawOval(tempRect, strokePaint)
        }

        // Pulsing circular chest arc reactor core
        val coreY = topY + unit * 33.8f + breathe * 0.8f
        val corePulse = 0.85f + 0.15f * sin(timeSec * 4.5f)
        glowPaint.shader = RadialGradient(
            cx, coreY, unit * 8.2f * corePulse,
            intArrayOf(
                Color.WHITE,
                Color.argb(220, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, coreY, unit * 8.2f * corePulse, glowPaint)
        glowPaint.shader = null
        fillPaint.color = slate
        canvas.drawCircle(cx, coreY, unit * 4.4f, fillPaint)
        fillPaint.color = Color.argb(245, 225, 252, 255)
        canvas.drawCircle(cx, coreY, unit * 3.1f, fillPaint)
        strokePaint.color = accentColor
        strokePaint.strokeWidth = unit * 0.8f
        canvas.drawCircle(cx, coreY, unit * 3.8f, strokePaint)

        // Neck collar
        fillPaint.color = slate
        tempRect.set(cx - unit * 4.5f, topY + unit * 19.5f + breathe, cx + unit * 4.5f, topY + unit * 25f + breathe)
        canvas.drawRoundRect(tempRect, unit * 1.8f, unit * 1.8f, fillPaint)

        // Helmet head (original sleek angular sci-fi visor helmet)
        val headCy = topY + unit * 12.2f + breathe * 0.6f
        fillPaint.shader = LinearGradient(
            cx - unit * 8f, headCy - unit * 9f, cx + unit * 8f, headCy + unit * 9f,
            crimson, crimsonDark, Shader.TileMode.CLAMP
        )
        tempRect.set(cx - unit * 8.2f, headCy - unit * 9.8f, cx + unit * 8.2f, headCy + unit * 9.2f)
        canvas.drawRoundRect(tempRect, unit * 6.8f, unit * 7.2f, fillPaint)
        fillPaint.shader = null

        // Gold faceplate mask
        fillPaint.shader = LinearGradient(
            cx, headCy - unit * 7f, cx, headCy + unit * 8f,
            gold, goldDark, Shader.TileMode.CLAMP
        )
        tempRect.set(cx - unit * 6.2f, headCy - unit * 6.6f, cx + unit * 6.2f, headCy + unit * 7.6f)
        canvas.drawRoundRect(tempRect, unit * 4.5f, unit * 5.4f, fillPaint)
        fillPaint.shader = null

        // Sleek glowing visor slit eyes
        val eyeY = headCy - unit * 1.0f
        fillPaint.color = slate
        tempRect.set(cx - unit * 5.0f, eyeY - unit * 1.4f, cx + unit * 5.0f, eyeY + unit * 1.4f)
        canvas.drawRoundRect(tempRect, unit * 1.0f, unit * 1.0f, fillPaint)
        fillPaint.color = Color.argb(245, 220, 252, 255)
        tempRect.set(cx - unit * 4.2f, eyeY - unit * 0.7f, cx - unit * 1.0f, eyeY + unit * 0.7f)
        canvas.drawRoundRect(tempRect, unit * 0.6f, unit * 0.6f, fillPaint)
        tempRect.set(cx + unit * 1.0f, eyeY - unit * 0.7f, cx + unit * 4.2f, eyeY + unit * 0.7f)
        canvas.drawRoundRect(tempRect, unit * 0.6f, unit * 0.6f, fillPaint)

        // Subtle mouth vent line
        strokePaint.color = crimsonDark
        strokePaint.strokeWidth = unit * 0.8f
        canvas.drawLine(cx - unit * 2.8f, headCy + unit * 4.4f, cx + unit * 2.8f, headCy + unit * 4.4f, strokePaint)
    }

    private fun drawExoArm(
        canvas: Canvas,
        shoulderX: Float,
        shoulderY: Float,
        angleDeg: Float,
        unit: Float,
        crimson: Int,
        gold: Int,
        slate: Int,
        accentColor: Int,
        glowPalm: Boolean
    ) {
        canvas.save()
        canvas.rotate(angleDeg, shoulderX, shoulderY)

        // Upper arm
        fillPaint.color = gold
        tempRect.set(shoulderX - unit * 3.4f, shoulderY, shoulderX + unit * 3.4f, shoulderY + unit * 11.5f)
        canvas.drawRoundRect(tempRect, unit * 2.0f, unit * 2.0f, fillPaint)

        // Elbow joint
        fillPaint.color = slate
        canvas.drawCircle(shoulderX, shoulderY + unit * 12f, unit * 2.6f, fillPaint)

        // Forearm gauntlet
        fillPaint.color = crimson
        tempRect.set(shoulderX - unit * 3.3f, shoulderY + unit * 12f, shoulderX + unit * 3.3f, shoulderY + unit * 24f)
        canvas.drawRoundRect(tempRect, unit * 2.1f, unit * 2.1f, fillPaint)
        strokePaint.color = gold
        strokePaint.strokeWidth = unit * 0.8f
        canvas.drawRoundRect(tempRect, unit * 2.1f, unit * 2.1f, strokePaint)

        // Hand / palm repulsor glow
        val handY = shoulderY + unit * 26.2f
        if (glowPalm) {
            glowPaint.shader = RadialGradient(
                shoulderX, handY, unit * 6.5f,
                intArrayOf(
                    Color.WHITE,
                    Color.argb(190, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(shoulderX, handY, unit * 6.5f, glowPaint)
            glowPaint.shader = null
        }
        fillPaint.color = gold
        canvas.drawCircle(shoulderX, handY, unit * 2.8f, fillPaint)
        if (glowPalm) {
            fillPaint.color = Color.WHITE
            canvas.drawCircle(shoulderX, handY, unit * 1.4f, fillPaint)
        }
        canvas.restore()
    }

    private fun drawInventor(
        canvas: Canvas,
        cx: Float,
        bottomY: Float,
        boxW: Float,
        boxH: Float,
        timeSec: Float,
        accentColor: Int,
        waveBoost: Float
    ) {
        val unit = boxH / 100f
        val bob = sin(timeSec * 2.4f) * unit * 1.6f
        val breathe = sin(timeSec * 2.0f) * unit * 0.5f
        val waveAngle = (-22f + sin(timeSec * 4.2f) * (10f + 22f * waveBoost) - 34f * waveBoost)
        val topY = bottomY - boxH * 0.93f + bob

        val jacket = Color.rgb(34, 42, 58)
        val jacketDark = Color.rgb(20, 26, 38)
        val shirt = Color.rgb(18, 22, 30)
        val pants = Color.rgb(28, 34, 46)
        val skin = Color.rgb(226, 178, 146)
        val skinShade = Color.rgb(198, 148, 118)
        val hair = Color.rgb(38, 28, 24)
        val sneaker = Color.rgb(220, 226, 236)

        // Legs & sneakers
        for (side in listOf(-1f, 1f)) {
            val hipX = cx + side * unit * 5.8f
            val hipY = topY + unit * 53f
            val footY = topY + unit * 88f

            fillPaint.shader = LinearGradient(hipX, hipY, hipX, footY, pants, jacketDark, Shader.TileMode.CLAMP)
            tempRect.set(hipX - unit * 4.1f, hipY, hipX + unit * 4.1f, footY)
            canvas.drawRoundRect(tempRect, unit * 2.6f, unit * 2.6f, fillPaint)
            fillPaint.shader = null

            // Tech sneaker with glowing accent sole
            fillPaint.color = sneaker
            tempRect.set(hipX - unit * 4.6f, footY - unit * 1.8f, hipX + unit * 5.0f, footY + unit * 3.8f)
            canvas.drawRoundRect(tempRect, unit * 2.2f, unit * 2.2f, fillPaint)
            fillPaint.color = accentColor
            tempRect.set(hipX - unit * 4.5f, footY + unit * 2.2f, hipX + unit * 4.9f, footY + unit * 3.8f)
            canvas.drawRoundRect(tempRect, unit * 0.8f, unit * 0.8f, fillPaint)
        }

        // Left arm (relaxed pocket/hip stance)
        drawInventorArm(canvas, cx - unit * 12.6f, topY + unit * 28f + breathe, 10f, unit, jacket, skin, accentColor, false, timeSec)
        // Right arm (waving with floating mini holo-ring!)
        drawInventorArm(canvas, cx + unit * 12.6f, topY + unit * 28f + breathe, waveAngle, unit, jacket, skin, accentColor, true, timeSec)

        // Torso / Tailored futuristic tech jacket over dark shirt
        fillPaint.color = shirt
        tempRect.set(cx - unit * 10.6f, topY + unit * 24f + breathe, cx + unit * 10.6f, topY + unit * 54f)
        canvas.drawRoundRect(tempRect, unit * 4.2f, unit * 3.4f, fillPaint)

        // Glowing subtle shirt core badge
        val coreY = topY + unit * 34.5f + breathe
        glowPaint.shader = RadialGradient(
            cx, coreY, unit * 5.2f,
            intArrayOf(
                Color.argb(220, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                Color.TRANSPARENT
            ),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, coreY, unit * 5.2f, glowPaint)
        glowPaint.shader = null
        fillPaint.color = Color.WHITE
        canvas.drawCircle(cx, coreY, unit * 1.9f, fillPaint)

        // Left & right jacket panels
        for (side in listOf(-1f, 1f)) {
            fillPaint.shader = LinearGradient(cx, topY + unit * 24f, cx, topY + unit * 54f, jacket, jacketDark, Shader.TileMode.CLAMP)
            tempPath.reset()
            tempPath.moveTo(cx + side * unit * 2.8f, topY + unit * 24.5f + breathe)
            tempPath.lineTo(cx + side * unit * 13.0f, topY + unit * 25.0f + breathe)
            tempPath.lineTo(cx + side * unit * 11.4f, topY + unit * 54.5f)
            tempPath.lineTo(cx + side * unit * 3.2f, topY + unit * 54.5f)
            tempPath.close()
            canvas.drawPath(tempPath, fillPaint)
            fillPaint.shader = null

            // Glowing lapel seam
            strokePaint.color = Color.argb(170, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            strokePaint.strokeWidth = unit * 0.7f
            canvas.drawLine(
                cx + side * unit * 3.1f, topY + unit * 25f + breathe,
                cx + side * unit * 3.5f, topY + unit * 53f,
                strokePaint
            )
        }

        // Neck
        fillPaint.color = skinShade
        tempRect.set(cx - unit * 3.2f, topY + unit * 19.5f + breathe, cx + unit * 3.2f, topY + unit * 25.5f + breathe)
        canvas.drawRoundRect(tempRect, unit * 1.6f, unit * 1.6f, fillPaint)

        // Head
        val headCy = topY + unit * 12.6f + breathe * 0.6f
        fillPaint.color = skin
        tempRect.set(cx - unit * 7.6f, headCy - unit * 9.0f, cx + unit * 7.6f, headCy + unit * 8.6f)
        canvas.drawRoundRect(tempRect, unit * 6.8f, unit * 7.2f, fillPaint)

        // Stylish swept hair
        fillPaint.color = hair
        tempPath.reset()
        tempPath.moveTo(cx - unit * 7.8f, headCy - unit * 2.2f)
        tempPath.cubicTo(cx - unit * 8.8f, headCy - unit * 11.6f, cx + unit * 8.8f, headCy - unit * 12.0f, cx + unit * 7.8f, headCy - unit * 2.4f)
        tempPath.cubicTo(cx + unit * 5.0f, headCy - unit * 6.6f, cx - unit * 3.5f, headCy - unit * 5.2f, cx - unit * 7.8f, headCy - unit * 2.2f)
        tempPath.close()
        canvas.drawPath(tempPath, fillPaint)

        // Neat goatee/beard styling
        fillPaint.color = hair
        tempRect.set(cx - unit * 2.6f, headCy + unit * 5.2f, cx + unit * 2.6f, headCy + unit * 8.0f)
        canvas.drawRoundRect(tempRect, unit * 1.2f, unit * 1.2f, fillPaint)

        // Tinted glowing smart glasses
        val glassY = headCy - unit * 1.2f
        fillPaint.color = Color.argb(135, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        tempRect.set(cx - unit * 5.8f, glassY - unit * 2.0f, cx - unit * 0.8f, glassY + unit * 1.8f)
        canvas.drawRoundRect(tempRect, unit * 1.0f, unit * 1.0f, fillPaint)
        tempRect.set(cx + unit * 0.8f, glassY - unit * 2.0f, cx + unit * 5.8f, glassY + unit * 1.8f)
        canvas.drawRoundRect(tempRect, unit * 1.0f, unit * 1.0f, fillPaint)

        strokePaint.color = Color.rgb(18, 22, 30)
        strokePaint.strokeWidth = unit * 0.8f
        tempRect.set(cx - unit * 5.8f, glassY - unit * 2.0f, cx - unit * 0.8f, glassY + unit * 1.8f)
        canvas.drawRoundRect(tempRect, unit * 1.0f, unit * 1.0f, strokePaint)
        tempRect.set(cx + unit * 0.8f, glassY - unit * 2.0f, cx + unit * 5.8f, glassY + unit * 1.8f)
        canvas.drawRoundRect(tempRect, unit * 1.0f, unit * 1.0f, strokePaint)
        canvas.drawLine(cx - unit * 0.8f, glassY - unit * 0.4f, cx + unit * 0.8f, glassY - unit * 0.4f, strokePaint)

        // Confident smile
        strokePaint.color = Color.rgb(120, 62, 54)
        strokePaint.strokeWidth = unit * 0.8f
        tempRect.set(cx - unit * 2.8f, headCy + unit * 1.8f, cx + unit * 2.8f, headCy + unit * 4.8f)
        canvas.drawArc(tempRect, 15f, 150f, false, strokePaint)
    }

    private fun drawInventorArm(
        canvas: Canvas,
        shoulderX: Float,
        shoulderY: Float,
        angleDeg: Float,
        unit: Float,
        jacket: Int,
        skin: Int,
        accentColor: Int,
        withHoloOrb: Boolean,
        timeSec: Float
    ) {
        canvas.save()
        canvas.rotate(angleDeg, shoulderX, shoulderY)
        fillPaint.color = jacket
        tempRect.set(shoulderX - unit * 3.0f, shoulderY, shoulderX + unit * 3.0f, shoulderY + unit * 22.5f)
        canvas.drawRoundRect(tempRect, unit * 2.4f, unit * 2.4f, fillPaint)

        val handY = shoulderY + unit * 24.4f
        fillPaint.color = skin
        canvas.drawCircle(shoulderX, handY, unit * 2.4f, fillPaint)

        if (withHoloOrb) {
            val orbY = handY + unit * 5.8f + sin(timeSec * 5f) * unit * 1.1f
            glowPaint.shader = RadialGradient(
                shoulderX, orbY, unit * 5.2f,
                intArrayOf(
                    Color.WHITE,
                    Color.argb(185, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.42f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawCircle(shoulderX, orbY, unit * 5.2f, glowPaint)
            glowPaint.shader = null
            strokePaint.color = accentColor
            strokePaint.strokeWidth = unit * 0.7f
            canvas.drawCircle(shoulderX, orbY, unit * 3.2f, strokePaint)
        }
        canvas.restore()
    }
}
