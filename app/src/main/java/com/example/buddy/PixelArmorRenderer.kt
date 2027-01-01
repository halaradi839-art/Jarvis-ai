package com.example.buddy

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * High-definition realistic vector-shader full-body companion renderer.
 *
 * Uses a canonical 180x260 authoring coordinate space scaled cleanly to any View size
 * (thumbnails, floating overlay, lockscreen stage) with smooth anti-aliased armor
 * anatomy, multi-stop metallic gradients, Fresnel rim lighting, recessed ambient
 * occlusion seams, specular edge bevels, reactor/repulsor bounce light, articulated
 * joints, animated boot plasma thrusters, flowing cloth/tendril physics, and custom
 * signature hardware for all 18 suits.
 */
class PixelArmorRenderer {

    private companion object {
        const val DOC_W = 180f
        const val DOC_H = 260f
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val tempRect = RectF()

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        style: BuddyStyle,
        suit: BuddySuit,
        timeSec: Float,
        waveBoost: Float = 0f,
        showCloseChip: Boolean = false,
        showShadow: Boolean = true
    ) {
        if (width <= 0f || height <= 0f) return

        when (style) {
            BuddyStyle.EXO_MECH -> {
                val bob = sin(timeSec * 2.4f) * height * 0.017f
                if (showShadow) {
                    drawGroundShadow(canvas, width * 0.48f, height * 0.92f, width * 0.30f, height * 0.036f, suit, timeSec)
                }
                val scale = min(width / DOC_W, (height * 0.94f) / DOC_H)
                val ox = (width - DOC_W * scale) * 0.5f
                val oy = height * 0.91f - DOC_H * scale + bob

                canvas.save()
                canvas.translate(ox, oy)
                canvas.scale(scale, scale)
                drawRealisticArmor(canvas, suit, timeSec, waveBoost)
                canvas.restore()
            }

            BuddyStyle.INVENTOR -> {
                val bob = sin(timeSec * 2.1f) * height * 0.013f
                if (showShadow) {
                    drawGroundShadow(canvas, width * 0.50f, height * 0.92f, width * 0.24f, height * 0.030f, suit, timeSec)
                }
                val scale = min(width / DOC_W, (height * 0.93f) / DOC_H)
                val ox = (width - DOC_W * scale) * 0.5f
                val oy = height * 0.91f - DOC_H * scale + bob

                canvas.save()
                canvas.translate(ox, oy)
                canvas.scale(scale, scale)
                drawRealisticInventor(canvas, suit, timeSec, waveBoost)
                canvas.restore()
            }

            BuddyStyle.DUO -> {
                val bobA = sin(timeSec * 2.4f) * height * 0.015f
                val bobB = sin(timeSec * 2.1f + 1.2f) * height * 0.012f
                if (showShadow) {
                    drawGroundShadow(canvas, width * 0.31f, height * 0.92f, width * 0.22f, height * 0.030f, suit, timeSec)
                    drawGroundShadow(canvas, width * 0.72f, height * 0.92f, width * 0.18f, height * 0.026f, suit, timeSec)
                }
                val scaleA = min((width * 0.62f) / DOC_W, (height * 0.90f) / DOC_H)
                val oxA = width * 0.31f - DOC_W * scaleA * 0.5f
                val oyA = height * 0.91f - DOC_H * scaleA + bobA
                canvas.save()
                canvas.translate(oxA, oyA)
                canvas.scale(scaleA, scaleA)
                drawRealisticArmor(canvas, suit, timeSec, waveBoost)
                canvas.restore()

                val scaleB = min((width * 0.50f) / DOC_W, (height * 0.80f) / DOC_H)
                val oxB = width * 0.72f - DOC_W * scaleB * 0.5f
                val oyB = height * 0.91f - DOC_H * scaleB + bobB
                canvas.save()
                canvas.translate(oxB, oyB)
                canvas.scale(scaleB, scaleB)
                drawRealisticInventor(canvas, suit, timeSec, waveBoost * 0.7f)
                canvas.restore()
            }
        }

        if (showCloseChip) {
            drawCloseChip(canvas, width, height)
        }
    }

    // =========================================================================
    // REALISTIC FULL-BODY EXO-ARMOR HERO (180x260)
    // =========================================================================

    private fun drawRealisticArmor(
        canvas: Canvas,
        suit: BuddySuit,
        t: Float,
        waveBoost: Float
    ) {
        val breath = sin(t * 1.9f) * 1.4f
        val pulse = 0.88f + 0.12f * sin(t * 5.2f)
        val sway = sin(t * 2.0f) * 3.8f
        val repulsorBoost = pulse + waveBoost * 0.65f
        val armLift = waveBoost * 24f

        // 0. Back atmospheric halo / energy aura
        drawBackAura(canvas, suit, t, pulse)

        // 1. Back attachments (Halo, Nano wings, Cape, Hooded Cloak back, Symbiote tendrils)
        if (suit.isCosmic) {
            drawCosmicHalo(canvas, 90f, 38f, t)
        }
        if (suit.hasCape || suit.hasHoodedCloak) {
            drawFlowingCape(canvas, suit, t, sway)
        }
        if (suit.isNanotech) {
            drawNanoWings(canvas, suit, t, pulse)
        }
        if (suit.isSymbiote) {
            drawSymbioteTendrils(canvas, suit, t)
        }

        // 2. Shoulder-mounted heavy minigun turret (rear-mounted bracket + barrel assembly)
        if (suit.hasShoulderCannon) {
            drawShoulderMinigun(canvas, suit, t)
        }

        // 3. Rear hover thruster plumes under boots
        drawBootThruster(canvas, 73f, 241f, 1.0f, suit, t, pulse)
        drawBootThruster(canvas, 111f, 207f, 0.82f, suit, t, pulse * 0.94f)

        // 4. Right leg (viewer's left — swept long heroic downward stance)
        drawRearRightLeg(canvas, suit, breath)

        // 5. Left leg (viewer's right — bent dynamically forward in flight)
        drawForwardLeftLeg(canvas, suit, breath)

        // 6. Right arm (viewer's left — strong downward athletic sweep)
        drawRightArm(canvas, suit, breath)

        // 7. Pelvis, waist flex mesh & armored abdominal stack
        drawTorsoCore(canvas, suit, breath)

        // 8. Left shoulder / bicep / forearm / open repulsor palm (viewer's right — dynamic lift!)
        drawLeftRepulsorArm(canvas, suit, breath, armLift, repulsorBoost, t)

        // 9. Broad heroic chest cuirass, shoulder pauldrons & collar
        drawChestAndShoulders(canvas, suit, breath, pulse, t)

        // 10. Signature chest emblem / reactor / skull / symbiote crest / furnace
        drawChestCenterpiece(canvas, suit, breath, pulse, t)

        // 11. Segmented neck, jawline & sculpted realistic helmet
        drawNeckAndHelmet(canvas, suit, breath, pulse, t)

        // 12. Hooded cowl mantle draping over helmet & shoulders (Doctor Doom / Infamous)
        if (suit.hasHoodedCloak) {
            drawHoodedCowlAndClasps(canvas, suit, sway)
        }

        // 13. Crown for Emperor Stark
        if (suit.isEmperor) {
            drawEmperorCrown(canvas, suit, 89f, 14f - breath * 0.35f, pulse)
        }

        // 14. Cosmic starlight specks glinting across armor plates
        if (suit.isCosmic) {
            drawCosmicStars(canvas, t)
        }

        // 15. Animated lightning arcs for Iron Thor
        if (suit.hasLightning) {
            drawLightningArcs(canvas, suit, t)
        }
    }

