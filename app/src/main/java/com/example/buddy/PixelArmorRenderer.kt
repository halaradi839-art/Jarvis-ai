package com.example.buddy

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Crisp retro pixel-art sprite renderer inspired by dynamic floating heroic armor sprites.
 * Renders onto a low-res logical pixel grid (48x64) with an automatic 4-neighbor dark outline
 * pass, then blits using nearest-neighbor scaling (isFilterBitmap = false) so every pixel
 * stays razor-sharp in the floating overlay, lockscreen view, Settings preview, and Suit Menu.
 */
class PixelArmorRenderer {

    private val spriteW = 48
    private val spriteH = 64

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
                val bobPx = (sin(timeSec * 2.8f) * height * 0.022f)
                if (showShadow) {
                    drawPixelShadow(canvas, width * 0.48f, height * 0.90f, width * 0.30f, height * 0.038f, suit)
                }
                renderArmorSprite(suit = suit, frameStep = frameStep, waveBoost = waveBoost)
                val targetW = width * 0.92f
                val targetH = targetW * (spriteH.toFloat() / spriteW.toFloat())
                val drawH = targetH.coerceAtMost(height * 0.88f)
                val drawW = drawH * (spriteW.toFloat() / spriteH.toFloat())
                val left = (width - drawW) * 0.5f
                val top = height * 0.88f - drawH + bobPx
                dstRect.set(left, top, left + drawW, top + drawH)
                drawAuraGlow(canvas, dstRect, suit, timeSec)
                canvas.drawBitmap(bitmap, srcRect, dstRect, pixelPaint)
            }

            BuddyStyle.INVENTOR -> {
                val frameStep = (timeSec * 6f).toInt()
                val bobPx = (sin(timeSec * 2.4f) * height * 0.016f)
                if (showShadow) {
                    drawPixelShadow(canvas, width * 0.50f, height * 0.90f, width * 0.25f, height * 0.034f, suit)
                }
                renderInventorSprite(suit = suit, frameStep = frameStep)
                val targetW = width * 0.88f
                val targetH = targetW * (spriteH.toFloat() / spriteW.toFloat())
                val drawH = targetH.coerceAtMost(height * 0.86f)
                val drawW = drawH * (spriteW.toFloat() / spriteH.toFloat())
                val left = (width - drawW) * 0.5f
                val top = height * 0.88f - drawH + bobPx
                dstRect.set(left, top, left + drawW, top + drawH)
                canvas.drawBitmap(bitmap, srcRect, dstRect, pixelPaint)
            }

            BuddyStyle.DUO -> {
                val frameStep = (timeSec * 8f).toInt()
                val bobA = sin(timeSec * 2.8f) * height * 0.020f
                val bobB = sin(timeSec * 2.4f + 1.4f) * height * 0.015f
                if (showShadow) {
                    drawPixelShadow(canvas, width * 0.30f, height * 0.90f, width * 0.20f, height * 0.030f, suit)
                    drawPixelShadow(canvas, width * 0.72f, height * 0.90f, width * 0.17f, height * 0.028f, suit)
                }
                val eachH = (height * 0.78f).coerceAtMost(width * 0.56f * (spriteH.toFloat() / spriteW.toFloat()))
                val eachW = eachH * (spriteW.toFloat() / spriteH.toFloat())

                renderArmorSprite(suit = suit, frameStep = frameStep, waveBoost = waveBoost)
                dstRect.set(
                    width * 0.30f - eachW * 0.5f,
                    height * 0.88f - eachH + bobA,
                    width * 0.30f + eachW * 0.5f,
                    height * 0.88f + bobA
                )
                drawAuraGlow(canvas, dstRect, suit, timeSec)
                canvas.drawBitmap(bitmap, srcRect, dstRect, pixelPaint)

                renderInventorSprite(suit = suit, frameStep = frameStep)
                dstRect.set(
                    width * 0.72f - eachW * 0.5f,
                    height * 0.88f - eachH + bobB,
                    width * 0.72f + eachW * 0.5f,
                    height * 0.88f + bobB
                )
                canvas.drawBitmap(bitmap, srcRect, dstRect, pixelPaint)
            }
        }

        if (showCloseChip) {
            val r = (width.coerceAtMost(height) * 0.085f).coerceIn(12f, 20f)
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

    private fun drawPixelShadow(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        suit: BuddySuit
    ) {
        fxPaint.color = if (suit.isSymbiote) Color.argb(120, 0, 0, 0) else Color.argb(95, 20, 28, 48)
        dstRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        canvas.drawOval(dstRect, fxPaint)
        fxPaint.color = if (suit.isSymbiote) Color.argb(70, 210, 216, 240) else Color.argb(45, Color.red(suit.coreGlow), Color.green(suit.coreGlow), Color.blue(suit.coreGlow))
        dstRect.set(cx - rx * 0.55f, cy - ry * 0.55f, cx + rx * 0.55f, cy + ry * 0.55f)
        canvas.drawOval(dstRect, fxPaint)
    }

    private fun drawAuraGlow(canvas: Canvas, rect: RectF, suit: BuddySuit, timeSec: Float) {
        val pulse = 0.72f + 0.28f * sin(timeSec * 5f)
        val px = rect.width() / spriteW
        val py = rect.height() / spriteH

        // Chest core subtle bloom
        val coreX = rect.left + 21.5f * px
        val coreY = rect.top + 21.5f * py
        val cR = rect.width() * 0.20f * pulse
        val gc = suit.coreGlow
        fxPaint.color = Color.argb((if (suit.isSymbiote) 42 else 56), Color.red(gc), Color.green(gc), Color.blue(gc))
        canvas.drawCircle(coreX, coreY, cR, fxPaint)

        // Extended right palm repulsor bloom
        val palmX = rect.left + 39.5f * px
        val palmY = rect.top + 21.5f * py
        fxPaint.color = Color.argb(52, Color.red(gc), Color.green(gc), Color.blue(gc))
        canvas.drawCircle(palmX, palmY, rect.width() * 0.14f * pulse, fxPaint)
    }

    // ---- Low-level pixel raster primitives ----

    private fun clearGrid() {
        pixelBuffer.fill(Color.TRANSPARENT)
    }

    private fun px(x: Int, y: Int, color: Int) {
        if (x in 0 until spriteW && y in 0 until spriteH) {
            pixelBuffer[y * spriteW + x] = color
        }
    }

    private fun rect(x0: Int, y0: Int, x1: Int, y1: Int, color: Int) {
        for (y in y0..y1) {
            for (x in x0..x1) px(x, y, color)
        }
    }

    private fun line(x0: Int, y0: Int, x1: Int, y1: Int, thickness: Float, color: Int) {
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
                    if (dx * dx + dy * dy <= r * r + 0.15f) {
                        px(x, y, color)
                    }
                }
            }
        }
    }

    private fun oval(cx: Float, cy: Float, rx: Float, ry: Float, color: Int) {
        val x0 = (cx - rx - 1).toInt()
        val x1 = (cx + rx + 1).toInt()
        val y0 = (cy - ry - 1).toInt()
        val y1 = (cy + ry + 1).toInt()
        for (y in y0..y1) {
            for (x in x0..x1) {
                val nx = (x - cx) / rx
                val ny = (y - cy) / ry
                if (nx * nx + ny * ny <= 1f) {
                    px(x, y, color)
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
                    if (hasNeighbor) {
                        outlineBuffer[idx] = outlineColor
                    }
                }
            }
        }
        bitmap.setPixels(outlineBuffer, 0, spriteW, 0, 0, spriteW, spriteH)
    }

    /**
     * Sculpted dynamic mid-air pixel-art armored hero sprite:
     * - Left leg extended downward in graceful flight hover
     * - Right leg bent upward heroically at the knee
     * - Left arm down in armored power fist
     * - Right arm extended out with glowing palm repulsor
     * - King in Black adds jagged bone-white dragon/crest emblem, crown ridges & floating tendrils!
     */
    private fun renderArmorSprite(suit: BuddySuit, frameStep: Int, waveBoost: Float) {
        clearGrid()

        val pH = suit.primaryHi
        val pM = suit.primaryMid
        val pD = suit.primaryDark
        val tH = suit.trimHi
        val tM = suit.trimMid
        val tD = suit.trimDark
        val uD = suit.underDark
        val uM = suit.underMid
        val cw = suit.coreWhite
        val cg = suit.coreGlow
        val flicker = frameStep % 2
        val altWave = if (waveBoost > 0.1f) -2 else 0

        // Symbiote floating shadow tendrils behind back for King in Black
        if (suit.isSymbiote) {
            val s = if (flicker == 0) 0 else 1
            // Left curling tendril
            line(14, 18, 8, 12 - s, 2.2f, pD)
            line(8, 12 - s, 5, 16 + s, 1.8f, pM)
            px(4, 18 + s, pD)
            // Right curling tendril
            line(26, 17, 32, 9 + s, 2.0f, pD)
            line(32, 9 + s, 35, 12, 1.5f, tM)
            // Lower waist trailing wisps
            line(17, 34, 12, 41 + s, 1.8f, pD)
            line(25, 34, 29, 43 - s, 1.6f, pD)
        }

        // ---- 1. Boot Hover Plasma Jets ----
        if (flicker == 0) {
            px(16, 59, cg); px(17, 60, cw); px(16, 61, cg)
            px(27, 46, cg); px(28, 47, cw); px(27, 48, cg)
        } else {
            px(16, 59, cw); px(17, 59, cg); px(16, 60, cg)
            px(27, 46, cw); px(28, 47, cg)
        }

        // ---- 2. Extended Left Leg (viewer left, pointing down) ----
        // Thigh
        line(18, 34, 15, 43, 6.2f, pD)
        line(17, 34, 15, 42, 4.8f, pM)
        line(16, 35, 15, 40, 2.4f, pH)
        // Gold/trim thigh seam
        line(19, 36, 18, 40, 2.0f, tM)
        px(19, 35, tH)
        // Knee guard
        oval(15.5f, 43.5f, 2.8f, 2.6f, uD)
        oval(15.5f, 43.0f, 2.0f, 1.8f, tM)
        px(15, 42, tH)
        // Shin greave (slightly arched forward)
        line(15, 45, 16, 54, 5.4f, pD)
        line(15, 45, 16, 53, 4.0f, pM)
        line(14, 46, 15, 51, 2.0f, pH)
        // Calf vent dark detail
        px(18, 48, uD); px(18, 49, uD)
        // Boot foot pointed down
        line(16, 54, 17, 58, 4.4f, pD)
        line(16, 54, 17, 57, 3.2f, pM)
        px(15, 55, pH); px(17, 57, tM); px(16, 58, uD)

        // ---- 3. Bent Right Leg (viewer right, knee raised heroically) ----
        // Upper thigh angled right-up
        line(23, 33, 28, 37, 6.0f, pD)
        line(23, 32, 27, 36, 4.6f, pM)
        line(24, 31, 27, 34, 2.4f, pH)
        // Outer hip trim
        px(24, 32, tM); px(25, 33, tH)
        // Raised knee
        oval(29.0f, 37.5f, 2.8f, 2.6f, pD)
        oval(29.0f, 37.0f, 2.0f, 1.8f, tM)
        px(29, 36, tH)
        // Shin tucked down-back
        line(29, 39, 26, 44, 4.8f, pD)
        line(28, 39, 26, 43, 3.4f, pM)
        line(28, 40, 27, 42, 1.5f, pH)
        // Boot tucked back
        line(26, 44, 28, 45, 3.8f, pD)
        px(26, 44, pM); px(27, 45, tD); px(25, 45, uD)

        // ---- 4. Viewer-Left Arm (relaxed power fist down) ----
        // Shoulder pauldron
        oval(13.5f, 19.5f, 4.0f, 3.8f, pD)
        oval(13.2f, 19.0f, 3.0f, 2.8f, pM)
        px(12, 17, pH); px(13, 17, pH); px(11, 18, pH)
        px(15, 20, tM); px(14, 21, tH)
        // Bicep / trim band
        line(12, 22, 10, 28, 4.8f, uD)
        line(11, 23, 10, 27, 3.4f, tM)
        px(11, 23, tH)
        // Forearm gauntlet angled down-left
        line(10, 28, 8, 35, 4.8f, pD)
        line(10, 28, 8, 34, 3.6f, pM)
        line(9, 29, 8, 33, 1.8f, pH)
        px(9, 31, cg) // Wrist power pip
        // Clenched armored fist
        oval(8.2f, 36.2f, 2.6f, 2.4f, pD)
        oval(8.0f, 35.8f, 1.8f, 1.6f, pM)
        px(7, 35, pH); px(9, 37, uD); px(8, 37, tD)

        // ---- 5. Pelvis / Waist / Segmented Ab Armor ----
        rect(16, 29, 24, 34, uD)
        line(17, 31, 24, 31, 2.0f, uM)
        // Center groin plate
        line(19, 31, 21, 35, 3.4f, pM)
        px(20, 31, pH); px(20, 34, pD)
        // Hip plates & glowing waist side ribs
        rect(16, 29, 17, 31, pM)
        rect(23, 29, 24, 31, pM)
        px(17, 30, tM); px(23, 30, tM)
        // Subtle cyan side vents on torso
        px(16, 25, cg); px(25, 25, cg)

        // ---- 6. Broad Heroic Torso & Chest Plate ----
        // Outer chest silhouette
        line(14, 18, 28, 18, 5.2f, pD)
        line(15, 20, 26, 20, 6.2f, pM)
        line(16, 24, 24, 24, 5.8f, pM)
        rect(17, 25, 23, 29, uD)
        // Sculpted crimson/obsidian abs
        rect(18, 25, 22, 26, pM)
        rect(18, 28, 22, 29, pD)
        px(19, 25, pH); px(21, 25, pH)

        // Shoulder collar armor
        line(15, 16, 26, 16, 3.0f, pD)
        line(16, 16, 25, 16, 2.0f, pM)
        px(16, 15, tH); px(25, 15, tH)

        // Left & right pectoral armor plates
        oval(17.5f, 20.0f, 3.4f, 2.8f, pM)
        oval(24.0f, 20.0f, 3.6f, 2.8f, pM)
        px(15, 18, pH); px(16, 18, pH); px(22, 18, pH); px(23, 18, pH); px(24, 18, pH)
        // Gold/trim chest bezel lines
        if (!suit.isSymbiote) {
            line(15, 22, 18, 24, 1.4f, tM)
            line(26, 22, 23, 24, 1.4f, tM)
            px(16, 19, tH); px(25, 19, tH)
        }

        // ---- 7. Chest Emblem: Arc Triangle OR King in Black Dragon/Crest ----
        if (suit.isSymbiote) {
            // Iconic stark bone-white jagged symbiote crest wrapping chest & shoulders!
            // Center diamond body
            px(21, 20, tH); px(21, 21, tH); px(22, 21, tH); px(21, 22, tH); px(20, 21, tH)
            px(21, 23, tM); px(21, 24, tM)
            // Left sweeping jagged wing
            line(20, 21, 15, 18, 1.2f, tH)
            line(15, 18, 14, 21, 1.0f, tM)
            px(17, 23, tH); px(18, 24, tM); px(16, 25, tD)
            // Right sweeping jagged wing
            line(22, 21, 27, 18, 1.2f, tH)
            line(27, 18, 28, 21, 1.0f, tM)
            px(24, 23, tH); px(23, 24, tM); px(25, 25, tD)
            // Lower spiked symbiote legs down ribs
            px(19, 26, tM); px(23, 26, tM)
            px(18, 28, tD); px(24, 28, tD)
            // Center faint white glow core pixel
            px(21, 21, cw)
        } else {
            // Crisp glowing triangular chest core framed in gold/trim
            oval(21.2f, 20.6f, 4.0f, 3.3f, tD)
            line(18, 19, 24, 19, 1.6f, tH)
            line(18, 19, 21, 24, 1.6f, tM)
            line(24, 19, 21, 24, 1.6f, tM)
            // Bright cyan inner triangle
            line(19, 20, 23, 20, 1.4f, cg)
            px(20, 21, cg); px(21, 21, cw); px(22, 21, cg)
            px(21, 22, cg)
            px(21, 20, cw)
        }

        // ---- 8. Viewer-Right Arm Extended Outward with Glowing Palm Repulsor ----
        // Shoulder pauldron
        oval(27.5f, 18.8f, 3.8f, 3.4f, pD)
        oval(27.2f, 18.3f, 2.8f, 2.4f, pM)
        px(26, 17, pH); px(28, 17, pH)
        px(29, 19, tM)
        // Upper arm extended straight right
        line(29, 19, 34, 21 + altWave, 4.4f, uD)
        line(30, 19, 33, 20 + altWave, 3.0f, tM)
        px(31, 19, tH)
        // Forearm gauntlet thrust forward
        line(34, 21 + altWave, 39, 20 + altWave, 4.4f, pD)
        line(34, 21 + altWave, 38, 20 + altWave, 3.2f, pM)
        px(35, 19 + altWave, pH); px(37, 19 + altWave, pH)
        px(36, 22 + altWave, cg) // Forearm energy band
        // Open heroic palm facing outward with fingers splayed!
        val handY = 20 + altWave
        oval(40.2f, handY.toFloat(), 2.4f, 2.6f, pM)
        px(40, handY - 3, pH) // Thumb up
        px(42, handY - 2, pD); px(43, handY - 1, pD) // Upper fingers
        px(43, handY, pM); px(43, handY + 1, pD) // Mid/lower fingers
        px(41, handY + 3, pD)
        // Glowing palm repulsor energy core + spark pixel
        px(40, handY, cw); px(41, handY, cg); px(40, handY + 1, cg)
        if (flicker == 0) {
            px(44, handY - 2, cg); px(44, handY + 2, cw)
        } else {
            px(45, handY, cw); px(43, handY - 3, cg)
        }

        // ---- 9. Neck & Sculpted 3/4 Helmet ----
        rect(19, 14, 23, 16, uD)
        // Helmet outer shell
        oval(21.2f, 10.5f, 4.8f, 5.2f, pD)
        oval(21.0f, 10.2f, 4.0f, 4.6f, pM)
        // Helmet crown highlight
        px(19, 6, pH); px(20, 6, pH); px(21, 6, pH); px(22, 6, pH)
        px(18, 7, pH); px(19, 7, pH)
        // Ear mechanical pod
        rect(16, 10, 17, 12, tM)
        px(16, 10, tH)

        if (suit.isSymbiote) {
            // Fierce dark symbiote crown horns / ridges
            px(18, 5, pM); px(17, 4, pD)
            px(24, 5, pM); px(25, 4, pD)
            px(21, 5, tM)
            // Dramatic white-silver swept symbiote eyes
            line(19, 9, 21, 10, 1.0f, suit.eyeColor)
            px(18, 8, suit.eyeColor)
            line(23, 10, 25, 9, 1.0f, suit.eyeColor)
            px(25, 8, suit.eyeColor)
            // Sharp jagged silver grin / jaw crest
            px(21, 13, tD); px(22, 13, tM); px(23, 13, tD)
        } else {
            // Classic sharp gold/trim faceplate mask
            oval(22.2f, 11.0f, 3.0f, 3.6f, tM)
            px(22, 8, tH); px(23, 8, tH); px(24, 9, tH)
            px(21, 13, tD); px(22, 13, tM); px(23, 13, tM)
            // Dark recessed visor slit frame
            rect(20, 9, 21, 10, uD)
            rect(23, 9, 24, 10, uD)
            // Glowing fierce eye slits
            px(20, 10, suit.eyeColor); px(21, 10, cw)
            px(23, 10, cw); px(24, 10, suit.eyeColor)
            // Mouth grille slit
            px(21, 12, pD); px(22, 12, pD); px(23, 12, pD)
            // Jawline accent shadow
            px(19, 13, pD); px(20, 14, tD)
        }

        applyOutlineAndFlush(suit.outlineColor)
    }

    /**
     * Matching crisp 48x64 pixel-art Inventor buddy with smart glasses,
     * dark futuristic tech jacket, glowing chest pin, sneakers & floating holo orb.
     */
    private fun renderInventorSprite(suit: BuddySuit, frameStep: Int) {
        clearGrid()

        val skinH = Color.rgb(242, 198, 166)
        val skinM = Color.rgb(218, 168, 134)
        val skinD = Color.rgb(176, 128, 98)
        val hair = Color.rgb(42, 30, 26)
        val hairH = Color.rgb(74, 54, 44)
        val jacketH = Color.rgb(66, 76, 98)
        val jacketM = Color.rgb(38, 44, 60)
        val jacketD = Color.rgb(22, 26, 36)
        val shirt = Color.rgb(18, 22, 30)
        val pants = Color.rgb(32, 38, 52)
        val pantsD = Color.rgb(18, 22, 32)
        val shoe = Color.rgb(226, 232, 242)
        val accent = suit.coreGlow
        val cw = suit.coreWhite
        val orbOff = if (frameStep % 2 == 0) 0 else -1

        // Legs
        line(20, 35, 19, 53, 5.2f, pantsD)
        line(20, 35, 19, 52, 3.8f, pants)
        line(27, 35, 28, 53, 5.2f, pantsD)
        line(27, 35, 28, 52, 3.8f, pants)
        // Sneakers with glowing sole matching current suit!
        rect(16, 53, 21, 56, shoe)
        rect(16, 56, 21, 57, accent)
        rect(26, 53, 31, 56, shoe)
        rect(26, 56, 31, 57, accent)

        // Left arm relaxed
        line(16, 21, 13, 35, 4.4f, jacketD)
        line(16, 21, 13, 34, 3.2f, jacketM)
        oval(12.5f, 36.2f, 2.0f, 2.0f, skinM)

        // Right arm raised holding floating pixel holo orb!
        line(31, 21, 36, 26, 4.4f, jacketD)
        line(31, 21, 35, 25, 3.2f, jacketM)
        line(36, 26, 38, 21, 3.8f, jacketM)
        oval(38.5f, 19.5f, 2.0f, 2.0f, skinM)
        // Floating mini holo orb
        oval(38.5f, 13f + orbOff, 3.0f, 3.0f, accent)
        px(38, 12 + orbOff, cw); px(39, 13 + orbOff, cw)

        // Jacket torso & dark shirt
        rect(17, 19, 30, 36, shirt)
        rect(16, 19, 21, 37, jacketM)
        rect(26, 19, 31, 37, jacketM)
        rect(16, 19, 17, 36, jacketH)
        rect(29, 19, 31, 36, jacketD)
        // Glowing seam lines
        line(21, 20, 21, 36, 1.0f, accent)
        line(26, 20, 26, 36, 1.0f, accent)
        // Small shirt core badge
        oval(23.5f, 25f, 2.2f, 2.2f, accent)
        px(23, 25, cw); px(24, 25, cw)

        // Neck & head
        rect(22, 16, 25, 19, skinD)
        oval(23.5f, 11.5f, 5.4f, 5.8f, skinM)
        px(20, 9, skinH); px(21, 9, skinH)
        // Swept hair
        oval(23.5f, 6.8f, 5.8f, 3.2f, hair)
        rect(18, 7, 20, 11, hair)
        rect(27, 7, 29, 10, hair)
        px(21, 5, hairH); px(22, 5, hairH); px(24, 5, hairH)
        // Smart glasses tinted with suit accent
        rect(19, 10, 22, 12, accent)
        rect(25, 10, 28, 12, accent)
        px(20, 10, cw); px(26, 10, cw)
        px(23, 10, jacketD); px(24, 10, jacketD)
        // Goatee & confident smirk
        rect(22, 15, 25, 16, hair)
        px(22, 14, skinD); px(23, 14, skinD); px(24, 14, Color.rgb(255, 232, 224)); px(25, 14, skinD)

        applyOutlineAndFlush(Color.rgb(18, 14, 22))
    }
}
