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
 * High-detail 72x96 hi-bit pixel-art sprite renderer with realistic heroic anatomy,
 * multi-step metallic specular shading, crisp automatic 4-neighbor comic outlines,
 * and nearest-neighbor scaling (isFilterBitmap = false) so every pixel stays razor-sharp.
 *
 * Special suit overlays rendered directly in pixel art:
 * - King in Black: obsidian symbiote dragon crest, dark crown horns & animated shadow tendrils
 * - Cosmic God: radiant floating celestial halo, animated starfield armor pixels & cosmic sparks
 * - Mark L Nano: glowing micro-seam nanotech energy veins & sleek floating nano-wing thrusters
 * - Emperor Stark: floating golden sovereign crown & billowing royal crimson-gold cape
 */
class PixelArmorRenderer {

    private val spriteW = 72
    private val spriteH = 96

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
                val bobPx = sin(timeSec * 2.6f) * height * 0.018f
                if (showShadow) {
                    drawGroundShadow(canvas, width * 0.47f, height * 0.91f, width * 0.28f, height * 0.036f, suit)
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
                    drawGroundShadow(canvas, width * 0.50f, height * 0.91f, width * 0.23f, height * 0.032f, suit)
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
            suit.isEmperor -> Color.argb(105, 36, 14, 22)
            else -> Color.argb(95, 20, 28, 48)
        }
        dstRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        canvas.drawOval(dstRect, fxPaint)
        val gc = suit.coreGlow
        fxPaint.color = Color.argb(50, Color.red(gc), Color.green(gc), Color.blue(gc))
        dstRect.set(cx - rx * 0.56f, cy - ry * 0.55f, cx + rx * 0.56f, cy + ry * 0.55f)
        canvas.drawOval(dstRect, fxPaint)
    }

    private fun drawAuraGlow(canvas: Canvas, rect: RectF, suit: BuddySuit, timeSec: Float) {
        val pulse = 0.78f + 0.22f * sin(timeSec * 4.8f)
        val px = rect.width() / spriteW
        val py = rect.height() / spriteH
        val gc = suit.coreGlow

        // Subtle celestial aura behind Cosmic God / Emperor Stark
        if (suit.isCosmic) {
            fxPaint.color = Color.argb(46, 146, 118, 255)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 22f * py, rect.width() * 0.34f * pulse, fxPaint)
            fxPaint.color = Color.argb(36, 255, 232, 148)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 16f * py, rect.width() * 0.24f * pulse, fxPaint)
        } else if (suit.isEmperor) {
            fxPaint.color = Color.argb(38, 255, 198, 78)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 18f * py, rect.width() * 0.26f * pulse, fxPaint)
        }

        // Chest core subtle bloom
        fxPaint.color = Color.argb(if (suit.isSymbiote) 42 else 58, Color.red(gc), Color.green(gc), Color.blue(gc))
        canvas.drawCircle(rect.left + 32f * px, rect.top + 31.5f * py, rect.width() * 0.16f * pulse, fxPaint)

        // Extended palm repulsor bloom
        fxPaint.color = Color.argb(56, Color.red(gc), Color.green(gc), Color.blue(gc))
        canvas.drawCircle(rect.left + 60f * px, rect.top + 30.5f * py, rect.width() * 0.13f * pulse, fxPaint)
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
                    if (dx * dx + dy * dy <= r * r + 0.18f) {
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

    private fun taperLimb(
        x0: Int, y0: Int, r0: Float,
        x1: Int, y1: Int, r1: Float,
        color: Int
    ) {
        val steps = maxOf(abs(x1 - x0), abs(y1 - y0)).coerceAtLeast(1)
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val fx = x0 + (x1 - x0) * t
            val fy = y0 + (y1 - y0) * t
            val r = r0 + (r1 - r0) * t
            oval(fx, fy, r, r, color)
        }
    }

    private fun blend(a: Int, b: Int, ratio: Float): Int {
        val r = (Color.red(a) * (1f - ratio) + Color.red(b) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(a) * (1f - ratio) + Color.green(b) * ratio).toInt().coerceIn(0, 255)
        val bl = (Color.blue(a) * (1f - ratio) + Color.blue(b) * ratio).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, bl)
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
     * Realistic 7.5-head athletic heroic proportions rendered in crisp 72x96 hi-bit pixel art.
     * Supports dynamic back layers (cape, halo, nano-wings, symbiote tendrils) plus anatomical
     * multi-ramp metallic shading & specular glints.
     */
    private fun renderArmorSprite(suit: BuddySuit, frameStep: Int, waveBoost: Float) {
        clearGrid()

        val pH = suit.primaryHi
        val pM = suit.primaryMid
        val pD = suit.primaryDark
        val pSpec = blend(pH, Color.WHITE, 0.42f)
        val tH = suit.trimHi
        val tM = suit.trimMid
        val tD = suit.trimDark
        val tSpec = blend(tH, Color.WHITE, 0.45f)
        val uD = suit.underDark
        val uM = suit.underMid
        val cw = suit.coreWhite
        val cg = suit.coreGlow
        val flicker = frameStep % 2
        val altWave = if (waveBoost > 0.1f) -3 else 0

        // ---- 0. Back Attachments (Cape / Halo / Nano Wings / Symbiote Tendrils) ----
        if (suit.isEmperor) {
            // Billowing royal crimson & gold imperial cape draped behind torso & legs
            val sway = if (flicker == 0) 0 else 2
            for (y in 24..72) {
                val t = (y - 24) / 48f
                val leftEdge = (21 - t * 14 + sin(t * 4.5f + sway * 0.4f) * 2.2f).roundToInt()
                val rightEdge = (38 + t * 5 + sin(t * 3.8f) * 1.6f).roundToInt()
                for (x in leftEdge..rightEdge) {
                    val shade = when {
                        x == leftEdge || x == leftEdge + 1 -> tH // golden trim hem on outer edge
                        x == rightEdge -> pD
                        y > 68 && (x + y) % 3 == 0 -> tM
                        x < leftEdge + 5 -> tM
                        (x + y / 4) % 5 == 0 -> tD
                        else -> tM
                    }
                    px(x, y, shade)
                }
            }
            // Gold shoulder cloak clasp chains
            line(21, 25, 29, 28, 1.5f, pH)
            line(39, 25, 34, 28, 1.5f, pH)
        }

        if (suit.isCosmic) {
            // Radiant floating celestial halo ring behind head & shoulders
            val haloCx = 31.5f
            val haloCy = 16.5f
            val haloR = 14.5f
            for (deg in 0 until 360 step 3) {
                val rad = Math.toRadians(deg.toDouble())
                val hx = (haloCx + cos(rad) * haloR).roundToInt()
                val hy = (haloCy + sin(rad) * (haloR * 0.92f)).roundToInt()
                val col = when {
                    (deg + frameStep * 15) % 45 < 10 -> cw
                    deg % 20 < 10 -> tH
                    else -> tM
                }
                px(hx, hy, col)
                if (deg % 30 == 0) {
                    // Sunburst notch spike along halo
                    val sx = (haloCx + cos(rad) * (haloR + 2.4f)).roundToInt()
                    val sy = (haloCy + sin(rad) * ((haloR + 2.4f) * 0.92f)).roundToInt()
                    px(sx, sy, if (flicker == 0) tH else cw)
                }
            }
            // Orbiting tiny cosmic star pixels
            val s = flicker
            px(10, 14 + s, cw); px(52, 12 - s, tH); px(14, 34 - s, cg); px(54, 48 + s, cw)
        }

        if (suit.isNanotech) {
            // Sleek sweptback Mark L nanotech dorsal micro-wing fins
            line(23, 25, 11, 14, 2.2f, pD)
            line(22, 24, 12, 15, 1.4f, pM)
            px(12, 15, cg); px(15, 18, cg); px(18, 21, cg)
            line(38, 24, 49, 13, 2.2f, pD)
            line(39, 23, 48, 14, 1.4f, pM)
            px(48, 14, cg); px(45, 17, cg); px(42, 20, cg)
        }

        if (suit.isSymbiote) {
            // Animated curling obsidian & silver symbiote tendrils behind shoulders & hips
            val s = if (flicker == 0) 0 else 2
            line(20, 26, 10, 17 - s, 2.6f, pD)
            line(10, 17 - s, 6, 22 + s, 2.0f, pM)
            px(5, 24 + s, pD); px(8, 15 - s, tM)

            line(39, 25, 48, 13 + s, 2.4f, pD)
            line(48, 13 + s, 52, 17, 1.8f, pM)
            px(53, 18, tM)

            line(24, 52, 15, 62 + s, 2.2f, pD)
            px(13, 64 + s, pM)
            line(37, 50, 46, 60 - s, 2.0f, pD)
            px(48, 62 - s, pD)
        }

        // ---- 1. Boot Thruster Plasma Jets ----
        if (flicker == 0) {
            rect(23, 89, 25, 91, cg); px(24, 92, cw); px(24, 93, cg)
            rect(41, 68, 43, 70, cg); px(42, 71, cw); px(42, 72, cg)
        } else {
            rect(23, 89, 25, 90, cw); px(24, 91, cg); px(24, 92, cg)
            rect(41, 68, 43, 69, cw); px(42, 70, cg)
        }

        // ---- 2. Extended Left Leg (viewer left — realistic athletic thigh, knee, calf & boot) ----
        // Quad / thigh tapering slightly toward knee
        taperLimb(27, 50, 4.6f, 23, 64, 3.6f, pD)
        taperLimb(26, 50, 3.8f, 22, 63, 2.9f, pM)
        taperLimb(25, 51, 2.2f, 22, 60, 1.5f, pH)
        px(24, 52, pSpec); px(23, 55, pSpec) // Metallic quad sheen
        // Mechanical gold inner thigh armor panel
        line(29, 53, 27, 61, 2.4f, tD)
        line(29, 53, 27, 60, 1.6f, tM)
        px(29, 53, tH)
        // Patella knee joint + guard
        oval(23.0f, 64.5f, 3.8f, 3.4f, uD)
        oval(22.6f, 64.0f, 2.8f, 2.5f, tM)
        px(22, 62, tH); px(21, 63, tSpec)
        // Curved athletic calf/shin greave
        taperLimb(22, 67, 3.5f, 24, 81, 2.6f, pD)
        taperLimb(22, 67, 2.8f, 24, 80, 2.0f, pM)
        taperLimb(21, 68, 1.6f, 22, 76, 1.1f, pH)
        px(21, 69, pSpec)
        // Calf rear contour + micro vent
        oval(25.2f, 72.5f, 2.2f, 3.2f, pD)
        px(26, 72, uD); px(26, 74, uD)
        // Sleek ankle cuff & downward-angled armored boot
        rect(22, 80, 26, 82, uD)
        line(23, 81, 25, 81, 1.4f, tM)
        taperLimb(23, 82, 2.8f, 24, 88, 2.2f, pD)
        taperLimb(23, 82, 2.2f, 24, 87, 1.6f, pM)
        px(22, 84, pH); px(24, 86, tM); px(25, 87, tH); px(23, 88, uD)

        // ---- 3. Bent Right Leg (viewer right — heroic raised bent knee) ----
        // Thigh angled outward-right
        taperLimb(35, 49, 4.5f, 44, 56, 3.5f, pD)
        taperLimb(35, 48, 3.7f, 43, 55, 2.8f, pM)
        taperLimb(36, 47, 2.0f, 42, 52, 1.4f, pH)
        px(38, 48, pSpec); px(40, 50, pSpec)
        // Gold hip-to-knee armor strip
        line(36, 51, 41, 55, 2.0f, tM)
        px(38, 52, tH)
        // Raised knee cap
        oval(44.2f, 56.2f, 3.6f, 3.4f, uD)
        oval(44.0f, 55.6f, 2.6f, 2.4f, tM)
        px(43, 54, tH); px(44, 54, tSpec)
        // Tucked lower shin & calf
        taperLimb(43, 58, 3.2f, 39, 67, 2.3f, pD)
        taperLimb(42, 58, 2.4f, 39, 66, 1.7f, pM)
        line(42, 59, 40, 64, 1.2f, pH)
        // Rear tucked boot angled back
        taperLimb(39, 66, 2.4f, 43, 68, 2.0f, pD)
        px(40, 66, pM); px(42, 67, tM); px(43, 68, uD)

        // ---- 4. Viewer-Left Arm (sculpted deltoid, bicep, forearm gauntlet, power fist) ----
        // Shoulder pauldron
        oval(20.0f, 29.0f, 5.4f, 5.0f, pD)
        oval(19.6f, 28.4f, 4.3f, 3.9f, pM)
        oval(18.6f, 27.0f, 2.4f, 1.8f, pH)
        px(17, 26, pSpec); px(18, 26, pSpec)
        line(22, 31, 18, 33, 1.6f, tM); px(20, 32, tH)
        // Bicep / tricep arm cylinder
        taperLimb(18, 33, 3.6f, 14, 42, 3.0f, uD)
        taperLimb(17, 33, 2.8f, 14, 41, 2.2f, tM)
        line(16, 34, 14, 39, 1.4f, tH); px(16, 35, tSpec)
        // Elbow mechanical joint
        oval(14.0f, 42.2f, 2.8f, 2.6f, uD)
        px(14, 42, uM)
        // Forearm gauntlet tapering to wrist
        taperLimb(14, 43, 3.3f, 11, 52, 2.4f, pD)
        taperLimb(13, 43, 2.6f, 11, 51, 1.8f, pM)
        line(12, 44, 10, 49, 1.3f, pH); px(11, 46, pSpec)
        // Glowing forearm stabilizer node
        px(12, 48, cg); px(13, 48, cw)
        // Articulated clenched armored fist
        oval(10.8f, 54.0f, 3.3f, 3.1f, pD)
        oval(10.5f, 53.5f, 2.4f, 2.2f, pM)
        px(9, 52, pH); px(10, 52, pSpec); px(12, 55, uD); px(11, 56, tD)
        px(9, 55, tM); px(10, 55, pD)

        // ---- 5. Tapered Waist, Pelvis & Segmented Abdominal Armor ----
        rect(25, 42, 37, 50, uD)
        // Subtle metallic ab/oblique plates
        for (row in 0..2) {
            val ay = 39 + row * 3
            rect(27, ay, 30, ay + 1, pM)
            rect(32, ay, 35, ay + 1, pM)
            px(28, ay, pH); px(33, ay, pH)
        }
        // Dark ribbed waist sides
        line(24, 37, 25, 44, 1.8f, uM)
        line(38, 37, 37, 44, 1.8f, uM)
        // Belt & center groin plate
        line(25, 45, 37, 45, 2.0f, tD)
        line(27, 45, 35, 45, 1.2f, tM)
        taperLimb(31, 45, 3.0f, 31, 52, 2.0f, pM)
        px(31, 46, pH); px(31, 47, pSpec); px(31, 51, pD)
        // Hip armor flaps
        rect(24, 44, 26, 48, pM); px(25, 45, tH)
        rect(36, 44, 38, 48, pM); px(37, 45, tH)

        // ---- 6. Broad Sculpted Heroic Chest & Collar ----
        line(21, 27, 41, 27, 6.8f, pD)
        line(23, 30, 39, 30, 8.2f, pM)
        line(25, 35, 37, 35, 7.6f, pM)
        // Collar trapezoid armor
        line(24, 24, 38, 24, 3.6f, pD)
        line(25, 24, 37, 24, 2.4f, pM)
        px(25, 23, tH); px(37, 23, tH)
        // Sculpted pectorals with metallic sheen
        oval(26.5f, 30.2f, 5.2f, 4.0f, pM)
        oval(36.0f, 30.2f, 5.4f, 4.0f, pM)
        line(22, 27, 28, 27, 1.6f, pH); px(24, 27, pSpec)
        line(34, 27, 40, 27, 1.6f, pH); px(36, 27, pSpec)
        // Subtle armor trim bezels
        if (!suit.isSymbiote) {
            line(23, 33, 28, 37, 1.5f, tM)
            line(40, 33, 35, 37, 1.5f, tM)
            px(24, 33, tH); px(39, 33, tH)
        }
        // Subtle micro glowing side vents on chest ribs
        px(24, 37, cg); px(38, 37, cg)

        // ---- 6B. Special Armor Surface Details ----
        if (suit.isNanotech) {
            // Mark L glowing nanotech energy veins across chest, abs, thighs & shins
            val vein = blend(cg, cw, 0.35f)
            px(24, 29, vein); px(25, 30, vein); px(26, 33, vein)
            px(39, 29, vein); px(38, 30, vein); px(37, 33, vein)
            px(28, 41, vein); px(34, 41, vein)
            px(25, 56, vein); px(24, 58, vein); px(40, 52, vein)
            px(22, 72, vein); px(22, 75, vein)
        }

        if (suit.isCosmic) {
            // Twinkling starfield specks embedded directly inside cosmic armor plates
            val stA = if (flicker == 0) cw else cg
            val stB = if (flicker == 0) tH else cw
            px(25, 29, stA); px(38, 28, stB); px(27, 35, stB)
            px(35, 36, stA); px(24, 54, stA); px(23, 73, stB)
            px(41, 51, stA); px(18, 29, stB)
        }

        // ---- 7. Chest Core / Emblem ----
        when {
            suit.isSymbiote -> {
                // Iconic stark bone-white jagged symbiote crest wrapping shoulders & ribs
                oval(31.5f, 31.0f, 3.0f, 3.2f, tH)
                px(31, 31, cw); px(32, 31, cw)
                line(29, 30, 21, 26, 1.4f, tH)
                line(21, 26, 19, 30, 1.2f, tM)
                line(29, 32, 24, 37, 1.2f, tH)
                px(23, 39, tD); px(26, 42, tM)
                line(34, 30, 42, 26, 1.4f, tH)
                line(42, 26, 44, 30, 1.2f, tM)
                line(34, 32, 39, 37, 1.2f, tH)
                px(40, 39, tD); px(37, 42, tM)
            }
            suit.isEmperor -> {
                // Imperial diamond sun-crest framed in glowing crimson & gold
                oval(31.5f, 31.2f, 5.4f, 4.6f, tD)
                oval(31.5f, 31.2f, 4.0f, 3.6f, pH)
                px(31, 28, cw); px(31, 34, cw)
                px(28, 31, cg); px(35, 31, cg)
                oval(31.5f, 31.2f, 2.2f, 2.2f, cg)
                px(31, 31, cw); px(32, 31, cw)
            }
            suit.isCosmic -> {
                // Radiant circular starburst nebula reactor
                oval(31.5f, 31.0f, 5.6f, 4.8f, tD)
                line(27, 31, 36, 31, 1.4f, tH)
                line(31, 26, 31, 36, 1.4f, tH)
                oval(31.5f, 31.0f, 3.4f, 3.2f, cg)
                oval(31.5f, 31.0f, 1.8f, 1.8f, cw)
            }
            else -> {
                // Sharp sculpted triangular arc reactor framed in metallic gold bezel
                oval(31.5f, 30.8f, 5.8f, 4.6f, tD)
                line(26, 28, 37, 28, 2.2f, tH)
                line(26, 28, 31, 36, 2.2f, tM)
                line(37, 28, 31, 36, 2.2f, tM)
                // Bright inner cyan triangle
                line(28, 29, 35, 29, 1.8f, cg)
                line(28, 29, 31, 34, 1.6f, cg)
                line(35, 29, 31, 34, 1.6f, cg)
                oval(31.5f, 30.6f, 1.6f, 1.4f, cw)
            }
        }

        // ---- 8. Viewer-Right Arm Extended Outward with Glowing Palm Repulsor ----
        val handY = 30 + altWave
        // Right shoulder pauldron
        oval(41.5f, 28.0f, 5.2f, 4.6f, pD)
        oval(41.2f, 27.4f, 4.0f, 3.5f, pM)
        px(39, 25, pH); px(41, 25, pSpec); px(43, 28, tM)
        // Upper bicep thrust out right
        taperLimb(44, 29, 3.4f, 51, 31 + altWave, 2.9f, uD)
        taperLimb(45, 28, 2.6f, 50, 30 + altWave, 2.2f, tM)
        line(46, 27, 49, 29 + altWave, 1.2f, tH)
        // Forearm gauntlet extended forward
        taperLimb(51, 31 + altWave, 3.2f, 59, handY, 2.6f, pD)
        taperLimb(51, 31 + altWave, 2.4f, 58, handY, 1.9f, pM)
        line(52, 29 + altWave, 57, handY - 2, 1.2f, pH)
        px(54, handY + 2, cg)
        // Open sculpted hand with fingers splayed forward
        oval(60.5f, handY.toFloat(), 2.8f, 3.2f, pM)
        line(60, handY - 3, 60, handY - 5, 1.4f, pH) // Thumb up
        line(62, handY - 2, 65, handY - 3, 1.2f, pD) // Index finger
        line(63, handY, 66, handY, 1.2f, pM)         // Middle finger
        line(62, handY + 2, 65, handY + 3, 1.2f, pD) // Lower finger
        // Pulsing palm repulsor energy + animated pixel sparks
        oval(60.5f, handY.toFloat(), 1.6f, 1.8f, cg)
        px(60, handY, cw); px(61, handY, cw)
        if (flicker == 0) {
            px(67, handY - 3, cg); px(67, handY + 3, cw); px(68, handY, cg)
        } else {
            px(68, handY - 1, cw); px(66, handY + 4, cg); px(66, handY - 4, cg)
        }

        // ---- 9. Neck & Realistic Sculpted 3/4 Helmet ----
        rect(28, 21, 34, 25, uD)
        line(29, 22, 33, 22, 1.2f, uM)
        // Helmet outer shell (tapered athletic jaw, rounded crown)
        oval(31.5f, 15.2f, 6.4f, 7.2f, pD)
        oval(31.2f, 14.8f, 5.4f, 6.2f, pM)
        // Crown specular highlight
        line(29, 9, 34, 9, 1.4f, pH)
        px(30, 8, pSpec); px(31, 8, pSpec); px(28, 10, pH)
        // Mechanical ear-pod node
        rect(25, 14, 26, 18, tM); px(25, 14, tH)

        when {
            suit.isSymbiote -> {
                // Dark jagged symbiote crest horns
                line(27, 9, 25, 6, 1.6f, pM); px(24, 5, pD)
                line(36, 9, 38, 6, 1.6f, pM); px(39, 5, pD)
                px(31, 7, tH)
                // Piercing swept white symbiote eyes
                line(28, 14, 31, 16, 1.4f, suit.eyeColor)
                px(27, 13, cw)
                line(33, 16, 36, 14, 1.4f, suit.eyeColor)
                px(37, 13, cw)
                // Sharp silver jaw contour
                line(29, 19, 34, 19, 1.0f, tM); px(31, 20, tD)
            }
            suit.isEmperor -> {
                // Floating royal golden sovereign crown hovering right above the helmet!
                line(26, 7, 37, 7, 1.5f, pM)
                line(26, 7, 25, 3, 1.4f, pH); px(25, 2, pSpec)
                line(31, 6, 31, 1, 1.6f, pH); px(31, 1, cw)
                line(37, 7, 38, 3, 1.4f, pH); px(38, 2, pSpec)
                px(28, 5, tH); px(34, 5, tH)
                // Sculpted gold & crimson imperial faceplate
                oval(32.5f, 15.8f, 4.2f, 5.0f, pM)
                px(31, 12, pSpec); px(33, 12, pH)
                rect(29, 14, 31, 15, uD); rect(33, 14, 35, 15, uD)
                px(29, 14, suit.eyeColor); px(30, 14, cw)
                px(33, 14, cw); px(34, 14, suit.eyeColor)
                line(30, 18, 34, 18, 1.0f, tD)
            }
            else -> {
                // Sculpted metallic faceplate mask with sharp brow ridge & cheekbones
                oval(32.8f, 15.8f, 4.1f, 5.0f, tM)
                line(31, 11, 35, 11, 1.2f, tH); px(32, 11, tSpec)
                // Recessed visor eye slits
                rect(29, 14, 31, 15, uD)
                rect(33, 14, 35, 15, uD)
                // Piercing glowing eyes
                px(29, 14, suit.eyeColor); px(30, 14, cw)
                px(33, 14, cw); px(34, 14, suit.eyeColor)
                // Sharp sculpted jaw/chin vent
                line(30, 18, 34, 18, 1.0f, pD)
                px(28, 18, tD); px(31, 20, tD); px(33, 20, tH)
            }
        }

        applyOutlineAndFlush(suit.outlineColor)
    }

    /**
     * Matching 72x96 realistic pixel-art Inventor buddy with tailored tech jacket,
     * smart glasses, neat goatee, sneakers, and floating holo orb.
     */
    private fun renderInventorSprite(suit: BuddySuit, frameStep: Int) {
        clearGrid()

        val skinH = Color.rgb(246, 204, 174)
        val skinM = Color.rgb(218, 168, 134)
        val skinD = Color.rgb(172, 122, 92)
        val hair = Color.rgb(42, 30, 26)
        val hairH = Color.rgb(78, 56, 46)
        val jacketH = Color.rgb(72, 82, 108)
        val jacketM = Color.rgb(38, 46, 64)
        val jacketD = Color.rgb(20, 24, 36)
        val shirt = Color.rgb(16, 20, 28)
        val pants = Color.rgb(32, 38, 54)
        val pantsD = Color.rgb(18, 22, 32)
        val shoe = Color.rgb(232, 238, 248)
        val accent = suit.coreGlow
        val cw = suit.coreWhite
        val orbOff = if (frameStep % 2 == 0) 0 else -1

        // Athletic legs & tailored trousers
        taperLimb(30, 52, 4.0f, 28, 82, 2.8f, pantsD)
        taperLimb(30, 52, 3.2f, 28, 81, 2.2f, pants)
        taperLimb(40, 52, 4.0f, 42, 82, 2.8f, pantsD)
        taperLimb(40, 52, 3.2f, 42, 81, 2.2f, pants)
        // Sneakers with glowing sole synced to active suit
        rect(24, 82, 31, 86, shoe); rect(24, 86, 31, 88, accent)
        rect(39, 82, 46, 86, shoe); rect(39, 86, 46, 88, accent)

        // Left arm relaxed
        taperLimb(24, 31, 3.4f, 19, 53, 2.5f, jacketD)
        taperLimb(24, 31, 2.6f, 19, 52, 1.9f, jacketM)
        oval(19.0f, 55.0f, 2.6f, 2.8f, skinM)

        // Right arm raised projecting floating mini holo orb
        taperLimb(46, 31, 3.4f, 54, 38, 2.7f, jacketD)
        taperLimb(46, 31, 2.6f, 53, 37, 2.0f, jacketM)
        taperLimb(54, 38, 2.7f, 57, 30, 2.3f, jacketM)
        oval(57.5f, 28.0f, 2.5f, 2.5f, skinM)
        // Floating holographic orb
        oval(57.5f, 19.5f + orbOff, 4.0f, 4.0f, accent)
        oval(57.5f, 19.5f + orbOff, 2.0f, 2.0f, cw)

        // Tailored tech jacket & inner shirt
        rect(25, 28, 45, 53, shirt)
        rect(24, 28, 31, 55, jacketM)
        rect(39, 28, 46, 55, jacketM)
        rect(24, 28, 26, 53, jacketH)
        rect(44, 28, 46, 54, jacketD)
        line(31, 29, 31, 54, 1.2f, accent)
        line(39, 29, 39, 54, 1.2f, accent)
        oval(35.0f, 37.5f, 3.0f, 3.0f, accent)
        oval(35.0f, 37.5f, 1.4f, 1.4f, cw)

        // Neck & head
        rect(32, 22, 38, 28, skinD)
        oval(35.0f, 16.5f, 7.2f, 8.0f, skinM)
        px(30, 12, skinH); px(31, 12, skinH); px(30, 13, skinH)
        // Swept realistic hair
        oval(35.0f, 9.5f, 7.8f, 4.5f, hair)
        rect(28, 10, 30, 16, hair)
        rect(40, 10, 42, 15, hair)
        line(31, 7, 37, 7, 1.2f, hairH)
        // Glowing tinted smart glasses
        rect(29, 14, 34, 17, accent); px(30, 14, cw); px(31, 15, cw)
        rect(36, 14, 41, 17, accent); px(37, 14, cw); px(38, 15, cw)
        rect(34, 15, 36, 16, jacketD)
        // Neat goatee & confident smirk
        rect(32, 21, 38, 23, hair)
        px(33, 20, skinD); px(34, 20, Color.rgb(255, 232, 224)); px(35, 20, Color.rgb(255, 232, 224)); px(36, 20, skinD)

        applyOutlineAndFlush(Color.rgb(18, 14, 22))
    }
}