    private fun drawBackAura(canvas: Canvas, suit: BuddySuit, t: Float, pulse: Float) {
        val alpha = if (suit.isCosmic || suit.isEmperor || suit.hasLightning) 92 else 52
        fillPaint.shader = RadialGradient(
            90f, 112f, 88f,
            intArrayOf(
                withAlpha(suit.coreGlow, (alpha * pulse).toInt()),
                withAlpha(suit.coreGlow, (alpha * 0.25f).toInt()),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(90f, 112f, 88f, fillPaint)
        fillPaint.shader = null
    }

    private fun drawCosmicHalo(canvas: Canvas, cx: Float, cy: Float, t: Float) {
        canvas.save()
        canvas.translate(cx, cy)
        // Radiant outer bloom
        fillPaint.shader = RadialGradient(
            0f, 0f, 52f,
            intArrayOf(
                withAlpha(Color.rgb(255, 240, 178), 110),
                withAlpha(Color.rgb(122, 92, 228), 65),
                Color.TRANSPARENT
            ),
            floatArrayOf(0.25f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(0f, 0f, 52f, fillPaint)
        fillPaint.shader = null

        // Outer golden astrolabe ring
        strokePaint.color = withAlpha(Color.rgb(255, 232, 148), 215)
        strokePaint.strokeWidth = 2.0f
        canvas.drawCircle(0f, 0f, 34f, strokePaint)
        strokePaint.color = withAlpha(Color.rgb(140, 232, 255), 165)
        strokePaint.strokeWidth = 1.0f
        canvas.drawCircle(0f, 0f, 29f, strokePaint)

        // Rotating radial sunburst spokes
        canvas.rotate(t * 14f)
        strokePaint.strokeWidth = 1.3f
        for (i in 0 until 12) {
            val angle = i * (PI / 6.0)
            val rIn = 31f
            val rOut = if (i % 2 == 0) 45f else 39f
            strokePaint.color = withAlpha(
                if (i % 2 == 0) Color.rgb(255, 242, 178) else Color.rgb(160, 234, 255),
                if (i % 2 == 0) 225 else 155
            )
            canvas.drawLine(
                (cos(angle) * rIn).toFloat(), (sin(angle) * rIn).toFloat(),
                (cos(angle) * rOut).toFloat(), (sin(angle) * rOut).toFloat(),
                strokePaint
            )
        }
        canvas.restore()
    }

    private fun drawFlowingCape(canvas: Canvas, suit: BuddySuit, t: Float, sway: Float) {
        val hi = if (suit.cloakHi != 0) suit.cloakHi else suit.trimHi
        val mid = if (suit.cloakMid != 0) suit.cloakMid else suit.trimMid
        val dark = if (suit.cloakDark != 0) suit.cloakDark else suit.trimDark

        // Outer flowing fabric silhouette
        path.reset()
        path.moveTo(56f, 58f)
        path.cubicTo(40f, 92f, 26f + sway * 0.6f, 154f, 16f + sway * 1.4f, 224f)
        path.cubicTo(40f + sway * 0.9f, 234f, 66f + sway * 0.5f, 218f, 92f + sway * 0.6f, 236f)
        path.cubicTo(118f + sway * 0.7f, 224f, 140f + sway * 1.0f, 232f, 158f + sway * 1.3f, 212f)
        path.cubicTo(150f + sway * 0.7f, 148f, 134f, 92f, 120f, 58f)
        path.close()

        fillPaint.shader = LinearGradient(
            30f, 56f, 145f, 232f,
            intArrayOf(hi, mid, dark, darken(dark, 0.55f)),
            floatArrayOf(0f, 0.35f, 0.75f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null

        // Realistic velvet cloth fold highlights (left, center, right pleats)
        val foldXs = listOf(42f, 70f, 108f, 134f)
        foldXs.forEachIndexed { idx, fx ->
            val phase = t * 2.1f + idx * 0.7f
            val fSway = sin(phase) * 3.2f
            path.reset()
            path.moveTo(fx + 14f, 68f)
            path.cubicTo(
                fx + fSway * 0.6f, 122f,
                fx - 8f + fSway, 174f,
                fx - 12f + fSway * 1.2f, 224f
            )
            path.lineTo(fx + 4f + fSway * 1.2f, 226f)
            path.cubicTo(
                fx + 8f + fSway, 174f,
                fx + 16f + fSway * 0.6f, 124f,
                fx + 22f, 68f
            )
            path.close()
            fillPaint.shader = LinearGradient(
                fx - 10f, 70f, fx + 20f, 220f,
                intArrayOf(withAlpha(hi, 125), withAlpha(mid, 20), withAlpha(dark, 110)),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, fillPaint)
            fillPaint.shader = null
        }

        // Crisp cape hem rim
        strokePaint.color = withAlpha(darken(dark, 0.4f), 200)
        strokePaint.strokeWidth = 1.6f
        path.reset()
        path.moveTo(56f, 58f)
        path.cubicTo(40f, 92f, 26f + sway * 0.6f, 154f, 16f + sway * 1.4f, 224f)
        path.cubicTo(40f + sway * 0.9f, 234f, 66f + sway * 0.5f, 218f, 92f + sway * 0.6f, 236f)
        path.cubicTo(118f + sway * 0.7f, 224f, 140f + sway * 1.0f, 232f, 158f + sway * 1.3f, 212f)
        path.cubicTo(150f + sway * 0.7f, 148f, 134f, 92f, 120f, 58f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawNanoWings(canvas: Canvas, suit: BuddySuit, t: Float, pulse: Float) {
        val wingFlex = sin(t * 3.1f) * 3.0f
        // Twin swept aerodynamic nanotech wing-vanes
        val drawWing = { mirror: Float ->
            canvas.save()
            canvas.translate(90f, 68f)
            canvas.scale(mirror, 1f)

            // Main swept carbon/alloy blade
            path.reset()
            path.moveTo(18f, 2f)
            path.cubicTo(44f, -14f - wingFlex, 66f, -32f - wingFlex, 78f, -44f - wingFlex)
            path.lineTo(66f, -12f - wingFlex * 0.6f)
            path.cubicTo(54f, 4f, 38f, 16f, 22f, 18f)
            path.close()
            fillPaint.shader = LinearGradient(
                18f, -40f, 76f, 20f,
                intArrayOf(suit.primaryHi, suit.primaryMid, suit.primaryDark),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, fillPaint)
            fillPaint.shader = null
            strokePaint.color = withAlpha(suit.outlineColor, 200)
            strokePaint.strokeWidth = 1.4f
            canvas.drawPath(path, strokePaint)

            // Secondary lower stabilizer fin
            path.reset()
            path.moveTo(22f, 16f)
            path.lineTo(58f, 14f + wingFlex * 0.5f)
            path.lineTo(44f, 28f + wingFlex * 0.4f)
            path.lineTo(18f, 24f)
            path.close()
            fillPaint.color = suit.primaryDark
            canvas.drawPath(path, fillPaint)

            // Glowing micro-plasma vein lines inside the wing
            strokePaint.color = withAlpha(suit.coreGlow, (205 * pulse).toInt())
            strokePaint.strokeWidth = 1.5f
            canvas.drawLine(24f, 4f, 68f, -32f - wingFlex, strokePaint)
            canvas.drawLine(26f, 12f, 54f, -6f - wingFlex * 0.5f, strokePaint)

            // Inner white specular filament
            strokePaint.color = withAlpha(suit.coreWhite, (190 * pulse).toInt())
            strokePaint.strokeWidth = 0.7f
            canvas.drawLine(24f, 4f, 64f, -29f - wingFlex, strokePaint)
            canvas.restore()
        }
        drawWing(1f)
        drawWing(-1f)
    }

    private fun drawSymbioteTendrils(canvas: Canvas, suit: BuddySuit, t: Float) {
        val seeds = floatArrayOf(-1f, -0.7f, -0.35f, 0.35f, 0.7f, 1f)
        seeds.forEachIndexed { idx, side ->
            val phase = t * 2.8f + idx * 1.15f
            val baseX = 90f + side * 26f
            val baseY = if (idx in 1..4) 64f else 84f
            val tipX = baseX + side * (36f + sin(phase) * 14f)
            val tipY = baseY - 22f + cos(phase * 1.2f) * 28f + idx * 3f
            val ctrlX = baseX + side * (16f + cos(phase) * 12f)
            val ctrlY = baseY - 34f + sin(phase * 0.9f) * 16f

            path.reset()
            path.moveTo(baseX, baseY - 3.5f)
            path.quadTo(ctrlX, ctrlY - 3f, tipX, tipY)
            path.quadTo(ctrlX, ctrlY + 4f, baseX, baseY + 4f)
            path.close()

            fillPaint.shader = LinearGradient(
                baseX, baseY, tipX, tipY,
                intArrayOf(suit.underDark, suit.primaryDark, suit.primaryHi),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, fillPaint)
            fillPaint.shader = null

            // Glossy wet obsidian rim
            strokePaint.color = withAlpha(Color.rgb(188, 200, 232), 115)
            strokePaint.strokeWidth = 0.8f
            path.reset()
            path.moveTo(baseX, baseY - 3f)
            path.quadTo(ctrlX, ctrlY - 3f, tipX, tipY)
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun drawShoulderMinigun(canvas: Canvas, suit: BuddySuit, t: Float) {
        val recoil = sin(t * 24f) * 0.6f
        canvas.save()
        // Articulated hydraulic arm from back-right shoulder
        strokePaint.color = Color.rgb(34, 38, 46)
        strokePaint.strokeWidth = 6.5f
        canvas.drawLine(64f, 62f, 44f, 44f, strokePaint)
        strokePaint.color = Color.rgb(112, 118, 130)
        strokePaint.strokeWidth = 2.0f
        canvas.drawLine(64f, 62f, 44f, 44f, strokePaint)

        // Pivot housing
        fillPaint.shader = RadialGradient(
            44f, 44f, 8f,
            intArrayOf(Color.rgb(142, 148, 160), Color.rgb(42, 46, 54), Color.rgb(18, 20, 24)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(44f, 44f, 7.5f, fillPaint)
        fillPaint.shader = null

        // Heavy gun receiver box
        tempRect.set(22f + recoil, 33f, 52f + recoil, 48f)
        fillPaint.shader = LinearGradient(
            22f, 33f, 22f, 48f,
            intArrayOf(Color.rgb(122, 128, 140), Color.rgb(48, 52, 60), Color.rgb(22, 24, 30)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(tempRect, 3f, 3f, fillPaint)
        fillPaint.shader = null
        strokePaint.color = Color.rgb(14, 16, 20)
        strokePaint.strokeWidth = 1.2f
        canvas.drawRoundRect(tempRect, 3f, 3f, strokePaint)

        // Multi-barrel rotary cluster pointing forward-left
        val barrelYs = floatArrayOf(35.5f, 38.8f, 42.1f, 45.2f)
        barrelYs.forEach { by ->
            fillPaint.shader = LinearGradient(
                0f, by - 1.5f, 0f, by + 1.5f,
                intArrayOf(Color.rgb(180, 186, 198), Color.rgb(72, 76, 86), Color.rgb(24, 26, 32)),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(6f + recoil, by - 1.2f, 24f + recoil, by + 1.2f, fillPaint)
            fillPaint.shader = null
        }
        // Barrel clamp bands
        fillPaint.color = Color.rgb(92, 98, 110)
        canvas.drawRect(10f + recoil, 34f, 13f + recoil, 46.5f, fillPaint)
        canvas.drawRect(19f + recoil, 34f, 22f + recoil, 46.5f, fillPaint)

        // Muzzle heat glow tip for Iron Warrior
        if (suit.hasHeavyVents) {
            fillPaint.shader = RadialGradient(
                6f + recoil, 40.5f, 7f,
                intArrayOf(withAlpha(suit.coreWhite, 220), withAlpha(suit.coreGlow, 150), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(6f + recoil, 40.5f, 7f, fillPaint)
            fillPaint.shader = null
        }
        canvas.restore()
    }

    private fun drawBootThruster(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        scale: Float,
        suit: BuddySuit,
        t: Float,
        pulse: Float
    ) {
        val flicker = 0.85f + 0.25f * absSin(t * 17f + cx)
        val len = 30f * scale * flicker

        // Outer soft plasma glow plume
        fillPaint.shader = RadialGradient(
            cx, cy + len * 0.2f, 22f * scale,
            intArrayOf(
                withAlpha(suit.coreGlow, (145 * pulse).toInt()),
                withAlpha(suit.coreGlow, 45),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy + len * 0.2f, 22f * scale, fillPaint)
        fillPaint.shader = null

        // Outer jet cone
        path.reset()
        path.moveTo(cx - 7.5f * scale, cy)
        path.quadTo(cx - 10f * scale, cy + len * 0.52f, cx, cy + len)
        path.quadTo(cx + 10f * scale, cy + len * 0.52f, cx + 7.5f * scale, cy)
        path.close()
        fillPaint.shader = LinearGradient(
            cx, cy, cx, cy + len,
            intArrayOf(suit.coreWhite, suit.coreGlow, withAlpha(suit.coreGlow, 0)),
            floatArrayOf(0f, 0.36f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null

        // Inner white-hot core cone
        path.reset()
        path.moveTo(cx - 3.6f * scale, cy)
        path.quadTo(cx - 3.2f * scale, cy + len * 0.35f, cx, cy + len * 0.58f)
        path.quadTo(cx + 3.2f * scale, cy + len * 0.35f, cx + 3.6f * scale, cy)
        path.close()
        fillPaint.color = withAlpha(suit.coreWhite, 235)
        canvas.drawPath(path, fillPaint)
    }

    private fun drawRearRightLeg(canvas: Canvas, suit: BuddySuit, breath: Float) {
        // Dark hip ball-joint socket
        drawJointDisc(canvas, 77f, 134f, 9f, suit)

        // Muscular swept quadriceps thigh (primary metallic armor)
        path.reset()
        path.moveTo(64f, 128f)
        path.cubicTo(56f, 148f, 59f, 174f, 65f, 186f)
        path.lineTo(83f, 184f)
        path.cubicTo(88f, 168f, 89f, 148f, 87f, 130f)
        path.close()
        drawMetallicPlate(canvas, path, 56f, 128f, 88f, 186f, suit, usePrimary = true)

        // Side outer thigh trim strip (gold/accent)
        path.reset()
        path.moveTo(62f, 135f)
        path.cubicTo(59f, 149f, 60f, 165f, 64f, 176f)
        path.lineTo(68f, 174f)
        path.cubicTo(65f, 163f, 65f, 149f, 67f, 137f)
        path.close()
        drawMetallicPlate(canvas, path, 59f, 135f, 69f, 176f, suit, usePrimary = false)

        // Inner thigh dark mechanical flex channel
        strokePaint.color = withAlpha(suit.underDark, 220)
        strokePaint.strokeWidth = 3.2f
        canvas.drawLine(82f, 138f, 80f, 178f, strokePaint)

        // Patella knee joint + bevel cap
        drawJointDisc(canvas, 74f, 185f, 7.5f, suit)
        path.reset()
        path.moveTo(66f, 179f)
        path.lineTo(79f, 178f)
        path.lineTo(81f, 190f)
        path.lineTo(73f, 194f)
        path.lineTo(65f, 189f)
        path.close()
        drawMetallicPlate(canvas, path, 65f, 178f, 82f, 194f, suit, usePrimary = false)

        // Sculpted calf / shin S-curve armor
        path.reset()
        path.moveTo(65f, 190f)
        path.cubicTo(61f, 206f, 64f, 224f, 66f, 236f)
        path.lineTo(79f, 236f)
        path.cubicTo(85f, 220f, 87f, 202f, 81f, 189f)
        path.close()
        drawMetallicPlate(canvas, path, 61f, 189f, 86f, 236f, suit, usePrimary = true)

        // Shin ridge specular highlight seam
        strokePaint.color = withAlpha(suit.primaryHi, 145)
        strokePaint.strokeWidth = 1.4f
        canvas.drawLine(72f, 194f, 71f, 230f, strokePaint)
        strokePaint.color = withAlpha(suit.outlineColor, 185)
        strokePaint.strokeWidth = 1.0f
        canvas.drawLine(67f, 212f, 81f, 210f, strokePaint)

        // Sleek armored flight boot
        path.reset()
        path.moveTo(66f, 232f)
        path.lineTo(79f, 232f)
        path.lineTo(83f, 240f)
        path.lineTo(75f, 246f)
        path.lineTo(63f, 244f)
        path.lineTo(61f, 238f)
        path.close()
        drawMetallicPlate(canvas, path, 61f, 232f, 83f, 246f, suit, usePrimary = true)

        // Ankle flex joint ring
        drawMetallicSeam(canvas, 65f, 232f, 80f, 231f, suit)
    }

    private fun drawForwardLeftLeg(canvas: Canvas, suit: BuddySuit, breath: Float) {
        // Hip ball-joint
        drawJointDisc(canvas, 102f, 134f, 9f, suit)

        // Bent forward muscular thigh sweeping toward viewer's right
        path.reset()
        path.moveTo(92f, 130f)
        path.cubicTo(94f, 146f, 104f, 160f, 114f, 166f)
        path.lineTo(126f, 152f)
        path.cubicTo(122f, 136f, 114f, 126f, 104f, 124f)
        path.close()
        drawMetallicPlate(canvas, path, 92f, 124f, 126f, 166f, suit, usePrimary = true)

        // Thigh golden accent plate
        path.reset()
        path.moveTo(106f, 129f)
        path.lineTo(121f, 142f)
        path.lineTo(118f, 152f)
        path.lineTo(104f, 138f)
        path.close()
        drawMetallicPlate(canvas, path, 104f, 129f, 122f, 152f, suit, usePrimary = false)

        // Prominent knee hinge & beveled cap
        drawJointDisc(canvas, 118f, 161f, 7.8f, suit)
        path.reset()
        path.moveTo(111f, 153f)
        path.lineTo(125f, 151f)
        path.lineTo(129f, 163f)
        path.lineTo(121f, 169f)
        path.lineTo(111f, 164f)
        path.close()
        drawMetallicPlate(canvas, path, 111f, 151f, 129f, 169f, suit, usePrimary = false)

        // Bent lower shin & muscular calf swept cleanly under knee
        path.reset()
        path.moveTo(113f, 166f)
        path.cubicTo(107f, 178f, 104f, 194f, 105f, 204f)
        path.lineTo(117f, 205f)
        path.cubicTo(124f, 192f, 127f, 177f, 123f, 164f)
        path.close()
        drawMetallicPlate(canvas, path, 104f, 164f, 127f, 205f, suit, usePrimary = true)

        // Shin highlight edge
        strokePaint.color = withAlpha(suit.primaryHi, 160)
        strokePaint.strokeWidth = 1.4f
        canvas.drawLine(119f, 168f, 112f, 200f, strokePaint)

        // Bent pointed hovering flight boot
        path.reset()
        path.moveTo(105f, 201f)
        path.lineTo(117f, 202f)
        path.lineTo(124f, 211f)
        path.lineTo(117f, 216f)
        path.lineTo(103f, 212f)
        path.lineTo(101f, 206f)
        path.close()
        drawMetallicPlate(canvas, path, 101f, 201f, 124f, 216f, suit, usePrimary = true)
        drawMetallicSeam(canvas, 105f, 201f, 118f, 202f, suit)
    }

    private fun drawRightArm(canvas: Canvas, suit: BuddySuit, breath: Float) {
        val by = breath * 0.6f
        // Under-shoulder ball joint
        drawJointDisc(canvas, 56f, 70f + by, 9.5f, suit)

        // Muscular armored bicep (trim metallic)
        path.reset()
        path.moveTo(47f, 70f + by)
        path.cubicTo(36f, 84f + by, 30f, 100f + by, 28f, 112f + by)
        path.lineTo(44f, 115f + by)
        path.cubicTo(50f, 102f + by, 56f, 88f + by, 59f, 74f + by)
        path.close()
        drawMetallicPlate(canvas, path, 28f, 70f + by, 59f, 115f + by, suit, usePrimary = false)

        // Outer bicep red/primary cap plate
        path.reset()
        path.moveTo(44f, 76f + by)
        path.cubicTo(37f, 87f + by, 34f, 97f + by, 33f, 104f + by)
        path.lineTo(41f, 106f + by)
        path.cubicTo(45f, 97f + by, 49f, 87f + by, 51f, 79f + by)
        path.close()
        drawMetallicPlate(canvas, path, 33f, 76f + by, 51f, 106f + by, suit, usePrimary = true)

        // Elbow rotary joint bearing
        drawJointDisc(canvas, 34f, 115f + by, 6.8f, suit)

        // Muscular forearm gauntlet sweeping downward-left
        path.reset()
        path.moveTo(27f, 113f + by)
        path.cubicTo(19f, 127f + by, 18f, 141f + by, 21f, 151f + by)
        path.lineTo(35f, 152f + by)
        path.cubicTo(40f, 140f + by, 44f, 126f + by, 43f, 114f + by)
        path.close()
        drawMetallicPlate(canvas, path, 18f, 113f + by, 44f, 152f + by, suit, usePrimary = true)

        // Forearm missile/seam recess
        strokePaint.color = withAlpha(suit.outlineColor, 195)
        strokePaint.strokeWidth = 1.2f
        canvas.drawLine(22f, 131f + by, 38f, 133f + by, strokePaint)
        strokePaint.color = withAlpha(suit.primaryHi, 155)
        strokePaint.strokeWidth = 1.2f
        canvas.drawLine(26f, 117f + by, 23f, 146f + by, strokePaint)

        // Armored fist / semi-open hand
        path.reset()
        path.moveTo(21f, 149f + by)
        path.lineTo(34f, 150f + by)
        path.lineTo(36f, 162f + by)
        path.lineTo(29f, 169f + by)
        path.lineTo(19f, 165f + by)
        path.lineTo(17f, 156f + by)
        path.close()
        drawMetallicPlate(canvas, path, 17f, 149f + by, 36f, 169f + by, suit, usePrimary = true)
        // Finger knuckle crease lines
        strokePaint.color = withAlpha(suit.outlineColor, 210)
        strokePaint.strokeWidth = 1.1f
        canvas.drawLine(20f, 160f + by, 32f, 161f + by, strokePaint)
        canvas.drawLine(24f, 159f + by, 24f, 167f + by, strokePaint)
        canvas.drawLine(29f, 160f + by, 29f, 168f + by, strokePaint)
    }

    private fun drawTorsoCore(canvas: Canvas, suit: BuddySuit, breath: Float) {
        // Tapered dark mechanical oblique / rib under-suit (classic V-taper)
        path.reset()
        path.moveTo(64f, 84f - breath)
        path.lineTo(114f, 84f - breath)
        path.cubicTo(111f, 102f, 108f, 118f, 106f, 126f)
        path.lineTo(72f, 126f)
        path.cubicTo(70f, 118f, 67f, 102f, 64f, 84f - breath)
        path.close()
        fillPaint.shader = LinearGradient(
            64f, 84f, 114f, 126f,
            intArrayOf(suit.underMid, suit.underDark, darken(suit.underDark, 0.7f)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null
        strokePaint.color = withAlpha(suit.outlineColor, 210)
        strokePaint.strokeWidth = 1.3f
        canvas.drawPath(path, strokePaint)

        // Stacked sculpted abdominal armor plates (3 tiers)
        val abYs = floatArrayOf(89f, 101f, 113f)
        val abWs = floatArrayOf(34f, 30f, 26f)
        abYs.forEachIndexed { idx, ay ->
            val hw = abWs[idx] * 0.5f
            val cx = 89f
            path.reset()
            path.moveTo(cx - hw, ay - breath * 0.4f)
            path.lineTo(cx + hw, ay - breath * 0.4f)
            path.lineTo(cx + hw - 2.2f, ay + 9.2f)
            path.lineTo(cx, ay + 11.2f)
            path.lineTo(cx - hw + 2.2f, ay + 9.2f)
            path.close()
            drawMetallicPlate(
                canvas, path,
                cx - hw, ay, cx + hw, ay + 11f,
                suit, usePrimary = (idx != 1 || !suit.hasHeavyVents)
            )
            // Center linea alba seam
            strokePaint.color = withAlpha(suit.outlineColor, 180)
            strokePaint.strokeWidth = 1.0f
            canvas.drawLine(cx, ay + 1f - breath * 0.3f, cx, ay + 10.5f, strokePaint)
        }

        // Ribbed oblique flex armor gills on both waist sides
        for (i in 0..2) {
            val gy = 95f + i * 9f
            strokePaint.color = withAlpha(suit.trimMid, 165)
            strokePaint.strokeWidth = 2.0f
            canvas.drawLine(67f + i * 1.2f, gy, 73f + i * 1.2f, gy + 3f, strokePaint)
            canvas.drawLine(111f - i * 1.2f, gy, 105f - i * 1.2f, gy + 3f, strokePaint)
        }

        // Sculpted tactical hip/pelvis belt assembly
        path.reset()
        path.moveTo(68f, 123f)
        path.lineTo(110f, 123f)
        path.lineTo(113f, 134f)
        path.lineTo(98f, 140f)
        path.lineTo(89f, 148f)
        path.lineTo(80f, 140f)
        path.lineTo(65f, 134f)
        path.close()
        drawMetallicPlate(canvas, path, 65f, 123f, 113f, 148f, suit, usePrimary = true)

        // Hip armor flank pods (trim gold/accent)
        path.reset()
        path.moveTo(66f, 125f)
        path.lineTo(75f, 127f)
        path.lineTo(74f, 138f)
        path.lineTo(63f, 134f)
        path.close()
        drawMetallicPlate(canvas, path, 63f, 125f, 75f, 138f, suit, usePrimary = false)

        path.reset()
        path.moveTo(112f, 125f)
        path.lineTo(103f, 127f)
        path.lineTo(104f, 138f)
        path.lineTo(115f, 134f)
        path.close()
        drawMetallicPlate(canvas, path, 103f, 125f, 115f, 138f, suit, usePrimary = false)
    }

    private fun drawLeftRepulsorArm(
        canvas: Canvas,
        suit: BuddySuit,
        breath: Float,
        armLift: Float,
        repulsorBoost: Float,
        t: Float
    ) {
        val by = breath * 0.6f
        val elbowX = 136f
        val elbowY = 85f - armLift * 0.35f + by
        val handX = 160f
        val handY = 72f - armLift + by

        // Under-arm shoulder socket
        drawJointDisc(canvas, 120f, 72f + by, 9.5f, suit)

        // Upper bicep sweeping outward
        path.reset()
        path.moveTo(118f, 68f + by)
        path.lineTo(elbowX + 2f, elbowY - 7f)
        path.lineTo(elbowX - 2f, elbowY + 8f)
        path.lineTo(114f, 82f + by)
        path.close()
        drawMetallicPlate(canvas, path, 114f, 68f, elbowX + 2f, elbowY + 8f, suit, usePrimary = false)

        // Elbow rotary joint bearing
        drawJointDisc(canvas, elbowX, elbowY, 6.5f, suit)

        // Tapered muscular forearm reaching forward toward repulsor palm
        path.reset()
        path.moveTo(elbowX - 2f, elbowY - 7f)
        path.lineTo(handX - 5f, handY - 6f)
        path.lineTo(handX - 3f, handY + 7f)
        path.lineTo(elbowX - 1f, elbowY + 8f)
        path.close()
        drawMetallicPlate(canvas, path, elbowX - 2f, handY - 7f, handX - 2f, elbowY + 8f, suit, usePrimary = true)

        // Glowing nanotech / reactor seam along forearm
        if (suit.isNanotech || suit.hasLightning) {
            strokePaint.color = withAlpha(suit.coreGlow, 210)
            strokePaint.strokeWidth = 1.5f
            canvas.drawLine(elbowX + 3f, elbowY, handX - 6f, handY, strokePaint)
        }

        // Wrist cuff trim ring
        drawMetallicSeam(canvas, handX - 5f, handY - 6f, handX - 4f, handY + 7f, suit)

        // Open outstretched armored hand & splayed fingers
        fillPaint.color = suit.primaryDark
        path.reset()
        path.moveTo(handX - 5f, handY - 5f)
        path.lineTo(handX + 5f, handY - 11f) // Index up
        path.lineTo(handX + 8f, handY - 9f)
        path.lineTo(handX + 2f, handY - 1f)
        path.lineTo(handX + 10f, handY - 3f) // Middle
        path.lineTo(handX + 10f, handY + 1f)
        path.lineTo(handX + 3f, handY + 2f)
        path.lineTo(handX + 8f, handY + 6f) // Ring/pinky
        path.lineTo(handX + 5f, handY + 9f)
        path.lineTo(handX - 4f, handY + 7f)
        path.close()
        drawMetallicPlate(canvas, path, handX - 5f, handY - 11f, handX + 11f, handY + 9f, suit, usePrimary = true)

        // Volumetric pulsing palm repulsor beam bloom
        val palmX = handX + 1f
        val palmY = handY + 0.5f
        val rRadius = 18f * repulsorBoost.coerceAtMost(1.75f)
        fillPaint.shader = RadialGradient(
            palmX, palmY, rRadius,
            intArrayOf(
                Color.WHITE,
                withAlpha(suit.coreWhite, 230),
                withAlpha(suit.coreGlow, 170),
                withAlpha(suit.coreGlow, 45),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.16f, 0.36f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(palmX, palmY, rRadius, fillPaint)
        fillPaint.shader = null

        // Crisp concentric repulsor ring
        strokePaint.color = withAlpha(suit.coreWhite, 210)
        strokePaint.strokeWidth = 1.1f
        canvas.drawCircle(palmX, palmY, 4.2f + sin(t * 9f) * 0.5f, strokePaint)
    }

    private fun drawChestAndShoulders(
        canvas: Canvas,
        suit: BuddySuit,
        breath: Float,
        pulse: Float,
        t: Float
    ) {
        val by = breath

        // Sweeping trapezius collar deck
        path.reset()
        path.moveTo(64f, 54f - by * 0.5f)
        path.lineTo(79f, 46f - by * 0.5f)
        path.lineTo(99f, 46f - by * 0.5f)
        path.lineTo(114f, 54f - by * 0.5f)
        path.lineTo(112f, 66f - by * 0.4f)
        path.lineTo(66f, 66f - by * 0.4f)
        path.close()
        drawMetallicPlate(canvas, path, 64f, 46f, 114f, 66f, suit, usePrimary = true)

        // Heroic broad interlocking pectoral cuirass
        path.reset()
        path.moveTo(52f, 56f - by * 0.4f)
        path.cubicTo(62f, 49f - by * 0.5f, 116f, 49f - by * 0.5f, 126f, 56f - by * 0.4f)
        path.cubicTo(128f, 68f - by * 0.2f, 121f, 84f, 114f, 92f)
        path.lineTo(89f, 97f)
        path.lineTo(64f, 92f)
        path.cubicTo(57f, 84f, 50f, 68f - by * 0.2f, 52f, 56f - by * 0.4f)
        path.close()
        drawMetallicPlate(canvas, path, 50f, 49f, 128f, 97f, suit, usePrimary = true)

        // Upper chest collar bevel & reactor light spill
        path.reset()
        path.moveTo(64f, 56f - by * 0.4f)
        path.lineTo(89f, 61f - by * 0.3f)
        path.lineTo(114f, 56f - by * 0.4f)
        path.lineTo(106f, 68f - by * 0.2f)
        path.lineTo(89f, 71f - by * 0.2f)
        path.lineTo(72f, 68f - by * 0.2f)
        path.close()
        drawMetallicPlate(canvas, path, 64f, 56f, 114f, 71f, suit, usePrimary = false)

        // Pectoral sculpted contour seam lines
        strokePaint.color = withAlpha(suit.outlineColor, 200)
        strokePaint.strokeWidth = 1.4f
        path.reset()
        path.moveTo(57f, 74f)
        path.quadTo(71f, 89f, 89f, 90f)
        path.quadTo(107f, 89f, 121f, 74f)
        canvas.drawPath(path, strokePaint)

        // Bright beveled highlight directly above pec seam
        strokePaint.color = withAlpha(suit.primaryHi, 140)
        strokePaint.strokeWidth = 1.0f
        path.reset()
        path.moveTo(58f, 72.5f)
        path.quadTo(71f, 87.2f, 89f, 88.2f)
        path.quadTo(107f, 87.2f, 120f, 72.5f)
        canvas.drawPath(path, strokePaint)

        // Optional nanotech micro-seam veins glowing on pectorals
        if (suit.isNanotech) {
            strokePaint.color = withAlpha(suit.coreGlow, (185 * pulse).toInt())
            strokePaint.strokeWidth = 1.1f
            canvas.drawLine(62f, 66f, 77f, 74f, strokePaint)
            canvas.drawLine(116f, 66f, 101f, 74f, strokePaint)
            canvas.drawLine(70f, 84f, 78f, 92f, strokePaint)
            canvas.drawLine(108f, 84f, 100f, 92f, strokePaint)
        }

        // Broad layered deltoid shoulder pauldrons
        drawShoulderPauldron(canvas, 51f, 61f - by * 0.4f, -1f, suit)
        drawShoulderPauldron(canvas, 127f, 61f - by * 0.4f, 1f, suit)

        // Real reactor colored bounce light across inner shoulders and chest
        fillPaint.shader = RadialGradient(
            89f, 71f - by * 0.2f, 44f,
            intArrayOf(
                withAlpha(suit.coreGlow, (90 * pulse).toInt()),
                withAlpha(suit.coreGlow, 18),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(89f, 71f - by * 0.2f, 44f, fillPaint)
        fillPaint.shader = null
    }

    private fun drawShoulderPauldron(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        mirror: Float,
        suit: BuddySuit
    ) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(mirror, 1f)

        // Sculpted curved dome armor shell
        path.reset()
        path.moveTo(-10f, -6f)
        path.cubicTo(4f, -12f, 18f, -4f, 20f, 14f)
        path.cubicTo(14f, 20f, 2f, 22f, -9f, 16f)
        path.cubicTo(-12f, 8f, -12f, 0f, -10f, -6f)
        path.close()
        drawMetallicPlate(canvas, path, -12f, -12f, 20f, 22f, suit, usePrimary = true)

        // Upper beveled ridge plate
        path.reset()
        path.moveTo(-7f, -4f)
        path.cubicTo(4f, -8f, 14f, -2f, 15f, 7f)
        path.lineTo(4f, 4f)
        path.close()
        drawMetallicPlate(canvas, path, -7f, -8f, 15f, 7f, suit, usePrimary = false)

        // Machined cooling vents for heavy industrial armor
        if (suit.hasHeavyVents) {
            fillPaint.color = suit.outlineColor
            canvas.drawRect(3f, -14f, 8f, -6f, fillPaint)
            canvas.drawRect(10f, -12f, 14f, -4f, fillPaint)
            fillPaint.color = suit.coreGlow
            canvas.drawRect(4.5f, -13f, 6.5f, -10f, fillPaint)
        }

        // Razor tactical spikes for Inquisitor / Night Thrasher
        if (suit.hasSpikedPauldrons) {
            for (s in 0..1) {
                val sx = 2f + s * 9f
                val sy = -8f + s * 4f
                path.reset()
                path.moveTo(sx - 3f, sy + 4f)
                path.lineTo(sx + 2f, sy - 9f)
                path.lineTo(sx + 5f, sy + 4f)
                path.close()
                drawMetallicPlate(canvas, path, sx - 3f, sy - 9f, sx + 5f, sy + 4f, suit, usePrimary = false)
            }
        }
        canvas.restore()
    }

    private fun drawChestCenterpiece(
        canvas: Canvas,
        suit: BuddySuit,
        breath: Float,
        pulse: Float,
        t: Float
    ) {
        val cx = 89f
        val cy = 72f - breath * 0.2f

        when {
            suit.hasSkullEmblem -> {
                // High-contrast crisp painted tactical skull crest across chest cuirass
                path.reset()
                path.moveTo(cx, cy - 11f)
                path.cubicTo(cx + 16f, cy - 11f, cx + 18f, cy + 4f, cx + 11f, cy + 12f)
                path.lineTo(cx + 9f, cy + 25f)
                path.lineTo(cx + 5f, cy + 25f)
                path.lineTo(cx + 5f, cy + 18f)
                path.lineTo(cx + 2f, cy + 18f)
                path.lineTo(cx + 2f, cy + 25f)
                path.lineTo(cx - 2f, cy + 25f)
                path.lineTo(cx - 2f, cy + 18f)
                path.lineTo(cx - 5f, cy + 18f)
                path.lineTo(cx - 5f, cy + 25f)
                path.lineTo(cx - 9f, cy + 25f)
                path.lineTo(cx - 11f, cy + 12f)
                path.cubicTo(cx - 18f, cy + 4f, cx - 16f, cy - 11f, cx, cy - 11f)
                path.close()
                fillPaint.shader = LinearGradient(
                    cx, cy - 11f, cx, cy + 25f,
                    intArrayOf(Color.rgb(252, 252, 255), Color.rgb(214, 218, 226), Color.rgb(162, 168, 178)),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(path, fillPaint)
                fillPaint.shader = null
                strokePaint.color = suit.outlineColor
                strokePaint.strokeWidth = 1.4f
                canvas.drawPath(path, strokePaint)

                // Dark sunken skull eye sockets & nasal cavity
                fillPaint.color = Color.rgb(14, 16, 22)
                path.reset()
                path.moveTo(cx - 10f, cy - 1f)
                path.lineTo(cx - 3f, cy + 1f)
                path.lineTo(cx - 4f, cy + 7f)
                path.lineTo(cx - 11f, cy + 5f)
                path.close()
                canvas.drawPath(path, fillPaint)

                path.reset()
                path.moveTo(cx + 10f, cy - 1f)
                path.lineTo(cx + 3f, cy + 1f)
                path.lineTo(cx + 4f, cy + 7f)
                path.lineTo(cx + 11f, cy + 5f)
                path.close()
                canvas.drawPath(path, fillPaint)

                path.reset()
                path.moveTo(cx, cy + 6f)
                path.lineTo(cx + 3f, cy + 12f)
                path.lineTo(cx - 3f, cy + 12f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }

            suit.isSymbiote -> {
                // Jagged sharp white dragon-spider emblem across the chest
                path.reset()
                path.moveTo(cx, cy - 5f)
                path.lineTo(cx + 8f, cy - 12f)
                path.lineTo(cx + 25f, cy - 9f)
                path.lineTo(cx + 13f, cy + 1f)
                path.lineTo(cx + 26f, cy + 14f)
                path.lineTo(cx + 8f, cy + 8f)
                path.lineTo(cx + 12f, cy + 25f)
                path.lineTo(cx + 2f, cy + 11f)
                path.lineTo(cx, cy + 20f)
                path.lineTo(cx - 2f, cy + 11f)
                path.lineTo(cx - 12f, cy + 25f)
                path.lineTo(cx - 8f, cy + 8f)
                path.lineTo(cx - 26f, cy + 14f)
                path.lineTo(cx - 13f, cy + 1f)
                path.lineTo(cx - 25f, cy - 9f)
                path.lineTo(cx - 8f, cy - 12f)
                path.close()
                fillPaint.color = Color.WHITE
                canvas.drawPath(path, fillPaint)
                strokePaint.color = withAlpha(Color.rgb(190, 210, 255), 140)
                strokePaint.strokeWidth = 0.8f
                canvas.drawPath(path, strokePaint)
            }

            suit.hasHeavyVents -> {
                // Glowing molten industrial furnace chest grate
                tempRect.set(cx - 12f, cy - 9f, cx + 12f, cy + 10f)
                fillPaint.color = suit.outlineColor
                canvas.drawRoundRect(tempRect, 4f, 4f, fillPaint)
                fillPaint.shader = RadialGradient(
                    cx, cy, 13f,
                    intArrayOf(suit.coreWhite, suit.coreGlow, Color.rgb(142, 42, 12)),
                    null,
                    Shader.TileMode.CLAMP
                )
                tempRect.set(cx - 10f, cy - 7f, cx + 10f, cy + 8f)
                canvas.drawRoundRect(tempRect, 3f, 3f, fillPaint)
                fillPaint.shader = null
                // Heavy steel vertical grille bars
                fillPaint.color = Color.rgb(34, 24, 20)
                canvas.drawRect(cx - 5f, cy - 8f, cx - 2.6f, cy + 9f, fillPaint)
                canvas.drawRect(cx + 2.6f, cy - 8f, cx + 5f, cy + 9f, fillPaint)
                canvas.drawRect(cx - 11f, cy - 0.8f, cx + 11f, cy + 1.6f, fillPaint)
            }

            else -> {
                // Iconic inverted triangular / shield Arc Reactor housing
                val bloomR = 26f * pulse
                fillPaint.shader = RadialGradient(
                    cx, cy, bloomR,
                    intArrayOf(
                        withAlpha(suit.coreWhite, 210),
                        withAlpha(suit.coreGlow, 125),
                        withAlpha(suit.coreGlow, 28),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.25f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, bloomR, fillPaint)
                fillPaint.shader = null

                // Machined beveled outer bezel
                path.reset()
                path.moveTo(cx - 13.5f, cy - 8.5f)
                path.lineTo(cx + 13.5f, cy - 8.5f)
                path.lineTo(cx, cy + 13.5f)
                path.close()
                drawMetallicPlate(canvas, path, cx - 14f, cy - 9f, cx + 14f, cy + 14f, suit, usePrimary = false)

                // Dark recessed socket
                path.reset()
                path.moveTo(cx - 10.5f, cy - 6.5f)
                path.lineTo(cx + 10.5f, cy - 6.5f)
                path.lineTo(cx, cy + 10.5f)
                path.close()
                fillPaint.color = darken(suit.outlineColor, 0.7f)
                canvas.drawPath(path, fillPaint)

                // Inner glowing crystalline energy core
                path.reset()
                path.moveTo(cx - 8.4f, cy - 5.0f)
                path.lineTo(cx + 8.4f, cy - 5.0f)
                path.lineTo(cx, cy + 8.4f)
                path.close()
                fillPaint.shader = RadialGradient(
                    cx, cy - 0.5f, 10f,
                    intArrayOf(Color.WHITE, suit.coreWhite, suit.coreGlow),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(path, fillPaint)
                fillPaint.shader = null

                // Fine geometric filament lines inside reactor glass
                strokePaint.color = withAlpha(suit.coreGlow, 175)
                strokePaint.strokeWidth = 0.8f
                canvas.drawLine(cx, cy - 4.8f, cx, cy + 7.2f, strokePaint)
                canvas.drawLine(cx - 5f, cy - 0.5f, cx + 5f, cy - 0.5f, strokePaint)
            }
        }
    }

    private fun drawNeckAndHelmet(
        canvas: Canvas,
        suit: BuddySuit,
        breath: Float,
        pulse: Float,
        t: Float
    ) {
        val hy = -breath * 0.4f
        val hx = 89f

        // Dark hydraulic cervical struts & mechanical neck
        path.reset()
        path.moveTo(hx - 10f, 41f + hy)
        path.lineTo(hx + 10f, 41f + hy)
        path.lineTo(hx + 12f, 54f)
        path.lineTo(hx - 12f, 54f)
        path.close()
        fillPaint.shader = LinearGradient(
            hx - 12f, 41f, hx + 12f, 54f,
            intArrayOf(suit.underDark, suit.underMid, suit.underDark),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null

        // Hydraulic neck piston highlights
        strokePaint.color = withAlpha(suit.trimMid, 160)
        strokePaint.strokeWidth = 1.6f
        canvas.drawLine(hx - 6f, 43f + hy, hx - 7.5f, 52f, strokePaint)
        canvas.drawLine(hx + 6f, 43f + hy, hx + 7.5f, 52f, strokePaint)

        // Reactor glow bounce under chin
        fillPaint.shader = RadialGradient(
            hx, 49f + hy, 16f,
            intArrayOf(withAlpha(suit.coreGlow, (115 * pulse).toInt()), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(hx, 49f + hy, 16f, fillPaint)
        fillPaint.shader = null

        // Iron Thor classic winged helm side crests
        if (suit.hasLightning) {
            val drawWingCrest = { mirror: Float ->
                canvas.save()
                canvas.translate(hx + mirror * 13f, 26f + hy)
                canvas.scale(mirror, 1f)
                path.reset()
                path.moveTo(0f, 4f)
                path.lineTo(13f, -10f)
                path.lineTo(11f, -3f)
                path.lineTo(15f, -3f)
                path.lineTo(8f, 3f)
                path.lineTo(11f, 5f)
                path.lineTo(2f, 8f)
                path.close()
                drawMetallicPlate(canvas, path, 0f, -10f, 15f, 8f, suit, usePrimary = false)
                canvas.restore()
            }
            drawWingCrest(-1f)
            drawWingCrest(1f)
        }

        // Sculpted outer cranial helmet dome
        path.reset()
        path.moveTo(hx - 14.5f, 24f + hy)
        path.cubicTo(hx - 14.5f, 9f + hy, hx + 14.5f, 9f + hy, hx + 14.5f, 24f + hy)
        path.cubicTo(hx + 14.8f, 36f + hy, hx + 9.5f, 45f + hy, hx, 47f + hy)
        path.cubicTo(hx - 9.5f, 45f + hy, hx - 14.8f, 36f + hy, hx - 14.5f, 24f + hy)
        path.close()
        drawMetallicPlate(canvas, path, hx - 15f, 11f + hy, hx + 15f, 47f + hy, suit, usePrimary = true)

        // Side ear comms discs
        drawJointDisc(canvas, hx - 14f, 30f + hy, 3.6f, suit)
        drawJointDisc(canvas, hx + 14f, 30f + hy, 3.6f, suit)

        // Sculpted metallic faceplate (gold/trim mask)
        if (!suit.isSymbiote) {
            path.reset()
            path.moveTo(hx - 10.5f, 20f + hy)
            path.lineTo(hx - 4.5f, 16.5f + hy)
            path.lineTo(hx + 4.5f, 16.5f + hy)
            path.lineTo(hx + 10.5f, 20f + hy)
            path.lineTo(hx + 11.2f, 33f + hy)
            path.lineTo(hx + 6.8f, 42.5f + hy)
            path.lineTo(hx + 3.5f, 44.5f + hy)
            path.lineTo(hx - 3.5f, 44.5f + hy)
            path.lineTo(hx - 6.8f, 42.5f + hy)
            path.lineTo(hx - 11.2f, 33f + hy)
            path.close()
            drawMetallicPlate(canvas, path, hx - 11f, 16f + hy, hx + 11f, 45f + hy, suit, usePrimary = false)

            // Center brow notch groove
            path.reset()
            path.moveTo(hx - 3.2f, 16.5f + hy)
            path.lineTo(hx + 3.2f, 16.5f + hy)
            path.lineTo(hx + 1.8f, 23f + hy)
            path.lineTo(hx - 1.8f, 23f + hy)
            path.close()
            fillPaint.color = suit.primaryDark
            canvas.drawPath(path, fillPaint)

            // Cheekbone planes & articulated jaw slit
            strokePaint.color = withAlpha(suit.outlineColor, 205)
            strokePaint.strokeWidth = 1.1f
            canvas.drawLine(hx - 10.5f, 33f + hy, hx - 4.8f, 37.5f + hy, strokePaint)
            canvas.drawLine(hx + 10.5f, 33f + hy, hx + 4.8f, 37.5f + hy, strokePaint)
            // Stern mouth slit
            strokePaint.strokeWidth = 1.35f
            canvas.drawLine(hx - 5.2f, 39.2f + hy, hx + 5.2f, 39.2f + hy, strokePaint)
        } else {
            // Glossy symbiote helmet sheen highlights
            strokePaint.color = withAlpha(Color.rgb(198, 210, 236), 140)
            strokePaint.strokeWidth = 1.6f
            path.reset()
            path.moveTo(hx - 8f, 18f + hy)
            path.quadTo(hx - 1f, 13f + hy, hx + 7f, 17f + hy)
            canvas.drawPath(path, strokePaint)
        }

        // Optical lenses — glowing eyes with subtle bloom!
        if (suit.isSymbiote) {
            // Expressive jagged white symbiote eyes
            val drawSymEye = { mirror: Float ->
                path.reset()
                path.moveTo(hx + mirror * 2.4f, 31f + hy)
                path.quadTo(hx + mirror * 8f, 24f + hy, hx + mirror * 12.2f, 22f + hy)
                path.quadTo(hx + mirror * 10.5f, 32f + hy, hx + mirror * 2.4f, 31f + hy)
                path.close()
                fillPaint.color = Color.WHITE
                canvas.drawPath(path, fillPaint)
            }
            drawSymEye(-1f)
            drawSymEye(1f)
        } else {
            val drawEye = { mirror: Float ->
                val ex = hx + mirror * 5.6f
                val ey = 28.8f + hy
                // Soft colored bloom halo
                fillPaint.shader = RadialGradient(
                    ex, ey, 7.5f,
                    intArrayOf(
                        withAlpha(suit.eyeColor, (180 * pulse).toInt()),
                        withAlpha(suit.eyeColor, 40),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(ex, ey, 7.5f, fillPaint)
                fillPaint.shader = null

                // Recessed dark visor socket
                path.reset()
                path.moveTo(hx + mirror * 2.0f, ey - 0.6f)
                path.lineTo(hx + mirror * 9.8f, ey - 2.3f)
                path.lineTo(hx + mirror * 9.0f, ey + 1.4f)
                path.lineTo(hx + mirror * 2.4f, ey + 2.0f)
                path.close()
                fillPaint.color = suit.outlineColor
                canvas.drawPath(path, fillPaint)

                // Hot inner glowing lens
                path.reset()
                path.moveTo(hx + mirror * 2.4f, ey - 0.1f)
                path.lineTo(hx + mirror * 9.2f, ey - 1.5f)
                path.lineTo(hx + mirror * 8.6f, ey + 0.9f)
                path.lineTo(hx + mirror * 2.7f, ey + 1.4f)
                path.close()
                fillPaint.shader = LinearGradient(
                    ex, ey - 1.6f, ex, ey + 1.5f,
                    intArrayOf(Color.WHITE, suit.eyeColor),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(path, fillPaint)
                fillPaint.shader = null
            }
            drawEye(-1f)
            drawEye(1f)
        }

        // Subtle sweeping specular sheen across forehead dome
        path.reset()
        path.moveTo(hx - 10f, 16.5f + hy)
        path.quadTo(hx - 4f, 11.8f + hy, hx + 4f, 12.8f + hy)
        strokePaint.color = withAlpha(Color.WHITE, 110)
        strokePaint.strokeWidth = 1.6f
        canvas.drawPath(path, strokePaint)
    }

    private fun drawHoodedCowlAndClasps(canvas: Canvas, suit: BuddySuit, sway: Float) {
        val hi = if (suit.cloakHi != 0) suit.cloakHi else suit.primaryHi
        val mid = if (suit.cloakMid != 0) suit.cloakMid else suit.primaryMid
        val dark = if (suit.cloakDark != 0) suit.cloakDark else suit.primaryDark

        // Draped emerald hood enveloping helmet crown and framing faceplate
        path.reset()
        path.moveTo(68f, 48f)
        path.cubicTo(65f, 30f, 70f, 8f, 89f, 6f)
        path.cubicTo(108f, 8f, 113f, 30f, 110f, 48f)
        path.lineTo(103f, 45f)
        path.cubicTo(106f, 28f, 102f, 15f, 89f, 14f)
        path.cubicTo(76f, 15f, 72f, 28f, 75f, 45f)
        path.close()
        fillPaint.shader = LinearGradient(
            68f, 8f, 110f, 48f,
            intArrayOf(hi, mid, dark),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null
        strokePaint.color = withAlpha(darken(dark, 0.45f), 220)
        strokePaint.strokeWidth = 1.5f
        canvas.drawPath(path, strokePaint)

        // draped shoulder cowl mantle across collarbones
        path.reset()
        path.moveTo(46f, 66f)
        path.cubicTo(56f, 48f, 74f, 45f, 89f, 48f)
        path.cubicTo(104f, 45f, 122f, 48f, 132f, 66f)
        path.lineTo(116f, 68f)
        path.quadTo(89f, 56f, 62f, 68f)
        path.close()
        fillPaint.shader = LinearGradient(
            46f, 46f, 132f, 68f,
            intArrayOf(hi, mid, dark),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null

        // Ornate dual golden cloak clasps & draped connecting chain
        drawJointDisc(canvas, 68f, 57f, 4.6f, suit)
        drawJointDisc(canvas, 110f, 57f, 4.6f, suit)
        strokePaint.color = suit.trimHi
        strokePaint.strokeWidth = 1.5f
        path.reset()
        path.moveTo(72f, 58f)
        path.quadTo(89f, 64f + sway * 0.15f, 106f, 58f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawEmperorCrown(canvas: Canvas, suit: BuddySuit, cx: Float, baseY: Float, pulse: Float) {
        // Golden spiked royal crown forged cleanly atop the helmet
        path.reset()
        path.moveTo(cx - 13f, baseY + 3f)
        path.lineTo(cx - 16f, baseY - 10f)
        path.lineTo(cx - 7f, baseY - 2f)
        path.lineTo(cx, baseY - 16f)
        path.lineTo(cx + 7f, baseY - 2f)
        path.lineTo(cx + 16f, baseY - 10f)
        path.lineTo(cx + 13f, baseY + 3f)
        path.close()
        fillPaint.shader = LinearGradient(
            cx - 15f, baseY - 16f, cx + 15f, baseY + 3f,
            intArrayOf(Color.rgb(255, 246, 178), suit.primaryHi, suit.primaryDark),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null
        strokePaint.color = suit.outlineColor
        strokePaint.strokeWidth = 1.2f
        canvas.drawPath(path, strokePaint)

        // Glowing crimson royal gemstone center
        fillPaint.shader = RadialGradient(
            cx, baseY - 4f, 5f,
            intArrayOf(Color.WHITE, suit.trimHi, suit.trimMid, Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, baseY - 4f, 4.2f * pulse, fillPaint)
        fillPaint.shader = null
    }

    private fun drawCosmicStars(canvas: Canvas, t: Float) {
        val pts = arrayOf(
            floatArrayOf(72f, 66f, 0.2f), floatArrayOf(104f, 64f, 1.4f),
            floatArrayOf(82f, 88f, 2.3f), floatArrayOf(96f, 108f, 0.9f),
            floatArrayOf(70f, 154f, 1.9f), floatArrayOf(112f, 146f, 2.8f),
            floatArrayOf(74f, 206f, 0.5f), floatArrayOf(114f, 184f, 3.1f),
            floatArrayOf(40f, 92f, 1.2f), floatArrayOf(140f, 80f, 2.5f)
        )
        pts.forEach { (sx, sy, phase) ->
            val twinkle = (0.4f + 0.6f * absSin(t * 2.8f + phase))
            fillPaint.color = withAlpha(Color.WHITE, (235 * twinkle).toInt())
            canvas.drawCircle(sx, sy, 1.1f + twinkle * 0.9f, fillPaint)
        }
    }

    private fun drawLightningArcs(canvas: Canvas, suit: BuddySuit, t: Float) {
        val step = (t * 14f).toInt()
        strokePaint.color = withAlpha(suit.coreGlow, 210)
        strokePaint.strokeWidth = 2.0f
        drawBolt(canvas, 48f, 62f, 22f, 128f, step * 7)
        drawBolt(canvas, 128f, 62f, 156f, 76f, step * 11 + 3)
        drawBolt(canvas, 78f, 138f, 68f, 194f, step * 5 + 9)

        strokePaint.color = withAlpha(Color.WHITE, 235)
        strokePaint.strokeWidth = 0.8f
        drawBolt(canvas, 48f, 62f, 22f, 128f, step * 7)
        drawBolt(canvas, 128f, 62f, 156f, 76f, step * 11 + 3)
    }

    private fun drawBolt(canvas: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, seed: Int) {
        path.reset()
        path.moveTo(x0, y0)
        val segs = 5
        for (i in 1 until segs) {
            val f = i.toFloat() / segs
            val jitter = (((seed * 31 + i * 97) % 19) - 9) * 0.95f
            val bx = x0 + (x1 - x0) * f + jitter
            val by = y0 + (y1 - y0) * f + (((seed * 17 + i * 53) % 13) - 6) * 0.7f
            path.lineTo(bx, by)
        }
        path.lineTo(x1, y1)
        canvas.drawPath(path, strokePaint)
    }

    // =========================================================================
    // REALISTIC STUDIO INVENTOR COMPANION (180x260)
    // =========================================================================

    private fun drawRealisticInventor(
        canvas: Canvas,
        suit: BuddySuit,
        t: Float,
        waveBoost: Float
    ) {
        val breath = sin(t * 1.9f) * 1.1f
        val pulse = 0.88f + 0.12f * sin(t * 4.5f)
        val waveLift = waveBoost * 22f

        val skinHi = Color.rgb(246, 204, 174)
        val skinMid = Color.rgb(218, 166, 134)
        val skinDark = Color.rgb(166, 114, 86)
        val hairDark = Color.rgb(34, 24, 22)
        val hairMid = Color.rgb(66, 46, 38)
        val jacketHi = Color.rgb(74, 82, 98)
        val jacketMid = Color.rgb(38, 42, 54)
        val jacketDark = Color.rgb(18, 20, 28)
        val pantsHi = Color.rgb(64, 70, 82)
        val pantsDark = Color.rgb(24, 28, 36)

        // Tailored trousers — left and right legs
        path.reset()
        path.moveTo(74f, 132f)
        path.lineTo(89f, 132f)
        path.lineTo(86f, 232f)
        path.lineTo(71f, 232f)
        path.close()
        fillPaint.shader = LinearGradient(71f, 132f, 89f, 232f, intArrayOf(pantsHi, pantsDark), null, Shader.TileMode.CLAMP)
        canvas.drawPath(path, fillPaint)

        path.reset()
        path.moveTo(91f, 132f)
        path.lineTo(108f, 132f)
        path.lineTo(111f, 232f)
        path.lineTo(96f, 232f)
        path.close()
        fillPaint.shader = LinearGradient(91f, 132f, 111f, 232f, intArrayOf(pantsHi, pantsDark), null, Shader.TileMode.CLAMP)
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null

        // Modern dark sneakers with crisp white soles
        drawSneaker(canvas, 68f, 231f, 21f, 12f)
        drawSneaker(canvas, 94f, 231f, 22f, 12f)

        // Fitted tech jacket torso
        path.reset()
        path.moveTo(58f, 64f - breath * 0.4f)
        path.cubicTo(68f, 54f, 112f, 54f, 122f, 64f - breath * 0.4f)
        path.lineTo(113f, 134f)
        path.lineTo(67f, 134f)
        path.close()
        fillPaint.shader = LinearGradient(
            58f, 54f, 122f, 134f,
            intArrayOf(jacketHi, jacketMid, jacketDark),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null
        strokePaint.color = Color.rgb(16, 18, 24)
        strokePaint.strokeWidth = 1.4f
        canvas.drawPath(path, strokePaint)

        // Dark crew-neck undershirt V opening + subtle glowing mini-reactor under shirt
        path.reset()
        path.moveTo(78f, 58f)
        path.lineTo(102f, 58f)
        path.lineTo(94f, 94f)
        path.lineTo(86f, 94f)
        path.close()
        fillPaint.color = Color.rgb(18, 22, 32)
        canvas.drawPath(path, fillPaint)

        fillPaint.shader = RadialGradient(
            90f, 75f, 13f,
            intArrayOf(suit.coreWhite, withAlpha(suit.coreGlow, (190 * pulse).toInt()), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(90f, 75f, 13f, fillPaint)
        fillPaint.shader = null

        // Jacket metallic zipper seam & collar lapels
        strokePaint.color = Color.rgb(154, 162, 178)
        strokePaint.strokeWidth = 1.3f
        canvas.drawLine(86f, 94f, 86f, 132f, strokePaint)
        canvas.drawLine(94f, 94f, 94f, 132f, strokePaint)

        // Right arm (relaxed down)
        path.reset()
        path.moveTo(60f, 65f)
        path.lineTo(44f, 128f)
        path.lineTo(56f, 131f)
        path.lineTo(68f, 82f)
        path.close()
        fillPaint.shader = LinearGradient(44f, 65f, 68f, 130f, intArrayOf(jacketHi, jacketMid, jacketDark), null, Shader.TileMode.CLAMP)
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null
        // Hand
        fillPaint.shader = RadialGradient(48f, 136f, 8f, intArrayOf(skinHi, skinMid), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(48f, 136f, 7.5f, fillPaint)

        // Left arm (waves / adjusts hologram on tap)
        val wristX = 140f
        val wristY = 104f - waveLift
        path.reset()
        path.moveTo(118f, 65f)
        path.lineTo(wristX + 3f, wristY - 6f)
        path.lineTo(wristX - 6f, wristY + 7f)
        path.lineTo(112f, 84f)
        path.close()
        fillPaint.shader = LinearGradient(112f, 65f, wristX, wristY, intArrayOf(jacketHi, jacketMid, jacketDark), null, Shader.TileMode.CLAMP)
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null

        fillPaint.shader = RadialGradient(wristX + 2f, wristY - 2f, 8f, intArrayOf(skinHi, skinMid), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(wristX + 2f, wristY - 2f, 7.2f, fillPaint)
        fillPaint.shader = null

        // Small glowing holographic wrist ring projection when waving
        if (waveBoost > 0.08f) {
            fillPaint.shader = RadialGradient(
                wristX + 2f, wristY - 10f, 18f,
                intArrayOf(withAlpha(suit.coreGlow, (175 * waveBoost).toInt()), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(wristX + 2f, wristY - 10f, 18f, fillPaint)
            fillPaint.shader = null
        }

        // Neck & head
        fillPaint.shader = LinearGradient(82f, 44f, 98f, 60f, intArrayOf(skinDark, skinMid, skinDark), null, Shader.TileMode.CLAMP)
        canvas.drawRect(82f, 44f, 98f, 60f, fillPaint)

        // Sculpted oval face
        tempRect.set(73f, 14f, 107f, 52f)
        fillPaint.shader = RadialGradient(86f, 28f, 28f, intArrayOf(skinHi, skinMid, skinDark), null, Shader.TileMode.CLAMP)
        canvas.drawOval(tempRect, fillPaint)
        fillPaint.shader = null

        // Ears
        fillPaint.color = skinMid
        canvas.drawOval(69.5f, 29f, 75f, 38f, fillPaint)
        canvas.drawOval(105f, 29f, 110.5f, 38f, fillPaint)

        // Sleek sculpted dark hair with top wave highlight
        path.reset()
        path.moveTo(72f, 29f)
        path.cubicTo(68f, 14f, 80f, 4f, 95f, 6f)
        path.cubicTo(108f, 7f, 113f, 18f, 107f, 29f)
        path.cubicTo(103f, 18f, 92f, 16f, 76f, 22f)
        path.close()
        fillPaint.shader = LinearGradient(72f, 6f, 108f, 28f, intArrayOf(hairMid, hairDark), null, Shader.TileMode.CLAMP)
        canvas.drawPath(path, fillPaint)
        fillPaint.shader = null

        // Styled goatee & jawline beard
        path.reset()
        path.moveTo(81f, 41f)
        path.quadTo(90f, 38f, 99f, 41f)
        path.lineTo(97f, 48.5f)
        path.quadTo(90f, 53f, 83f, 48.5f)
        path.close()
        fillPaint.color = hairDark
        canvas.drawPath(path, fillPaint)

        // Warm subtle smile
        strokePaint.color = Color.rgb(186, 128, 106)
        strokePaint.strokeWidth = 1.2f
        path.reset()
        path.moveTo(85f, 44f)
        path.quadTo(90f, 46.2f, 95f, 44f)
        canvas.drawPath(path, strokePaint)

        // High-tech translucent AR smart glasses with glowing cyan rim
        tempRect.set(76f, 27.5f, 88.5f, 34f)
        fillPaint.color = withAlpha(Color.rgb(92, 212, 255), 88)
        canvas.drawRoundRect(tempRect, 2.2f, 2.2f, fillPaint)
        strokePaint.color = Color.rgb(208, 224, 240)
        strokePaint.strokeWidth = 1.2f
        canvas.drawRoundRect(tempRect, 2.2f, 2.2f, strokePaint)

        tempRect.set(91.5f, 27.5f, 104f, 34f)
        fillPaint.color = withAlpha(Color.rgb(92, 212, 255), 88)
        canvas.drawRoundRect(tempRect, 2.2f, 2.2f, fillPaint)
        canvas.drawRoundRect(tempRect, 2.2f, 2.2f, strokePaint)

        // Bridge bar
        canvas.drawLine(88.5f, 30.2f, 91.5f, 30.2f, strokePaint)
    }

    private fun drawSneaker(canvas: Canvas, x: Float, y: Float, w: Float, h: Float) {
        tempRect.set(x, y, x + w, y + h)
        fillPaint.shader = LinearGradient(x, y, x, y + h, intArrayOf(Color.rgb(54, 58, 70), Color.rgb(20, 22, 28)), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(tempRect, 4.5f, 4.5f, fillPaint)
        fillPaint.shader = null
        // Crisp bright sole
        fillPaint.color = Color.rgb(228, 232, 240)
        canvas.drawRoundRect(x + 1f, y + h - 3.2f, x + w - 1f, y + h, 1.5f, 1.5f, fillPaint)
    }

    // =========================================================================
    // SHARED PBR-STYLE METALLIC SHADING HELPERS
    // =========================================================================

    private fun drawMetallicPlate(
        canvas: Canvas,
        platePath: Path,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        suit: BuddySuit,
        usePrimary: Boolean
    ) {
        val hi = if (usePrimary) suit.primaryHi else suit.trimHi
        val mid = if (usePrimary) suit.primaryMid else suit.trimMid
        val dark = if (usePrimary) suit.primaryDark else suit.trimDark

        // 1. Directional key-light metallic gradient (upper-left key light -> core shadow -> soft bounce)
        val sheenBoost = if (suit.isNanotech) blend(hi, Color.WHITE, 0.34f) else hi
        fillPaint.shader = LinearGradient(
            x0, y0, x1, y1,
            intArrayOf(
                sheenBoost,
                mid,
                dark,
                blend(dark, suit.coreGlow, 0.14f)
            ),
            floatArrayOf(0f, 0.42f, 0.80f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(platePath, fillPaint)
        fillPaint.shader = null

        // 2. Soft glossy specular highlight spot in upper-left quadrant
        val sx = x0 + (x1 - x0) * 0.30f
        val sy = y0 + (y1 - y0) * 0.25f
        val sr = max(x1 - x0, y1 - y0) * 0.52f
        canvas.save()
        canvas.clipPath(platePath)
        fillPaint.shader = RadialGradient(
            sx, sy, sr,
            intArrayOf(
                withAlpha(Color.WHITE, if (suit.isNanotech || suit.isSymbiote) 115 else 72),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(sx, sy, sr, fillPaint)
        fillPaint.shader = null
        canvas.restore()

        // 3. Razor crisp outer comic/machined AO contour
        strokePaint.color = withAlpha(suit.outlineColor, 215)
        strokePaint.strokeWidth = 1.35f
        canvas.drawPath(platePath, strokePaint)
    }

    private fun drawJointDisc(canvas: Canvas, cx: Float, cy: Float, r: Float, suit: BuddySuit) {
        fillPaint.shader = RadialGradient(
            cx - r * 0.25f, cy - r * 0.25f, r * 1.15f,
            intArrayOf(suit.underMid, suit.underDark, darken(suit.outlineColor, 0.7f)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, fillPaint)
        fillPaint.shader = null
        strokePaint.color = withAlpha(suit.trimMid, 160)
        strokePaint.strokeWidth = max(0.8f, r * 0.14f)
        canvas.drawCircle(cx, cy, r * 0.62f, strokePaint)
        strokePaint.color = withAlpha(suit.outlineColor, 215)
        strokePaint.strokeWidth = 1.1f
        canvas.drawCircle(cx, cy, r, strokePaint)
    }

    private fun drawMetallicSeam(canvas: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, suit: BuddySuit) {
        strokePaint.color = withAlpha(suit.outlineColor, 200)
        strokePaint.strokeWidth = 1.4f
        canvas.drawLine(x0, y0, x1, y1, strokePaint)
        strokePaint.color = withAlpha(suit.trimHi, 150)
        strokePaint.strokeWidth = 0.8f
        canvas.drawLine(x0, y0 - 1.1f, x1, y1 - 1.1f, strokePaint)
    }

    private fun drawGroundShadow(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        suit: BuddySuit,
        t: Float
    ) {
        val pulse = 0.88f + 0.12f * sin(t * 4.5f)
        tempRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        fillPaint.shader = RadialGradient(
            cx, cy, rx,
            intArrayOf(
                withAlpha(suit.coreGlow, (82 * pulse).toInt()),
                withAlpha(Color.rgb(8, 12, 24), 115),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawOval(tempRect, fillPaint)
        fillPaint.shader = null
    }

    private fun drawCloseChip(canvas: Canvas, width: Float, height: Float) {
        val chipR = (width * 0.085f).coerceIn(14f, 26f)
        val cx = width - chipR - 6f
        val cy = chipR + 6f
        fillPaint.color = Color.argb(205, 16, 22, 34)
        canvas.drawCircle(cx, cy, chipR, fillPaint)
        strokePaint.color = Color.argb(185, 255, 255, 255)
        strokePaint.strokeWidth = 2f
        canvas.drawCircle(cx, cy, chipR, strokePaint)
        val d = chipR * 0.42f
        strokePaint.strokeWidth = 2.4f
        canvas.drawLine(cx - d, cy - d, cx + d, cy + d, strokePaint)
        canvas.drawLine(cx + d, cy - d, cx - d, cy + d, strokePaint)
    }

    // Color math utilities
    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )

    private fun blend(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) * (1f - k) + Color.red(b) * k).toInt().coerceIn(0, 255),
            (Color.green(a) * (1f - k) + Color.green(b) * k).toInt().coerceIn(0, 255),
            (Color.blue(a) * (1f - k) + Color.blue(b) * k).toInt().coerceIn(0, 255)
        )
    }

    private fun absSin(v: Float): Float {
        val s = sin(v)
        return if (s < 0f) -s else s
    }
}
