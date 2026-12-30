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
 * High-detail 72x96 hi-bit comic pixel-art sprite renderer with sharp beveled plating,
 * heroic athletic V-taper silhouette, dynamic mid-air hovering pose, dark inner armor
 * panel linework, metallic specular ramps, and crisp 4-neighbor comic outlines.
 *
 * Distinct suit geometry & animated extras across all 18 Armory suits:
 * - King in Black: obsidian symbiote dragon crest, dark crown horns & animated shadow tendrils
 * - Cosmic God: radiant floating celestial halo, animated starfield armor pixels & cosmic sparks
 * - Mark L Nano / 2099 / Superior: glowing micro-seam energy veins & sleek dorsal fins
 * - Doctor Doom & Infamous Iron Man: emerald hooded cloak & twin gold clasp chains
 * - Emperor Stark / Iron Thor / Inquisitor: flowing capes (+ crown / storm lightning / spikes)
 * - Punisher War Machine & Iron Warrior: heavy shoulder-mounted minigun turret, skull crest / furnace vents
 * - Night Thrasher: spiked tactical shoulder guards & glowing crimson visor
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
            canvas.drawCircle(rect.left + 32f * px, rect.top + 22f * py, rect.width() * 0.34f * pulse, fxPaint)
            fxPaint.color = Color.argb(36, 255, 232, 148)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 16f * py, rect.width() * 0.24f * pulse, fxPaint)
        } else if (suit.hasLightning) {
            fxPaint.color = Color.argb(44, 116, 228, 255)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 26f * py, rect.width() * 0.30f * pulse, fxPaint)
        } else if (suit.isEmperor) {
            fxPaint.color = Color.argb(38, 255, 198, 78)
            canvas.drawCircle(rect.left + 32f * px, rect.top + 18f * py, rect.width() * 0.26f * pulse, fxPaint)
        }

        // Chest core glow
        fxPaint.color = Color.argb(if (suit.isSymbiote) 42 else 62, Color.red(gc), Color.green(gc), Color.blue(gc))
        canvas.drawCircle(rect.left + 31.5f * px, rect.top + 31f * py, rect.width() * 0.17f * pulse, fxPaint)

        // Extended right palm repulsor glow
        fxPaint.color = Color.argb(58, Color.red(gc), Color.green(gc), Color.blue(gc))
        canvas.drawCircle(rect.left + 61f * px, rect.top + 29.5f * py, rect.width() * 0.13f * pulse, fxPaint)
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

    private fun polyQuad(
        x0: Int, y0: Int,
        x1: Int, y1: Int,
        x2: Int, y2: Int,
        x3: Int, y3: Int,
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
                    px(x, y, color)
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
     * Sharp beveled hi-bit comic pixel-art hero model with crisp athletic V-taper silhouette,
     * dark inner armor seams, bright cyan/suit-themed glowing chest triangle, splayed repulsor
     * fingers, bent-knee dynamic hover stance, and suit-specific cloaks/hoods/weapons/auras.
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

        val cHi = if (suit.cloakHi != 0) suit.cloakHi else tH
        val cMid = if (suit.cloakMid != 0) suit.cloakMid else tM
        val cDark = if (suit.cloakDark != 0) suit.cloakDark else tD

        // ---- 0. Back Cloak / Hooded Cape / Halo / Nano-Wings / Symbiote Tendrils / Shoulder Cannon ----
        if (suit.hasCape || suit.hasHoodedCloak) {
            val sway = if (flicker == 0) 0 else 2
            val startY = if (suit.hasHoodedCloak) 18 else 24
            for (y in startY..74) {
                val t = (y - startY) / (74f - startY)
                val leftEdge = (20 - t * 14 + sin(t * 4.5f + sway * 0.45f) * 2.2f).roundToInt()
                val rightEdge = (39 + t * 5 + sin(t * 3.6f) * 1.5f).roundToInt()
                for (x in leftEdge..rightEdge) {
                    val shade = when {
                        suit.isEmperor && (x == leftEdge || x == leftEdge + 1) -> pH
                        x == leftEdge || x == leftEdge + 1 -> cDark
                        x == rightEdge -> cDark
                        y > 69 && (x + y) % 3 == 0 -> cDark
                        x < leftEdge + 6 -> cHi
                        (x + y / 5) % 6 == 0 -> cDark
                        else -> cMid
                    }
                    px(x, y, shade)
                }
            }
        }

        if (suit.hasShoulderCannon) {
            // Heavy tactical shoulder-mounted minigun turret behind left shoulder
            line(20, 23, 14, 15, 3.6f, uD)
            line(19, 22, 13, 14, 2.4f, Color.rgb(66, 72, 84))
            // Rotating multi-barrel cannon head pointed forward-up
            line(13, 14, 8, 10, 4.0f, Color.rgb(28, 30, 38))
            line(12, 13, 6, 9, 1.4f, Color.rgb(156, 166, 180))
            line(13, 15, 7, 11, 1.4f, Color.rgb(112, 120, 134))
            // Muzzle glow tip
            if (flicker == 0) {
                px(5, 8, Color.rgb(255, 220, 120))
            }
        }

        if (suit.isCosmic) {
            val haloCx = 31.5f
            val haloCy = 16.5f
            val haloR = 14.8f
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
                    val sx = (haloCx + cos(rad) * (haloR + 2.6f)).roundToInt()
                    val sy = (haloCy + sin(rad) * ((haloR + 2.6f) * 0.92f)).roundToInt()
                    px(sx, sy, if (flicker == 0) tH else cw)
                }
            }
            px(10, 14 + flicker, cw); px(52, 12 - flicker, tH); px(14, 34 - flicker, cg)
        }

        if (suit.isNanotech) {
            line(23, 25, 11, 14, 2.2f, pD)
            line(22, 24, 12, 15, 1.3f, pM)
            px(12, 15, cg); px(15, 18, cg); px(18, 21, cg)
            line(39, 24, 50, 13, 2.2f, pD)
            line(40, 23, 49, 14, 1.3f, pM)
            px(49, 14, cg); px(46, 17, cg); px(43, 20, cg)
        }

        if (suit.isSymbiote) {
            val s = if (flicker == 0) 0 else 2
            line(20, 26, 9, 16 - s, 2.6f, pD)
            line(9, 16 - s, 5, 22 + s, 2.0f, pM)
            px(4, 24 + s, pD); px(8, 15 - s, tM)
            line(39, 25, 49, 13 + s, 2.4f, pD)
            line(49, 13 + s, 53, 17, 1.8f, pM)
            px(54, 18, tM)
            line(24, 52, 15, 62 + s, 2.2f, pD)
            line(37, 50, 46, 60 - s, 2.0f, pD)
        }

        // ---- 1. Boot Thruster Plasma Jets ----
        if (flicker == 0) {
            rect(23, 89, 25, 91, cg); px(24, 92, cw); px(24, 93, cg)
            rect(41, 68, 43, 70, cg); px(42, 71, cw); px(42, 72, cg)
        } else {
            rect(23, 89, 25, 90, cw); px(24, 91, cg); px(24, 92, cg)
            rect(41, 68, 43, 69, cw); px(42, 70, cg)
        }

        // ---- 2. Extended Left Leg (viewer left — crisp angular thigh, knee, calf & boot) ----
        // Sculpted beveled quad polygon
        polyQuad(22, 48, 31, 49, 27, 64, 19, 63, pD)
        polyQuad(23, 48, 29, 49, 25, 63, 20, 62, pM)
        line(22, 50, 21, 59, 1.8f, pH)
        px(22, 52, pSpec); px(21, 55, pSpec)
        // Dark inner mechanical panel seam line
        line(27, 51, 25, 61, 1.0f, uD)
        // Gold/trim thigh armor plate
        line(29, 51, 27, 59, 2.0f, tM); px(29, 51, tH)
        // Knee guard (angular diamond)
        polyQuad(19, 62, 26, 62, 25, 67, 20, 67, uD)
        polyQuad(20, 63, 25, 63, 24, 66, 21, 66, tM)
        px(21, 63, tH); px(22, 63, tSpec)
        // Flared curved calf/shin greave
        polyQuad(19, 67, 26, 67, 27, 81, 21, 81, pD)
        polyQuad(20, 67, 25, 67, 25, 80, 21, 80, pM)
        line(20, 68, 22, 77, 1.6f, pH); px(20, 69, pSpec)
        // Mechanical ankle & vent seam
        px(25, 73, uD); px(25, 75, uD); px(24, 77, uD)
        rect(21, 80, 26, 82, uD); line(22, 81, 25, 81, 1.0f, tM)
        // Downward-pointed armored boot
        polyQuad(21, 82, 26, 82, 26, 88, 22, 88, pD)
        polyQuad(22, 82, 25, 82, 25, 87, 22, 87, pM)
        px(22, 84, pH); px(24, 86, tM); px(25, 87, tH); px(23, 88, uD)

        // ---- 3. Bent Right Leg (viewer right — raised dynamic knee!) ----
        polyQuad(32, 47, 46, 54, 43, 59, 31, 52, pD)
        polyQuad(33, 47, 44, 53, 41, 57, 32, 51, pM)
        line(36, 47, 42, 52, 1.8f, pH); px(39, 49, pSpec)
        line(35, 51, 41, 55, 1.2f, uD)
        // Raised angular knee pad
        polyQuad(41, 53, 47, 54, 46, 59, 41, 58, uD)
        polyQuad(42, 54, 46, 54, 45, 58, 42, 57, tM)
        px(43, 54, tH); px(44, 54, tSpec)
        // Tucked rear shin & boot
        polyQuad(41, 58, 45, 59, 41, 68, 37, 67, pD)
        polyQuad(41, 58, 44, 59, 40, 66, 38, 66, pM)
        line(41, 59, 39, 64, 1.2f, pH)
        taperLimb(39, 66, 2.3f, 43, 68, 2.0f, pD)
        px(40, 66, pM); px(42, 67, tM); px(43, 68, uD)

        // ---- 4. Viewer-Left Arm (sculpted angular pauldron, bicep, gauntlet, gripping fist) ----
        // Sharp beveled shoulder pauldron
        polyQuad(14, 26, 24, 25, 23, 33, 14, 34, pD)
        polyQuad(15, 26, 23, 25, 21, 31, 15, 32, pM)
        line(15, 26, 21, 25, 1.8f, pH); px(16, 26, pSpec)
        line(16, 32, 22, 31, 1.4f, tM); px(19, 31, tH)
        if (suit.hasSpikedPauldrons) {
            // Night Thrasher / Inquisitor sharp metallic blade spikes on shoulder!
            polyQuad(13, 27, 17, 21, 19, 25, 15, 29, tM)
            px(17, 21, tH); px(16, 22, cw)
        }
        // Bicep with trim cuff
        taperLimb(17, 33, 3.6f, 13, 42, 2.9f, uD)
        taperLimb(16, 33, 2.8f, 13, 41, 2.1f, tM)
        line(15, 34, 13, 39, 1.3f, tH); px(15, 35, tSpec)
        // Forearm gauntlet
        polyQuad(11, 43, 16, 43, 13, 53, 8, 52, pD)
        polyQuad(11, 43, 15, 43, 12, 51, 9, 51, pM)
        line(10, 44, 9, 49, 1.3f, pH); px(11, 47, cg); px(12, 47, cw)
        // Gripping armored fist
        polyQuad(7, 52, 13, 52, 13, 57, 8, 58, pD)
        polyQuad(8, 52, 12, 52, 12, 56, 8, 56, pM)
        px(8, 52, pH); px(9, 52, pSpec); px(11, 56, uD); px(9, 56, tM)

        // ---- 5. Tapered Athletic Waist, Pelvis & Segmented Comic Abs ----
        polyQuad(23, 37, 39, 37, 36, 49, 25, 49, uD)
        // Dark ribbed side obliques
        line(24, 38, 25, 44, 1.6f, uM)
        line(38, 38, 37, 44, 1.6f, uM)
        // Sculpted ab armor segments
        for (row in 0..2) {
            val ay = 39 + row * 3
            rect(27, ay, 30, ay + 1, pM); px(28, ay, pH)
            rect(32, ay, 35, ay + 1, pM); px(33, ay, pH)
        }
        // Angular belt & groin armor flap
        line(24, 45, 38, 45, 2.0f, pD); line(26, 45, 36, 45, 1.0f, tM)
        polyQuad(28, 45, 34, 45, 32, 53, 30, 53, pM)
        px(31, 46, pH); px(31, 48, pSpec); px(31, 52, uD)
        // Hip armor flaps
        polyQuad(22, 45, 26, 45, 25, 49, 22, 49, pM); px(24, 46, tH)
        polyQuad(36, 45, 40, 45, 40, 49, 37, 49, pM); px(38, 46, tH)

        // ---- 6. Broad Heroic V-Taper Chest Armor & Collar ----
        polyQuad(19, 25, 43, 25, 38, 39, 24, 39, pD)
        polyQuad(21, 25, 41, 25, 37, 38, 25, 38, pM)
        // Beveled collar plate
        polyQuad(23, 23, 39, 23, 37, 26, 25, 26, pD)
        line(25, 24, 37, 24, 1.6f, pM)
        px(25, 23, tH); px(37, 23, tH)
        // Sculpted metallic pectoral highlights
        line(22, 27, 28, 27, 2.0f, pH); px(24, 27, pSpec)
        line(34, 27, 40, 27, 2.0f, pH); px(36, 27, pSpec)
        // Dark comic panel seams across ribs
        if (!suit.isSymbiote && !suit.hasSkullEmblem) {
            line(23, 33, 28, 37, 1.4f, tM); line(23, 34, 27, 38, 0.8f, uD)
            line(40, 33, 35, 37, 1.4f, tM); line(40, 34, 36, 38, 0.8f, uD)
            px(24, 33, tH); px(39, 33, tH)
        }
        // Subtle glowing waist rib vents
        px(24, 37, cg); px(38, 37, cg)

        // ---- 6B. Special Suit Surface Effects ----
        if (suit.isNanotech) {
            val vein = blend(cg, cw, 0.38f)
            px(23, 29, vein); px(25, 31, vein); px(26, 34, vein)
            px(39, 29, vein); px(37, 31, vein); px(36, 34, vein)
            px(28, 41, vein); px(34, 41, vein)
            px(25, 56, vein); px(23, 59, vein); px(40, 52, vein)
            px(22, 72, vein); px(22, 76, vein)
        }

        if (suit.isCosmic) {
            val stA = if (flicker == 0) cw else cg
            val stB = if (flicker == 0) tH else cw
            px(25, 29, stA); px(38, 28, stB); px(27, 35, stB)
            px(35, 36, stA); px(24, 54, stA); px(23, 73, stB)
            px(41, 51, stA); px(18, 29, stB)
        }

        // Twin gold cloak clasp buttons for Doctor Doom & Infamous Iron Man
        if (suit.hasHoodedCloak) {
            oval(24f, 27f, 2.0f, 2.0f, tM); px(24, 26, tH)
            oval(39f, 27f, 2.0f, 2.0f, tM); px(39, 26, tH)
            line(26, 27, 37, 27, 1.0f, tD)
        }

        // ---- 7. Prominent Chest Core / Emblem ----
        when {
            suit.hasSkullEmblem -> {
                // Punisher War Machine bold bone-white tactical skull emblem across chest!
                oval(31.5f, 30.8f, 5.2f, 4.4f, tH)
                rect(28, 34, 35, 37, tM)
                // Black hollow skull eyes & nose cavity
                rect(28, 30, 30, 32, pD)
                rect(33, 30, 35, 32, pD)
                px(31, 33, pD); px(32, 33, pD)
                // Vertical skull teeth slits
                px(29, 36, pD); px(31, 36, pD); px(33, 36, pD); px(35, 36, pD)
                px(29, 35, tH); px(32, 35, tH); px(34, 35, tH)
            }
            suit.isSymbiote -> {
                oval(31.5f, 31.0f, 3.0f, 3.2f, tH)
                px(31, 31, cw); px(32, 31, cw)
                line(29, 30, 20, 26, 1.4f, tH); line(20, 26, 18, 30, 1.2f, tM)
                line(29, 32, 24, 37, 1.2f, tH); px(23, 39, tD); px(26, 42, tM)
                line(34, 30, 43, 26, 1.4f, tH); line(43, 26, 45, 30, 1.2f, tM)
                line(34, 32, 39, 37, 1.2f, tH); px(40, 39, tD); px(37, 42, tM)
            }
            suit.hasHeavyVents -> {
                // Iron Warrior industrial furnace chest grate + amber core
                rect(26, 28, 37, 35, uD)
                rect(27, 29, 36, 34, tD)
                rect(28, 30, 35, 33, cg)
                line(29, 30, 29, 33, 0.9f, uD)
                line(34, 30, 34, 33, 0.9f, uD)
                oval(31.5f, 31.5f, 1.8f, 1.6f, cw)
            }
            suit.isEmperor -> {
                oval(31.5f, 31.2f, 5.6f, 4.6f, tD)
                oval(31.5f, 31.2f, 4.0f, 3.6f, pH)
                px(31, 28, cw); px(31, 34, cw)
                px(28, 31, cg); px(35, 31, cg)
                oval(31.5f, 31.2f, 2.2f, 2.2f, cg)
                px(31, 31, cw); px(32, 31, cw)
            }
            suit.isCosmic -> {
                oval(31.5f, 31.0f, 5.8f, 4.8f, tD)
                line(27, 31, 36, 31, 1.4f, tH)
                line(31, 26, 31, 36, 1.4f, tH)
                oval(31.5f, 31.0f, 3.4f, 3.2f, cg)
                oval(31.5f, 31.0f, 1.8f, 1.8f, cw)
            }
            else -> {
                // Bold iconic gold-beveled glowing cyan triangular chest core!
                polyQuad(24, 27, 39, 27, 33, 37, 30, 37, tD)
                line(25, 28, 38, 28, 2.2f, tH)
                line(25, 28, 31, 36, 2.2f, tM)
                line(38, 28, 31, 36, 2.2f, tM)
                // Bright inner cyan reactor triangle
                line(27, 29, 36, 29, 1.8f, cg)
                line(27, 29, 31, 35, 1.6f, cg)
                line(36, 29, 31, 35, 1.6f, cg)
                oval(31.5f, 30.8f, 2.0f, 1.6f, cw)
                px(28, 29, cw); px(35, 29, cw)
            }
        }

        // ---- 8. Viewer-Right Arm Extended Outward with Glowing Palm Repulsor ----
        val handY = 29 + altWave
        polyQuad(38, 24, 46, 24, 47, 31, 39, 32, pD)
        polyQuad(39, 24, 45, 24, 45, 30, 40, 30, pM)
        px(41, 25, pH); px(42, 25, pSpec); px(44, 29, tM)
        if (suit.hasSpikedPauldrons) {
            polyQuad(43, 24, 48, 20, 47, 26, 44, 27, tM)
            px(48, 20, tH)
        }
        // Extended bicep & forearm
        taperLimb(45, 28, 3.4f, 52, 30 + altWave, 2.8f, uD)
        taperLimb(46, 27, 2.5f, 51, 29 + altWave, 2.1f, tM)
        line(47, 27, 50, 28 + altWave, 1.2f, tH)
        polyQuad(51, 27 + altWave, 59, handY - 2, 59, handY + 3, 51, 33 + altWave, pD)
        polyQuad(51, 28 + altWave, 58, handY - 1, 58, handY + 2, 52, 32 + altWave, pM)
        line(52, 28 + altWave, 57, handY - 1, 1.2f, pH)
        px(54, handY + 2, cg)
        // Open sculpted hand with splayed fingers & glowing repulsor
        oval(61.0f, handY.toFloat(), 2.8f, 3.3f, pM)
        line(60, handY - 3, 60, handY - 6, 1.4f, pH) // Thumb up
        line(63, handY - 2, 66, handY - 3, 1.2f, pD) // Index
        line(63, handY, 67, handY, 1.2f, pM)         // Middle
        line(63, handY + 2, 66, handY + 3, 1.2f, pD) // Ring/pinky
        oval(61.0f, handY.toFloat(), 1.6f, 1.8f, cg)
        px(61, handY, cw)
        if (flicker == 0) {
            px(68, handY - 3, cg); px(68, handY + 3, cw); px(69, handY, cg)
        } else {
            px(69, handY - 1, cw); px(67, handY + 4, cg); px(67, handY - 4, cg)
        }

        // ---- 9. Lightning Crackles for Iron Thor ----
        if (suit.hasLightning) {
            val lCol = if (flicker == 0) cw else cg
            // Left shoulder arc
            line(14, 24, 10, 17, 1.0f, cg); line(10, 17, 13, 12, 1.0f, lCol)
            // Right palm arc
            line(62, handY - 5, 67, handY - 9, 1.0f, lCol); px(68, handY - 11, cg)
            // Fist crackle
            line(7, 50, 4, 44, 1.0f, cg); px(3, 42, lCol)
        }

        // ---- 10. Neck & Sharp Sculpted 3/4 Helmet (+ Hooded Cloak / Crown / Helm Wings) ----
        rect(28, 21, 34, 25, uD)
        if (suit.hasHoodedCloak) {
            // Iconic deep emerald hood wrapping tightly around the armored helmet!
            oval(31.5f, 14.5f, 8.6f, 9.2f, cDark)
            oval(31.2f, 14.2f, 7.6f, 8.2f, cMid)
            line(25, 8, 35, 6, 1.6f, cHi); px(27, 7, cHi)
            // Dark recessed hood shadow frame around steel faceplate
            oval(32.0f, 15.2f, 5.4f, 6.2f, uD)
        }

        // Helmet outer shell
        oval(31.5f, 15.2f, 6.0f, 6.8f, pD)
        oval(31.2f, 14.8f, 5.0f, 5.8f, pM)
        if (!suit.hasHoodedCloak) {
            line(29, 9, 34, 9, 1.4f, pH)
            px(30, 8, pSpec); px(31, 8, pSpec)
            rect(25, 14, 26, 18, tM); px(25, 14, tH)
        }

        when {
            suit.isSymbiote -> {
                line(27, 9, 25, 6, 1.6f, pM); px(24, 5, pD)
                line(36, 9, 38, 6, 1.6f, pM); px(39, 5, pD)
                px(31, 7, tH)
                line(28, 14, 31, 16, 1.4f, suit.eyeColor); px(27, 13, cw)
                line(33, 16, 36, 14, 1.4f, suit.eyeColor); px(37, 13, cw)
                line(29, 19, 34, 19, 1.0f, tM); px(31, 20, tD)
            }
            suit.isEmperor -> {
                line(26, 7, 37, 7, 1.5f, pM)
                line(26, 7, 25, 3, 1.4f, pH); px(25, 2, pSpec)
                line(31, 6, 31, 1, 1.6f, pH); px(31, 1, cw)
                line(37, 7, 38, 3, 1.4f, pH); px(38, 2, pSpec)
                px(28, 5, tH); px(34, 5, tH)
                oval(32.5f, 15.8f, 4.1f, 4.9f, pM)
                rect(29, 14, 31, 15, uD); rect(33, 14, 35, 15, uD)
                px(29, 14, suit.eyeColor); px(30, 14, cw)
                px(33, 14, cw); px(34, 14, suit.eyeColor)
                line(30, 18, 34, 18, 1.0f, tD)
            }
            suit.hasLightning -> {
                // Iconic winged Iron Thor helm sides!
                polyQuad(24, 13, 19, 6, 22, 6, 26, 12, Color.rgb(232, 238, 248))
                polyQuad(37, 13, 42, 6, 40, 6, 35, 12, Color.rgb(232, 238, 248))
                oval(32.6f, 15.8f, 4.0f, 4.9f, tM)
                rect(29, 14, 31, 15, uD); rect(33, 14, 35, 15, uD)
                px(29, 14, suit.eyeColor); px(30, 14, cw)
                px(33, 14, cw); px(34, 14, suit.eyeColor)
                line(30, 18, 34, 18, 1.0f, pD)
            }
            suit.hasHoodedCloak -> {
                // Menacing metallic mask with narrow green/cyan eyes inside hood!
                oval(32.2f, 15.8f, 3.8f, 4.8f, pH)
                rect(29, 14, 31, 15, uD); rect(33, 14, 35, 15, uD)
                px(29, 14, suit.eyeColor); px(30, 14, cw)
                px(33, 14, cw); px(34, 14, suit.eyeColor)
                line(30, 18, 34, 18, 1.2f, pD)
                px(31, 19, uD); px(33, 19, uD)
            }
            else -> {
                // Classic sharp angular metallic faceplate mask turning 3/4 right
                oval(32.8f, 15.8f, 4.0f, 5.0f, tM)
                line(31, 11, 35, 11, 1.2f, tH); px(32, 11, tSpec)
                rect(29, 14, 31, 15, uD); rect(33, 14, 35, 15, uD)
                px(29, 14, suit.eyeColor); px(30, 14, cw)
                px(33, 14, cw); px(34, 14, suit.eyeColor)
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

        taperLimb(30, 52, 4.0f, 28, 82, 2.8f, pantsD)
        taperLimb(30, 52, 3.2f, 28, 81, 2.2f, pants)
        taperLimb(40, 52, 4.0f, 42, 82, 2.8f, pantsD)
        taperLimb(40, 52, 3.2f, 42, 81, 2.2f, pants)
        rect(24, 82, 31, 86, shoe); rect(24, 86, 31, 88, accent)
        rect(39, 82, 46, 86, shoe); rect(39, 86, 46, 88, accent)

        taperLimb(24, 31, 3.4f, 19, 53, 2.5f, jacketD)
        taperLimb(24, 31, 2.6f, 19, 52, 1.9f, jacketM)
        oval(19.0f, 55.0f, 2.6f, 2.8f, skinM)

        taperLimb(46, 31, 3.4f, 54, 38, 2.7f, jacketD)
        taperLimb(46, 31, 2.6f, 53, 37, 2.0f, jacketM)
        taperLimb(54, 38, 2.7f, 57, 30, 2.3f, jacketM)
        oval(57.5f, 28.0f, 2.5f, 2.5f, skinM)
        oval(57.5f, 19.5f + orbOff, 4.0f, 4.0f, accent)
        oval(57.5f, 19.5f + orbOff, 2.0f, 2.0f, cw)

        rect(25, 28, 45, 53, shirt)
        rect(24, 28, 31, 55, jacketM)
        rect(39, 28, 46, 55, jacketM)
        rect(24, 28, 26, 53, jacketH)
        rect(44, 28, 46, 54, jacketD)
        line(31, 29, 31, 54, 1.2f, accent)
        line(39, 29, 39, 54, 1.2f, accent)
        oval(35.0f, 37.5f, 3.0f, 3.0f, accent)
        oval(35.0f, 37.5f, 1.4f, 1.4f, cw)

        rect(32, 22, 38, 28, skinD)
        oval(35.0f, 16.5f, 7.2f, 8.0f, skinM)
        px(30, 12, skinH); px(31, 12, skinH); px(30, 13, skinH)
        oval(35.0f, 9.5f, 7.8f, 4.5f, hair)
        rect(28, 10, 30, 16, hair)
        rect(40, 10, 42, 15, hair)
        line(31, 7, 37, 7, 1.2f, hairH)
        rect(29, 14, 34, 17, accent); px(30, 14, cw); px(31, 15, cw)
        rect(36, 14, 41, 17, accent); px(37, 14, cw); px(38, 15, cw)
        rect(34, 15, 36, 16, jacketD)
        rect(32, 21, 38, 23, hair)
        px(33, 20, skinD); px(34, 20, Color.rgb(255, 232, 224)); px(35, 20, Color.rgb(255, 232, 224)); px(36, 20, skinD)

        applyOutlineAndFlush(Color.rgb(18, 14, 22))
    }
}
