package com.example.buddy

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Realistic-proportion 8-bit comic pixel-art sprite engine (72x96 logical grid).
 *
 * Sculpted 8-head heroic anatomy (broad traps & lats, curved deltoids, tapered waist,
 * swept quad/calf S-curve legs, articulated forearm gauntlets, sleek pointed flight boots,
 * smaller heroic helmet) shaded with an authentic **8-bit 2x2 Bayer checkerboard dither**
 * and upper-left directional rim lighting so metallic armor reads as genuinely 3D while
 * keeping razor-sharp retro pixels (isFilterBitmap = false).
 *
 * Preserves all 18 suits and their unique extras (cloaks, hoods, crowns, halos, wings,
 * symbiote tendrils, skull emblem, minigun turret, furnace grate, lightning, spikes).
 */
class PixelArmorRenderer {

    private val spriteW = 72
    private val spriteH = 96

    // Material IDs for authentic directional 8-bit metallic shading pass
    private companion object {
        const val MAT_NONE = 0
        const val MAT_PRIMARY = 1
        const val MAT_TRIM = 2
        const val MAT_UNDER = 3
        const val MAT_CLOAK = 4
        const val MAT_RAW = 5 // Unshaded emissives, eyes, sparks, emblems
    }

    private val matBuffer = IntArray(spriteW * spriteH)
    private val pixelBuffer = IntArray(spriteW * spriteH)
    private val outlineBuffer = IntArray(spriteW * spriteH)
    private val bitmap: Bitmap = Bitmap.createBitmap(spriteW, spriteH, Bitmap.Config.ARGB_8888)

    private val pixelPaint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
        isDither = false
    }
    private val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val srcRect = Rect(0, 0, spriteW, spriteH)
    private val dstRect = RectF()

    // Classic 8-bit 2x2 ordered Bayer matrix (0..3)
    private val bayer2x2 = arrayOf(
        intArrayOf(0, 2),
        intArrayOf(3, 1)
    )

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
                val frameStep = (timeSec * 8f).toInt()
                val bobPx = sin(timeSec * 2.6f) * height * 0.018f
                if (showShadow) {
                    drawGroundShadow(canvas, width * 0.47f, height * 0.91f, width * 0.27f, height * 0.034f, suit)
                }
                renderArmorSprite(suit = suit, frameStep = frameStep, waveBoost = waveBoost)
                val targetW = width * 0.94f
                val targetH = targetW * (spriteH.toFloat() / spriteW.toFloat())
                val drawH = targetH.coerceAtMost(height * 0.90f)
                val drawW = drawH * (spriteW.toFloat() / spriteH.toFloat())
                val left = (width - drawW) * 0.5f
                val top = height * 0.89f - drawH + bobPx
                dstRect.set(left, top, left + drawW, top + drawH)
                drawAuraGlow(canvas, dstRect, suit, timeSec)
                canvas.drawBitmap(bitmap, srcRect, dstRect, pixelPaint)
            }

            BuddyStyle.INVENTOR -> {
                val frameStep = (timeSec * 6f).toInt()
                val bobPx = sin(timeSec * 2.3f) * height * 0.014f
                if (showShadow) {
                    drawGroundShadow(canvas, width * 0.50f, height * 0.91f, width * 0.22f, height * 0.030f, suit)
                }
                renderInventorSprite(suit = suit, frameStep = frameStep)
                val targetW = width * 0.90f
                val targetH = targetW * (spriteH.toFloat() / spriteW.toFloat())
                val drawH = targetH.coerceAtMost(height * 0.88f)
                val drawW = drawH * (spriteW.toFloat() / spriteH.toFloat())
                val left = (width - drawW) * 0.5f
                val top = height * 0.89f - drawH + bobPx
                dstRect.set(left, top, left + drawW, top + drawH)
                canvas.drawBitmap(bitmap, srcRect, dstRect, pixelPaint)
            }

            BuddyStyle.DUO -> {
                val frameStep = (timeSec * 8f).toInt()
                val bobA = sin(timeSec * 2.6f) * height * 0.016f
                val bobB = sin(timeSec * 2.3f + 1.3f) * height * 0.013f
                if (showShadow) {
                    drawGroundShadow(canvas, width * 0.30f, height * 0.91f, width * 0.19f, height * 0.028f, suit)
                    drawGroundShadow(canvas, width * 0.72f, height * 0.91f, width * 0.16f, height * 0.026f, suit)
                }
                val eachH = (height * 0.80f).coerceAtMost(width * 0.58f * (spriteH.toFloat() / spriteW.toFloat()))
                val eachW = eachH * (spriteW.toFloat() / spriteH.toFloat())

                renderArmorSprite(suit = suit, frameStep = frameStep, waveBoost = waveBoost)
                dstRect.set(
                    width * 0.30f - eachW * 0.5f,
                    height * 0.89f - eachH + bobA,
                    width * 0.30f + eachW * 0.5f,
                    height * 0.89f + bobA
                )
                drawAuraGlow(canvas, dstRect, suit, timeSec)
                canvas.drawBitmap(bitmap, srcRect, dstRect, pixelPaint)

                renderInventorSprite(suit = suit, frameStep = frameStep)
                dstRect.set(
                    width * 0.72f - eachW * 0.5f,
                    height * 0.89f - eachH + bobB,
                    width * 0.72f + eachW * 0.5f,
                    height * 0.89f + bobB
                )
                canvas.drawBitmap(bitmap, srcRect, dstRect, pixelPaint)
            }
        }

        if (showCloseChip) {
            val r = (width.coerceAtMost(height) * 0.082f).coerceIn(12f, 20f)
            val cx = width - r - 6f
            val cy = r + 6f
            fxPaint.color = Color.argb(215, 12, 16, 26)
            canvas.drawCircle(cx, cy, r, fxPaint)
            strokePaint.color = Color.argb(225, 255, 86, 108)
            strokePaint.strokeWidth = 2.6f
            canvas.drawCircle(cx, cy, r, strokePaint)
            val d = r * 0.40f
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 2.4f
            canvas.drawLine(cx - d, cy - d, cx + d, cy + d, strokePaint)
            canvas.drawLine(cx + d, cy - d, cx - d, cy + d, strokePaint)
        }
    }

    private fun drawGroundShadow(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        suit: BuddySuit
    ) {
        fxPaint.color = when {
            suit.isSymbiote -> Color.argb(135, 0, 0, 0)
            suit.isCosmic -> Color.argb(105, 18, 12, 52)
            suit.hasHoodedCloak -> Color.argb(108, 10, 28, 16)
            suit.isEmperor -> Color.argb(105, 36, 14, 22)
            else -> Color.argb(95, 20, 28, 48)
        }
        dstRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        canvas.drawOval(dstRect, fxPaint)
        val gc = suit.coreGlow
        fxPaint.color = Color.argb(52, Color.red(gc), Color.green(gc), Color.blue(gc))
        dstRect.set(cx - rx * 0.56f, cy - ry * 0.55f, cx + rx * 0.56f, cy + ry * 0.55f)
        canvas.drawOval(dstRect, fxPaint)
    }

    private fun drawAuraGlow(canvas: Canvas, rect: RectF, suit: BuddySuit, timeSec: Float) {
        val pulse = 0.78f + 0.22f * sin(timeSec * 4.8f)
        val px = rect.width() / spriteW
        val py = rect.height() / spriteH
        val gc = suit.coreGlow

        if (suit.isCosmic) {
            fxPaint.color = Color.argb(46, 146, 118, 255)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 20f * py, rect.width() * 0.34f * pulse, fxPaint)
            fxPaint.color = Color.argb(36, 255, 232, 148)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 14f * py, rect.width() * 0.24f * pulse, fxPaint)
        } else if (suit.hasLightning) {
            fxPaint.color = Color.argb(44, 116, 228, 255)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 26f * py, rect.width() * 0.30f * pulse, fxPaint)
        } else if (suit.isEmperor) {
            fxPaint.color = Color.argb(38, 255, 198, 78)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 18f * py, rect.width() * 0.26f * pulse, fxPaint)
        }

        // Chest core glow
        fxPaint.color = Color.argb(if (suit.isSymbiote) 42 else 62, Color.red(gc), Color.green(gc), Color.blue(gc))
        canvas.drawCircle(rect.left + 32f * px, rect.top + 29f * py, rect.width() * 0.16f * pulse, fxPaint)

        // Extended right palm repulsor glow
        fxPaint.color = Color.argb(58, Color.red(gc), Color.green(gc), Color.blue(gc))
        canvas.drawCircle(rect.left + 62f * px, rect.top + 27.5f * py, rect.width() * 0.13f * pulse, fxPaint)
    }

    // ---- Low-level pixel raster & material-buffer helpers ----

    private fun clearBuffers() {
        matBuffer.fill(MAT_NONE)
        pixelBuffer.fill(Color.TRANSPARENT)
    }

    private fun setMat(x: Int, y: Int, mat: Int, color: Int) {
        if (x in 0 until spriteW && y in 0 until spriteH) {
            val idx = y * spriteW + x
            matBuffer[idx] = mat
            pixelBuffer[idx] = color
        }
    }

    private fun px(x: Int, y: Int, color: Int) {
        setMat(x, y, MAT_RAW, color)
    }

    private fun mRect(x0: Int, y0: Int, x1: Int, y1: Int, mat: Int, color: Int) {
        for (y in y0..y1) {
            for (x in x0..x1) setMat(x, y, mat, color)
        }
    }

    private fun mOval(cx: Float, cy: Float, rx: Float, ry: Float, mat: Int, color: Int) {
        val x0 = (cx - rx - 1).toInt()
        val x1 = (cx + rx + 1).toInt()
        val y0 = (cy - ry - 1).toInt()
        val y1 = (cy + ry + 1).toInt()
        for (y in y0..y1) {
            for (x in x0..x1) {
                val nx = (x - cx) / rx
                val ny = (y - cy) / ry
                if (nx * nx + ny * ny <= 1f) setMat(x, y, mat, color)
            }
        }
    }

    private fun mLine(x0: Int, y0: Int, x1: Int, y1: Int, thickness: Float, mat: Int, color: Int) {
        val steps = maxOf(abs(x1 - x0), abs(y1 - y0)).coerceAtLeast(1)
        val r = thickness * 0.5f
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val fx = x0 + (x1 - x0) * t
            val fy = y0 + (y1 - y0) * t
            val ix0 = (fx - r).toInt()
            val ix1 = (fx + r).roundToInt()
            val iy0 = (fy - r).toInt()
            val iy1 = (fy + r).roundToInt()
            for (y in iy0..iy1) {
                for (x in ix0..ix1) {
                    val dx = x - fx
                    val dy = y - fy
                    if (dx * dx + dy * dy <= r * r + 0.18f) setMat(x, y, mat, color)
                }
            }
        }
    }

    private fun line(x0: Int, y0: Int, x1: Int, y1: Int, thickness: Float, color: Int) =
        mLine(x0, y0, x1, y1, thickness, MAT_RAW, color)

    private fun rect(x0: Int, y0: Int, x1: Int, y1: Int, color: Int) =
        mRect(x0, y0, x1, y1, MAT_RAW, color)

    private fun oval(cx: Float, cy: Float, rx: Float, ry: Float, color: Int) =
        mOval(cx, cy, rx, ry, MAT_RAW, color)

    private fun mPolyQuad(
        x0: Int, y0: Int,
        x1: Int, y1: Int,
        x2: Int, y2: Int,
        x3: Int, y3: Int,
        mat: Int,
        color: Int
    ) {
        val minX = minOf(x0, x1, x2, x3)
        val maxX = maxOf(x0, x1, x2, x3)
        val minY = minOf(y0, y1, y2, y3)
        val maxY = maxOf(y0, y1, y2, y3)
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                if (pointInTri(x, y, x0, y0, x1, y1, x2, y2) ||
                    pointInTri(x, y, x0, y0, x2, y2, x3, y3)
                ) {
                    setMat(x, y, mat, color)
                }
            }
        }
    }

    private fun pointInTri(
        px: Int, py: Int,
        ax: Int, ay: Int,
        bx: Int, by: Int,
        cx: Int, cy: Int
    ): Boolean {
        val d1 = (px - bx) * (ay - by) - (ax - bx) * (py - by)
        val d2 = (px - cx) * (by - cy) - (bx - cx) * (py - cy)
        val d3 = (px - ax) * (cy - ay) - (cx - ax) * (py - ay)
        val hasNeg = (d1 < 0) || (d2 < 0) || (d3 < 0)
        val hasPos = (d1 > 0) || (d2 > 0) || (d3 > 0)
        return !(hasNeg && hasPos)
    }

    /**
     * Draws an anatomically tapered muscular limb along a quadratic Bezier curve,
     * with a natural muscle bulge controlled by [bulgeFactor] at [bulgeT].
     */
    private fun mCurvedLimb(
        x0: Float, y0: Float,
        cx: Float, cy: Float,
        x1: Float, y1: Float,
        rStart: Float, rEnd: Float,
        bulgeFactor: Float,
        mat: Int,
        color: Int
    ) {
        val steps = 28
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val omt = 1f - t
            val fx = omt * omt * x0 + 2f * omt * t * cx + t * t * x1
            val fy = omt * omt * y0 + 2f * omt * t * cy + t * t * y1
            val bulge = sin(t * Math.PI).toFloat() * bulgeFactor
            val r = rStart + (rEnd - rStart) * t + bulge
            mOval(fx, fy, r, r, mat, color)
        }
    }

    private fun blend(a: Int, b: Int, ratio: Float): Int {
        val r = (Color.red(a) * (1f - ratio) + Color.red(b) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(a) * (1f - ratio) + Color.green(b) * ratio).toInt().coerceIn(0, 255)
        val bl = (Color.blue(a) * (1f - ratio) + Color.blue(b) * ratio).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, bl)
    }

    /**
     * Authentic 8-bit ordered 2x2 Bayer checkerboard shading pass:
     * Computes pseudo-3D light from upper-left based on local neighbor occupancy,
     * giving every muscle curve, thigh, calf, bicep, chest plate, and helmet real
     * metallic depth while preserving crunchy retro 8-bit pixel dithering!
     */
    private fun apply8BitShadingPass(suit: BuddySuit) {
        val pSpec = blend(suit.primaryHi, Color.WHITE, 0.45f)
        val tSpec = blend(suit.trimHi, Color.WHITE, 0.45f)
        val cHi = if (suit.cloakHi != 0) suit.cloakHi else suit.trimHi
        val cMid = if (suit.cloakMid != 0) suit.cloakMid else suit.trimMid
        val cDark = if (suit.cloakDark != 0) suit.cloakDark else suit.trimDark

        // Copy raw material occupancy so we measure edge distance without mutation artifacts
        val occ = matBuffer.copyOf()

        for (y in 1 until spriteH - 1) {
            for (x in 1 until spriteW - 1) {
                val idx = y * spriteW + x
                val mat = occ[idx]
                if (mat == MAT_NONE || mat == MAT_RAW) continue

                // Measure local exposure to upper-left light vs lower-right self-shadow
                var nx = 0f
                var ny = 0f
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        if (dx == 0 && dy == 0) continue
                        val sx = x + dx
                        val sy = y + dy
                        val empty = sx !in 0 until spriteW || sy !in 0 until spriteH || occ[sy * spriteW + sx] == MAT_NONE
                        if (empty) {
                            nx += dx
                            ny += dy
                        }
                    }
                }
                val mag = kotlin.math.sqrt(nx * nx + ny * ny)
                val lx = -0.68f
                val ly = -0.73f
                // Light score in [-1, 1]; slightly biased positive on curved surfaces
                val dot = if (mag > 0.01f) ((nx / mag) * lx + (ny / mag) * ly) else -0.05f
                val nearEdgeTopLeft =
                    occ[(y - 1) * spriteW + x] == MAT_NONE ||
                        occ[y * spriteW + (x - 1)] == MAT_NONE ||
                        occ[(y - 1) * spriteW + (x - 1)] == MAT_NONE
                val nearEdgeBotRight =
                    occ[(y + 1) * spriteW + x] == MAT_NONE ||
                        occ[y * spriteW + (x + 1)] == MAT_NONE

                val threshold = bayer2x2[y and 1][x and 1] / 4f // 0.0, 0.25, 0.5, 0.75

                pixelBuffer[idx] = when (mat) {
                    MAT_PRIMARY -> when {
                        nearEdgeTopLeft && dot > 0.52f -> pSpec
                        dot > 0.30f + threshold * 0.28f -> suit.primaryHi
                        nearEdgeBotRight && dot < -0.35f -> suit.primaryDark
                        dot < -0.18f - threshold * 0.28f -> suit.primaryDark
                        else -> suit.primaryMid
                    }
                    MAT_TRIM -> when {
                        nearEdgeTopLeft && dot > 0.55f -> tSpec
                        dot > 0.25f + threshold * 0.26f -> suit.trimHi
                        dot < -0.22f - threshold * 0.26f -> suit.trimDark
                        else -> suit.trimMid
                    }
                    MAT_UNDER -> when {
                        dot > 0.32f + threshold * 0.25f -> suit.underMid
                        else -> suit.underDark
                    }
                    MAT_CLOAK -> when {
                        dot > 0.22f + threshold * 0.30f -> cHi
                        dot < -0.20f - threshold * 0.30f -> cDark
                        else -> cMid
                    }
                    else -> pixelBuffer[idx]
                }
            }
        }
    }

    private fun applyOutlineAndFlush(outlineColor: Int) {
        outlineBuffer.fill(Color.TRANSPARENT)
        for (y in 0 until spriteH) {
            for (x in 0 until spriteW) {
                val idx = y * spriteW + x
                val c = pixelBuffer[idx]
                if (c != Color.TRANSPARENT) {
                    outlineBuffer[idx] = c
                } else {
                    val hasNeighbor =
                        (x > 0 && pixelBuffer[idx - 1] != Color.TRANSPARENT) ||
                        (x < spriteW - 1 && pixelBuffer[idx + 1] != Color.TRANSPARENT) ||
                        (y > 0 && pixelBuffer[idx - spriteW] != Color.TRANSPARENT) ||
                        (y < spriteH - 1 && pixelBuffer[idx + spriteW] != Color.TRANSPARENT)
                    if (hasNeighbor) outlineBuffer[idx] = outlineColor
                }
            }
        }
        bitmap.setPixels(outlineBuffer, 0, spriteW, 0, 0, spriteW, spriteH)
    }

    private fun renderArmorSprite(suit: BuddySuit, frameStep: Int, waveBoost: Float) {
        clearBuffers()

        val pD = suit.primaryDark
        val pM = suit.primaryMid
        val pH = suit.primaryHi
        val tD = suit.trimDark
        val tM = suit.trimMid
        val tH = suit.trimHi
        val uD = suit.underDark
        val uM = suit.underMid
        val cw = suit.coreWhite
        val cg = suit.coreGlow
        val flicker = frameStep % 2
        val altWave = if (waveBoost > 0.1f) -3 else 0
        val cDark = if (suit.cloakDark != 0) suit.cloakDark else tD
        val cMid = if (suit.cloakMid != 0) suit.cloakMid else tM
        val cHi = if (suit.cloakHi != 0) suit.cloakHi else tH

        // ---- LAYER 1: Back Cloaks, Minigun, Wings, Tendrils & Halos ----
        if (suit.hasCape || suit.hasHoodedCloak) {
            val sway = if (flicker == 0) 0 else 2
            val startY = if (suit.hasHoodedCloak) 14 else 21
            for (y in startY..76) {
                val t = (y - startY) / (76f - startY)
                val leftEdge = (21 - t * 14 + sin(t * 4.4f + sway * 0.45f) * 2.2f).roundToInt()
                val rightEdge = (39 + t * 5 + sin(t * 3.5f) * 1.4f).roundToInt()
                for (x in leftEdge..rightEdge) {
                    setMat(x, y, MAT_CLOAK, cMid)
                }
            }
        }

        if (suit.hasShoulderCannon) {
            mLine(20, 21, 14, 13, 3.6f, MAT_UNDER, uD)
            mLine(13, 13, 7, 9, 4.0f, MAT_UNDER, Color.rgb(34, 38, 46))
        }

        if (suit.isNanotech) {
            mLine(23, 23, 11, 12, 2.2f, MAT_PRIMARY, pM)
            mLine(39, 22, 50, 11, 2.2f, MAT_PRIMARY, pM)
        }

        if (suit.isSymbiote) {
            val s = if (flicker == 0) 0 else 2
            mCurvedLimb(20f, 24f, 12f, 14f - s, 5f, 20f + s, 2.4f, 0.8f, 0.4f, MAT_PRIMARY, pD)
            mCurvedLimb(39f, 23f, 46f, 11f + s, 53f, 16f, 2.2f, 0.7f, 0.4f, MAT_PRIMARY, pD)
            mCurvedLimb(24f, 51f, 18f, 58f, 13f, 65f + s, 2.0f, 0.6f, 0.3f, MAT_PRIMARY, pD)
            mCurvedLimb(37f, 49f, 43f, 56f, 48f, 62f - s, 1.8f, 0.6f, 0.3f, MAT_PRIMARY, pD)
        }

        // ---- LAYER 2: Realistic 8-Head Athletic Body Anatomy (Material Buffer) ----

        // 2A. Extended Left Leg (viewer left — sweeping quad, patella, curved gastrocnemius calf, slender ankle & pointed flight boot)
        mCurvedLimb(26.5f, 46f, 23.5f, 55f, 23f, 64f, 4.8f, 3.2f, 1.2f, MAT_PRIMARY, pM) // Athletic quad
        mLine(29, 50, 26, 60, 2.0f, MAT_TRIM, tM) // Inner thigh armor plate
        mOval(22.8f, 64.2f, 3.1f, 3.0f, MAT_TRIM, tM) // Knee patella
        mCurvedLimb(22.6f, 66f, 25.0f, 73f, 23.5f, 82f, 3.0f, 1.9f, 1.4f, MAT_PRIMARY, pM) // Realistic calf S-curve
        mRect(21, 80, 26, 82, MAT_UNDER, uD) // Ankle flex cuff
        mPolyQuad(21, 82, 26, 82, 25, 89, 22, 88, MAT_PRIMARY, pM) // Sleek downward flight boot
        mRect(23, 86, 25, 88, MAT_TRIM, tM)

        // 2B. Bent Right Leg (viewer right — realistic raised knee, muscular quad, tucked calf & angled boot sole)
        mCurvedLimb(35.0f, 46f, 41.5f, 49.5f, 44.5f, 54.5f, 4.6f, 3.1f, 1.2f, MAT_PRIMARY, pM) // Raised quad
        mLine(36, 49, 41, 53, 1.9f, MAT_TRIM, tM)
        mOval(44.5f, 54.8f, 3.0f, 2.9f, MAT_TRIM, tM) // Knee cap
        mCurvedLimb(43.8f, 57f, 43.2f, 63f, 39.2f, 67.5f, 2.8f, 1.9f, 1.0f, MAT_PRIMARY, pM) // Tucked calf
        mPolyQuad(38, 66, 43, 66, 44, 70, 39, 69, MAT_PRIMARY, pM) // Angled hovering boot
        mRect(40, 68, 43, 69, MAT_TRIM, tM)

        // 2C. Viewer-Left Arm (sculpted deltoid, bicep, elbow, tapered forearm gauntlet, gripping fist)
        mOval(19.6f, 26.2f, 4.6f, 4.2f, MAT_PRIMARY, pM) // Layered shoulder pauldron
        if (suit.hasSpikedPauldrons) {
            mPolyQuad(14, 24, 17, 17, 20, 22, 16, 26, MAT_TRIM, tM)
        }
        mCurvedLimb(17.8f, 29f, 15.6f, 35f, 13.8f, 40.5f, 3.4f, 2.5f, 0.8f, MAT_TRIM, tM) // Bicep
        mOval(13.6f, 41.0f, 2.5f, 2.3f, MAT_UNDER, uD) // Elbow hinge
        mCurvedLimb(13.2f, 42f, 10.6f, 47f, 9.6f, 53.0f, 2.9f, 2.0f, 0.8f, MAT_PRIMARY, pM) // Muscular forearm
        mOval(9.6f, 54.8f, 3.0f, 3.0f, MAT_PRIMARY, pM) // Clenched heroic fist

        // 2D. Sculpted V-Taper Heroic Torso (wide lats, narrow athletic waist, obliques & hips)
        mPolyQuad(22, 35, 40, 35, 36, 48, 25, 48, MAT_UNDER, uD) // Narrow tapered waist/core
        mRect(26, 36, 36, 43, MAT_PRIMARY, pM) // Rib/ab armor plate
        // Sculpted athletic belt & hip pelvis
        mPolyQuad(24, 43, 38, 43, 36, 48, 25, 48, MAT_TRIM, tM)
        mPolyQuad(29, 44, 34, 44, 32, 51, 30, 51, MAT_PRIMARY, pM) // Pelvic guard
        mPolyQuad(23, 43, 27, 43, 26, 48, 23, 47, MAT_PRIMARY, pM) // Left hip plate
        mPolyQuad(35, 43, 39, 43, 39, 47, 36, 48, MAT_PRIMARY, pM) // Right hip plate

        // Broad sculpted chest / pecs / traps sloping smoothly to neck
        mPolyQuad(19, 22, 43, 22, 38, 36, 24, 36, MAT_PRIMARY, pM)
        mPolyQuad(24, 19, 38, 19, 42, 23, 20, 23, MAT_PRIMARY, pM) // Trapezius slope!

        // 2E. Viewer-Right Arm Extended Forward (deltoid, bicep, elbow, flared gauntlet, splayed fingers!)
        val handY = 27 + altWave
        mOval(42.0f, 25.0f, 4.4f, 3.9f, MAT_PRIMARY, pM)
        if (suit.hasSpikedPauldrons) {
            mPolyQuad(44, 22, 49, 17, 48, 24, 44, 25, MAT_TRIM, tM)
        }
        mCurvedLimb(44.5f, 25.5f, 49.0f, 26.8f, 52.5f, 28.0f + altWave, 3.2f, 2.4f, 0.7f, MAT_TRIM, tM)
        mOval(52.8f, 28.0f + altWave, 2.2f, 2.1f, MAT_UNDER, uD)
        mCurvedLimb(53.5f, 28.0f + altWave, 57.5f, 27.6f + altWave, 60.5f, handY.toFloat(), 2.8f, 2.2f, 0.7f, MAT_PRIMARY, pM)
        // Sculpted open palm & realistic splayed fingers
        mOval(62.2f, handY.toFloat(), 2.6f, 3.0f, MAT_PRIMARY, pM)
        mLine(61, handY - 3, 61, handY - 6, 1.3f, MAT_PRIMARY, pM) // Thumb
        mLine(64, handY - 2, 67, handY - 4, 1.1f, MAT_PRIMARY, pM) // Index
        mLine(64, handY, 68, handY, 1.1f, MAT_PRIMARY, pM)         // Middle
        mLine(64, handY + 2, 67, handY + 3, 1.1f, MAT_PRIMARY, pM) // Ring
        mLine(63, handY + 3, 65, handY + 5, 1.0f, MAT_PRIMARY, pM) // Pinky

        // 2F. Sleek Heroic Neck & Smaller Realistic 8-Head Helmet (+ Optional Hood)
        mRect(29, 17, 34, 22, MAT_UNDER, uD)
        if (suit.hasHoodedCloak) {
            mOval(31.5f, 12.2f, 7.6f, 8.2f, MAT_CLOAK, cMid)
            mOval(32.0f, 13.0f, 4.9f, 5.6f, MAT_UNDER, uD)
        }
        mOval(31.5f, 12.6f, 4.9f, 5.7f, MAT_PRIMARY, pM) // Sleek 8-head realistic helmet
        if (!suit.hasHoodedCloak) {
            mRect(26, 12, 27, 15, MAT_TRIM, tM) // Ear actuator pod
        }
        if (suit.hasLightning) {
            // Iconic winged Iron Thor helm crests
            mPolyQuad(26, 11, 21, 5, 24, 5, 28, 10, MAT_RAW, Color.rgb(236, 242, 252))
            mPolyQuad(36, 11, 41, 5, 39, 5, 34, 10, MAT_RAW, Color.rgb(236, 242, 252))
        }

        // ---- LAYER 3: Run Authentic 8-Bit 2x2 Bayer Dither & Directional Rim-Light Pass! ----
        apply8BitShadingPass(suit)

        // ---- LAYER 4: Crisp Unshaded Pixel Panel Seams, Cores, Emblems, Eyes & FX ----

        // Boot thruster plasma jets
        if (flicker == 0) {
            rect(23, 89, 25, 91, cg); px(24, 92, cw); px(24, 93, cg)
            rect(40, 70, 42, 72, cg); px(41, 73, cw); px(41, 74, cg)
        } else {
            rect(23, 89, 25, 90, cw); px(24, 91, cg); px(24, 92, cg)
            rect(40, 70, 42, 71, cw); px(41, 72, cg)
        }

        // Fine 1-pixel anatomical armor panel seams (makes limbs read like real segmented plating!)
        line(24, 50, 22, 61, 0.8f, uD)
        line(36, 48, 41, 52, 0.8f, uD)
        line(23, 70, 24, 78, 0.8f, uD)
        line(11, 45, 10, 51, 0.8f, uD)
        // Ab segmentation lines
        for (ay in listOf(38, 40, 42)) {
            line(27, ay, 35, ay, 0.8f, uD)
        }
        line(31, 36, 31, 43, 0.8f, uD)
        // Pectoral & rib trim lines
        if (!suit.isSymbiote && !suit.hasSkullEmblem) {
            line(23, 31, 28, 35, 1.0f, tM)
            line(40, 31, 35, 35, 1.0f, tM)
        }
        // Forearm & rib glowing power vents
        px(11, 47, cg); px(56, handY + 2, cg)
        px(24, 34, cg); px(38, 34, cg)

        // Minigun barrel metallic highlights & muzzle flash
        if (suit.hasShoulderCannon) {
            line(12, 12, 6, 8, 1.1f, Color.rgb(168, 178, 192))
            line(13, 14, 7, 10, 1.1f, Color.rgb(122, 132, 148))
            if (flicker == 0) px(5, 7, Color.rgb(255, 228, 128))
        }

        // Cosmic God halo ring & twinkling armor star specks
        if (suit.isCosmic) {
            val haloCx = 31.5f
            val haloCy = 13.5f
            val haloR = 13.8f
            for (deg in 0 until 360 step 4) {
                val rad = Math.toRadians(deg.toDouble())
                val hx = (haloCx + cos(rad) * haloR).roundToInt()
                val hy = (haloCy + sin(rad) * (haloR * 0.90f)).roundToInt()
                val col = when {
                    (deg + frameStep * 15) % 48 < 10 -> cw
                    deg % 24 < 12 -> tH
                    else -> tM
                }
                px(hx, hy, col)
                if (deg % 36 == 0) {
                    val sx = (haloCx + cos(rad) * (haloR + 2.4f)).roundToInt()
                    val sy = (haloCy + sin(rad) * ((haloR + 2.4f) * 0.90f)).roundToInt()
                    px(sx, sy, if (flicker == 0) tH else cw)
                }
            }
            val stA = if (flicker == 0) cw else cg
            val stB = if (flicker == 0) tH else cw
            px(25, 26, stA); px(38, 25, stB); px(27, 33, stB)
            px(35, 34, stA); px(24, 53, stA); px(23, 73, stB)
            px(41, 51, stA); px(18, 26, stB)
        }

        // Nanotech glowing energy veins (Mark L / 2099 / Superior)
        if (suit.isNanotech) {
            val vein = blend(cg, cw, 0.42f)
            px(23, 27, vein); px(25, 29, vein); px(26, 32, vein)
            px(39, 27, vein); px(37, 29, vein); px(36, 32, vein)
            px(28, 39, vein); px(34, 39, vein)
            px(25, 55, vein); px(23, 59, vein); px(40, 51, vein)
            px(22, 72, vein); px(22, 76, vein)
            px(12, 13, cg); px(16, 17, cg); px(49, 12, cg); px(45, 16, cg)
        }

        // Hooded cloak gold clasp chain (Doom / Infamous)
        if (suit.hasHoodedCloak) {
            oval(24f, 24f, 1.8f, 1.8f, tM); px(24, 23, tH)
            oval(39f, 24f, 1.8f, 1.8f, tM); px(39, 23, tH)
            line(26, 24, 37, 24, 0.9f, tD)
        }

        // Chest core / emblem
        when {
            suit.hasSkullEmblem -> {
                oval(31.5f, 28.2f, 4.8f, 4.0f, tH)
                rect(28, 31, 35, 34, tM)
                rect(28, 27, 30, 29, pD); rect(33, 27, 35, 29, pD)
                px(31, 30, pD); px(32, 30, pD)
                px(29, 33, pD); px(31, 33, pD); px(33, 33, pD); px(35, 33, pD)
                px(29, 32, tH); px(32, 32, tH); px(34, 32, tH)
            }
            suit.isSymbiote -> {
                oval(31.5f, 28.6f, 2.8f, 3.0f, tH)
                px(31, 28, cw); px(32, 28, cw)
                line(29, 27, 20, 23, 1.3f, tH); line(20, 23, 18, 27, 1.1f, tM)
                line(29, 29, 24, 34, 1.1f, tH); px(23, 36, tD); px(26, 39, tM)
                line(34, 27, 43, 23, 1.3f, tH); line(43, 23, 45, 27, 1.1f, tM)
                line(34, 29, 39, 34, 1.1f, tH); px(40, 36, tD); px(37, 39, tM)
            }
            suit.hasHeavyVents -> {
                rect(26, 25, 37, 32, uD)
                rect(27, 26, 36, 31, tD)
                rect(28, 27, 35, 30, cg)
                line(29, 27, 29, 30, 0.9f, uD)
                line(34, 27, 34, 30, 0.9f, uD)
                oval(31.5f, 28.5f, 1.7f, 1.5f, cw)
            }
            suit.isEmperor -> {
                oval(31.5f, 28.5f, 5.2f, 4.2f, tD)
                oval(31.5f, 28.5f, 3.7f, 3.2f, pH)
                px(31, 25, cw); px(31, 31, cw)
                px(28, 28, cg); px(35, 28, cg)
                oval(31.5f, 28.5f, 2.0f, 2.0f, cg)
                px(31, 28, cw)
            }
            suit.isCosmic -> {
                oval(31.5f, 28.5f, 5.2f, 4.2f, tD)
                line(27, 28, 36, 28, 1.3f, tH)
                line(31, 24, 31, 33, 1.3f, tH)
                oval(31.5f, 28.5f, 3.0f, 2.8f, cg)
                oval(31.5f, 28.5f, 1.6f, 1.6f, cw)
            }
            else -> {
                // Iconic prominent gold-beveled glowing cyan triangular reactor
                mPolyQuad(24, 24, 39, 24, 33, 34, 30, 34, MAT_RAW, tD)
                line(25, 25, 38, 25, 2.0f, tH)
                line(25, 25, 31, 33, 2.0f, tM)
                line(38, 25, 31, 33, 2.0f, tM)
                line(27, 26, 36, 26, 1.7f, cg)
                line(27, 26, 31, 32, 1.5f, cg)
                line(36, 26, 31, 32, 1.5f, cg)
                oval(31.5f, 28.0f, 1.9f, 1.5f, cw)
                px(28, 26, cw); px(35, 26, cw)
            }
        }

        // Palm repulsor energy & sparks
        oval(62.2f, handY.toFloat(), 1.5f, 1.7f, cg)
        px(62, handY, cw)
        if (flicker == 0) {
            px(69, handY - 3, cg); px(69, handY + 3, cw); px(70, handY, cg)
        } else {
            px(70, handY - 1, cw); px(68, handY + 4, cg); px(68, handY - 4, cg)
        }

        // Animated Iron Thor lightning arcs
        if (suit.hasLightning) {
            val lCol = if (flicker == 0) cw else cg
            line(14, 22, 10, 15, 0.9f, cg); line(10, 15, 13, 10, 0.9f, lCol)
            line(63, handY - 5, 68, handY - 9, 0.9f, lCol); px(69, handY - 11, cg)
            line(7, 50, 4, 44, 0.9f, cg); px(3, 42, lCol)
        }

        // Helmet faceplate mask & glowing eyes
        when {
            suit.isSymbiote -> {
                line(28, 7, 26, 4, 1.4f, pM); px(25, 3, pD)
                line(35, 7, 37, 4, 1.4f, pM); px(38, 3, pD)
                line(29, 12, 31, 13, 1.2f, suit.eyeColor); px(28, 11, cw)
                line(33, 13, 35, 12, 1.2f, suit.eyeColor); px(36, 11, cw)
                line(30, 16, 34, 16, 0.9f, tM)
            }
            suit.isEmperor -> {
                // Floating sovereign golden crown above helmet
                line(27, 6, 36, 6, 1.3f, pM)
                line(27, 6, 26, 2, 1.2f, pH); px(26, 1, cw)
                line(31, 5, 31, 1, 1.3f, pH); px(31, 1, cw)
                line(36, 6, 37, 2, 1.2f, pH); px(37, 1, cw)
                oval(32.2f, 13.0f, 3.4f, 4.1f, pM)
                rect(29, 11, 31, 12, uD); rect(33, 11, 35, 12, uD)
                px(29, 11, suit.eyeColor); px(30, 11, cw)
                px(33, 11, cw); px(34, 11, suit.eyeColor)
                line(30, 15, 34, 15, 0.9f, tD)
            }
            suit.hasHoodedCloak -> {
                oval(32.0f, 13.0f, 3.3f, 4.0f, pH)
                rect(29, 11, 31, 12, uD); rect(33, 11, 35, 12, uD)
                px(29, 11, suit.eyeColor); px(30, 11, cw)
                px(33, 11, cw); px(34, 11, suit.eyeColor)
                line(30, 15, 34, 15, 1.0f, pD)
                px(31, 16, uD); px(33, 16, uD)
            }
            else -> {
                oval(32.6f, 13.0f, 3.4f, 4.2f, tM)
                line(31, 9, 34, 9, 1.0f, tH)
                rect(29, 11, 31, 12, uD); rect(33, 11, 35, 12, uD)
                px(29, 11, suit.eyeColor); px(30, 11, cw)
                px(33, 11, cw); px(34, 11, suit.eyeColor)
                line(30, 15, 34, 15, 0.9f, pD)
                px(29, 16, tD); px(34, 16, tH)
            }
        }

        // ---- LAYER 5: Crisp 1-Pixel Comic Silhouette Outline ----
        applyOutlineAndFlush(suit.outlineColor)
    }

    /**
     * Matching 72x96 realistic 8-bit Inventor buddy using matching proportions & Bayer shading.
     */
    private fun renderInventorSprite(suit: BuddySuit, frameStep: Int) {
        clearBuffers()

        val skinH = Color.rgb(246, 204, 174)
        val skinM = Color.rgb(218, 168, 134)
        val skinD = Color.rgb(172, 122, 92)
        val hair = Color.rgb(42, 30, 26)
        val hairH = Color.rgb(78, 56, 46)
        val jacketH = Color.rgb(74, 84, 112)
        val jacketM = Color.rgb(38, 46, 64)
        val jacketD = Color.rgb(20, 24, 36)
        val shirt = Color.rgb(16, 20, 28)
        val pants = Color.rgb(32, 38, 54)
        val shoe = Color.rgb(232, 238, 248)
        val accent = suit.coreGlow
        val cw = suit.coreWhite
        val orbOff = if (frameStep % 2 == 0) 0 else -1

        // Realistic tailored legs
        mCurvedLimb(30f, 50f, 29f, 66f, 28f, 82f, 4.0f, 2.5f, 0.5f, MAT_RAW, pants)
        mCurvedLimb(40f, 50f, 41f, 66f, 42f, 82f, 4.0f, 2.5f, 0.5f, MAT_RAW, pants)
        rect(24, 82, 31, 86, shoe); rect(24, 86, 31, 88, accent)
        rect(39, 82, 46, 86, shoe); rect(39, 86, 46, 88, accent)

        // Arms
        mCurvedLimb(24f, 28f, 21f, 40f, 19f, 52f, 3.2f, 2.2f, 0.4f, MAT_RAW, jacketM)
        oval(19.0f, 54.0f, 2.4f, 2.5f, skinM)

        mCurvedLimb(46f, 28f, 52f, 35f, 57f, 28f, 3.2f, 2.2f, 0.4f, MAT_RAW, jacketM)
        oval(57.5f, 26.0f, 2.3f, 2.4f, skinM)
        oval(57.5f, 17.5f + orbOff, 3.8f, 3.8f, accent)
        oval(57.5f, 17.5f + orbOff, 1.8f, 1.8f, cw)

        // Jacket & shirt
        mPolyQuad(25, 25, 45, 25, 42, 52, 28, 52, MAT_RAW, shirt)
        mPolyQuad(23, 25, 31, 25, 30, 53, 24, 53, MAT_RAW, jacketM)
        mPolyQuad(39, 25, 47, 25, 46, 53, 40, 53, MAT_RAW, jacketM)
        rect(23, 25, 25, 51, jacketH)
        rect(45, 25, 47, 52, jacketD)
        line(31, 26, 31, 52, 1.1f, accent)
        line(39, 26, 39, 52, 1.1f, accent)
        oval(35.0f, 35.0f, 2.7f, 2.7f, accent)
        oval(35.0f, 35.0f, 1.3f, 1.3f, cw)

        // Sleek 8-head realistic head & hair
        rect(32, 19, 38, 25, skinD)
        oval(35.0f, 14.0f, 5.8f, 6.6f, skinM)
        px(31, 10, skinH); px(32, 10, skinH)
        oval(35.0f, 8.2f, 6.2f, 3.6f, hair)
        rect(29, 9, 31, 14, hair); rect(39, 9, 41, 13, hair)
        line(31, 6, 36, 6, 1.0f, hairH)
        rect(30, 12, 34, 15, accent); px(31, 12, cw)
        rect(36, 12, 40, 15, accent); px(37, 12, cw)
        rect(34, 13, 36, 14, jacketD)
        rect(33, 18, 37, 20, hair)
        px(34, 17, Color.rgb(255, 232, 224)); px(35, 17, Color.rgb(255, 232, 224))

        applyOutlineAndFlush(Color.rgb(18, 14, 22))
    }
}
