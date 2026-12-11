package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.model.AnalogEffectSettings
import com.example.model.AspectRatioMode
import com.example.model.DateStampMode
import com.example.model.FilmStock
import com.example.model.FrameBorderStyle
import com.example.model.LightLeakStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * High-precision analog darkroom bitmap processor.
 * Applies authentic vintage film color matrices, matte fade lift, silver-halide grain,
 * optical vignette, chemical light leaks, dust/scratches, LED quartz date stamp,
 * and physical film/contact-sheet borders.
 */
object AnalogPhotoProcessor {

    fun processBitmap(
        source: Bitmap,
        settings: AnalogEffectSettings,
        frameNumber: Int = 1,
        maxEdgePx: Int = 1920,
        seed: Long = 19940101L,
        applyAspectCrop: Boolean = true
    ): Bitmap {
        val cropped = if (applyAspectCrop) {
            cropToAspectRatio(source, settings.aspectRatio)
        } else {
            source
        }
        val scaled = scaleDownIfNeeded(cropped, maxEdgePx)
        if (cropped !== source && cropped !== scaled) {
            cropped.recycle()
        }

        val width = scaled.width
        val height = scaled.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // 1. Film stock color matrix + contrast + matte fade lift
        val matrixValues = FilmStock.buildCombinedMatrixValues(
            base = settings.filmStock.colorMatrixValues,
            contrastBoost = settings.contrastBoost,
            fadeLift = settings.fadeLift
        )
        val colorPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(matrixValues))
        }
        canvas.drawBitmap(scaled, 0f, 0f, colorPaint)
        if (scaled !== source) {
            scaled.recycle()
        }

        // 2. Silver-halide procedural film grain
        if (settings.grainIntensity > 0.01f) {
            applyAnalogGrain(output, settings.grainIntensity, settings.filmStock.isMonochrome, seed)
        }

        // 3. Optical lens vignette
        if (settings.vignetteIntensity > 0.01f) {
            drawOpticalVignette(canvas, width, height, settings.vignetteIntensity)
        }

        // 4. Chemical light leaks
        if (settings.lightLeak != LightLeakStyle.NONE && settings.lightLeakIntensity > 0.01f) {
            drawLightLeak(canvas, width, height, settings.lightLeak, settings.lightLeakIntensity)
        }

        // 5. Film dust specks & hairline vertical scratches
        if (settings.dustScratches > 0.01f) {
            drawDustAndScratches(canvas, width, height, settings.dustScratches, seed)
        }

        // 6. Retro quartz LED date stamp
        if (settings.dateStamp != DateStampMode.OFF) {
            drawQuartzDateStamp(
                canvas = canvas,
                width = width,
                height = height,
                mode = settings.dateStamp,
                monochrome = settings.filmStock.isMonochrome
            )
        }

        // 7. Physical film frame border
        return if (settings.frameBorder != FrameBorderStyle.NONE) {
            val framed = applyFrameBorder(output, settings, frameNumber)
            output.recycle()
            framed
        } else {
            output
        }
    }

    private fun cropToAspectRatio(source: Bitmap, ratio: AspectRatioMode): Bitmap {
        val srcW = source.width
        val srcH = source.height
        val targetRatio = ratio.widthRatio / ratio.heightRatio
        val currentRatio = srcW.toFloat() / srcH.toFloat()

        val cropW: Int
        val cropH: Int
        if (currentRatio > targetRatio) {
            cropH = srcH
            cropW = (srcH * targetRatio).roundToInt().coerceIn(1, srcW)
        } else {
            cropW = srcW
            cropH = (srcW / targetRatio).roundToInt().coerceIn(1, srcH)
        }
        val left = ((srcW - cropW) / 2).coerceAtLeast(0)
        val top = ((srcH - cropH) / 2).coerceAtLeast(0)
        if (left == 0 && top == 0 && cropW == srcW && cropH == srcH) {
            return source
        }
        return Bitmap.createBitmap(source, left, top, cropW, cropH)
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxEdge: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxEdge) return source
        val scale = maxEdge.toFloat() / largest.toFloat()
        val newW = max(1, (source.width * scale).roundToInt())
        val newH = max(1, (source.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }

    private fun applyAnalogGrain(
        bitmap: Bitmap,
        intensity: Float,
        isMonochrome: Boolean,
        seed: Long
    ) {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        // Fast XORShift PRNG for zero-allocation tight pixel loop
        var rng = seed xor 0x5DEECE66DL
        if (rng == 0L) rng = 0x123456789AL
        val amplitude = (intensity.coerceIn(0f, 1f) * 58f).roundToInt().coerceAtLeast(1)
        val halfAmp = amplitude / 2

        for (i in pixels.indices) {
            rng = rng xor (rng shl 13)
            rng = rng xor (rng ushr 7)
            rng = rng xor (rng shl 17)
            val noise = ((rng and 0xFF).toInt() * amplitude shr 8) - halfAmp

            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF

            // Slightly stronger grain in midtones, gentler in deep highlights
            val luma = (r * 3 + g * 6 + b) / 10
            val midWeight = 255 - kotlin.math.abs(luma - 128)
            val weightedNoise = (noise * (140 + (midWeight shr 1))) shr 8

            if (isMonochrome) {
                val nr = (r + weightedNoise).coerceIn(0, 255)
                val ng = (g + weightedNoise).coerceIn(0, 255)
                val nb = (b + weightedNoise).coerceIn(0, 255)
                pixels[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            } else {
                // Subtle chroma grain jitter for authentic color emulsion
                val chromaJitter = (((rng ushr 8) and 0x0F).toInt() - 8) * amplitude / 96
                val nr = (r + weightedNoise + chromaJitter).coerceIn(0, 255)
                val ng = (g + weightedNoise).coerceIn(0, 255)
                val nb = (b + weightedNoise - chromaJitter).coerceIn(0, 255)
                pixels[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }

    private fun drawOpticalVignette(
        canvas: Canvas,
        width: Int,
        height: Int,
        intensity: Float
    ) {
        val cx = width * 0.5f
        val cy = height * 0.5f
        val radius = max(width, height) * 0.78f
        val edgeAlpha = (intensity.coerceIn(0f, 1f) * 215f).roundToInt().coerceIn(0, 235)
        val midAlpha = (edgeAlpha * 0.35f).roundToInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                radius,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(midAlpha, 0, 0, 0),
                    Color.argb(edgeAlpha, 0, 0, 0)
                ),
                floatArrayOf(0.42f, 0.78f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun drawLightLeak(
        canvas: Canvas,
        width: Int,
        height: Int,
        style: LightLeakStyle,
        intensity: Float
    ) {
        val alphaScale = intensity.coerceIn(0f, 1f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        val w = width.toFloat()
        val h = height.toFloat()

        when (style) {
            LightLeakStyle.NONE -> return
            LightLeakStyle.SILVER_HALO -> {
                val a1 = (175 * alphaScale).roundToInt()
                val a2 = (70 * alphaScale).roundToInt()
                paint.shader = LinearGradient(
                    0f, 0f, w * 0.48f, h * 0.15f,
                    intArrayOf(
                        Color.argb(a1, 245, 245, 240),
                        Color.argb(a2, 220, 220, 215),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.4f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)

                val a3 = (130 * alphaScale).roundToInt()
                paint.shader = RadialGradient(
                    w * 0.92f, h * 0.88f, max(w, h) * 0.42f,
                    intArrayOf(Color.argb(a3, 255, 255, 255), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.WARM_EDGE -> {
                val a1 = (210 * alphaScale).roundToInt()
                val a2 = (115 * alphaScale).roundToInt()
                paint.shader = LinearGradient(
                    0f, h * 0.5f, w * 0.52f, h * 0.45f,
                    intArrayOf(
                        Color.argb(a1, 255, 72, 16),
                        Color.argb(a2, 255, 162, 36),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.42f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.SOLAR_BURN -> {
                val a1 = (215 * alphaScale).roundToInt()
                val a2 = (120 * alphaScale).roundToInt()
                paint.shader = RadialGradient(
                    w * 0.88f, h * 0.14f, max(w, h) * 0.65f,
                    intArrayOf(
                        Color.argb(a1, 255, 200, 75),
                        Color.argb(a2, 240, 58, 72),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.PRISM_BLEED -> {
                val a1 = (170 * alphaScale).roundToInt()
                paint.shader = LinearGradient(
                    0f, 0f, w * 0.45f, h * 0.5f,
                    intArrayOf(Color.argb(a1, 255, 50, 95), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)

                paint.shader = LinearGradient(
                    w, h, w * 0.55f, h * 0.5f,
                    intArrayOf(Color.argb(a1, 40, 205, 225), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
        }
    }

    private fun drawDustAndScratches(
        canvas: Canvas,
        width: Int,
        height: Int,
        intensity: Float,
        seed: Long
    ) {
        val random = Random(seed + 7919L)
        val minDim = min(width, height).toFloat()
        val scratchCount = (intensity * 7f).roundToInt().coerceAtLeast(1)
        val dustCount = (intensity * 42f).roundToInt().coerceAtLeast(4)

        val scratchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, minDim * 0.0014f)
        }

        // Hairline vertical film transport scratches
        repeat(scratchCount) {
            val x = random.nextFloat() * width
            val yStart = random.nextFloat() * height * 0.6f
            val length = height * (0.15f + random.nextFloat() * 0.55f)
            val isLight = random.nextBoolean()
            val alpha = ((45 + random.nextInt(90)) * intensity).roundToInt().coerceIn(20, 145)
            scratchPaint.color = if (isLight) {
                Color.argb(alpha, 245, 245, 240)
            } else {
                Color.argb(alpha, 15, 15, 15)
            }
            val drift = (random.nextFloat() - 0.5f) * minDim * 0.01f
            canvas.drawLine(x, yStart, x + drift, (yStart + length).coerceAtMost(height.toFloat()), scratchPaint)
        }

        // Micro dust specks & fibers
        val dustPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        repeat(dustCount) {
            val cx = random.nextFloat() * width
            val cy = random.nextFloat() * height
            val r = max(0.8f, minDim * (0.0008f + random.nextFloat() * 0.0022f))
            val alpha = ((70 + random.nextInt(125)) * intensity).roundToInt().coerceIn(35, 195)
            dustPaint.color = if (random.nextFloat() > 0.35f) {
                Color.argb(alpha, 248, 248, 244)
            } else {
                Color.argb(alpha, 12, 12, 12)
            }
            canvas.drawCircle(cx, cy, r, dustPaint)
        }
    }

    private fun drawQuartzDateStamp(
        canvas: Canvas,
        width: Int,
        height: Int,
        mode: DateStampMode,
        monochrome: Boolean
    ) {
        val dateText = formatDateStamp(mode)
        val textSize = max(18f, min(width, height) * 0.038f)
        val marginX = width * 0.055f
        val marginY = height * 0.055f

        val baseColor = if (monochrome) Color.rgb(245, 245, 240) else Color.rgb(255, 112, 24)
        val glowColor = if (monochrome) Color.argb(135, 255, 255, 255) else Color.argb(165, 255, 68, 0)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            this.textSize = textSize
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.14f
            color = baseColor
            setShadowLayer(textSize * 0.28f, 0f, 0f, glowColor)
        }

        canvas.drawText(dateText, width - marginX, height - marginY, paint)
    }

    fun formatDateStamp(mode: DateStampMode, nowMillis: Long = System.currentTimeMillis()): String {
        val date = Date(nowMillis)
        val monthDay = SimpleDateFormat("MM dd", Locale.US).format(date)
        return when (mode) {
            DateStampMode.OFF -> ""
            DateStampMode.RETRO_94 -> "'94 $monthDay"
            DateStampMode.TODAY -> {
                val yr = SimpleDateFormat("yy", Locale.US).format(date)
                "'$yr $monthDay"
            }
        }
    }

    private fun applyFrameBorder(
        photo: Bitmap,
        settings: AnalogEffectSettings,
        frameNumber: Int
    ): Bitmap {
        val pw = photo.width
        val ph = photo.height
        val frameTag = String.format(Locale.US, "%02dA", frameNumber.coerceIn(1, 99))

        return when (settings.frameBorder) {
            FrameBorderStyle.NONE -> photo
            FrameBorderStyle.FILM_35MM -> {
                val bandH = (min(pw, ph) * 0.13f).roundToInt().coerceAtLeast(36)
                val sidePad = (pw * 0.03f).roundToInt().coerceAtLeast(10)
                val totalW = pw + sidePad * 2
                val totalH = ph + bandH * 2
                val framed = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(framed)
                canvas.drawColor(Color.rgb(10, 10, 10))
                canvas.drawBitmap(photo, sidePad.toFloat(), bandH.toFloat(), null)

                // Sprocket holes top & bottom
                val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(244, 244, 240)
                    style = Paint.Style.FILL
                }
                val holeW = bandH * 0.44f
                val holeH = bandH * 0.36f
                val step = holeW * 2.05f
                var x = sidePad.toFloat()
                while (x + holeW < totalW - sidePad) {
                    val topRect = RectF(x, bandH * 0.22f, x + holeW, bandH * 0.22f + holeH)
                    canvas.drawRoundRect(topRect, holeH * 0.15f, holeH * 0.15f, holePaint)
                    val botY = totalH - bandH * 0.22f - holeH
                    val botRect = RectF(x, botY, x + holeW, botY + holeH)
                    canvas.drawRoundRect(botRect, holeH * 0.15f, holeH * 0.15f, holePaint)
                    x += step
                }

                // Edge film markings
                val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textSize = bandH * 0.24f
                    color = Color.rgb(235, 235, 228)
                    letterSpacing = 0.12f
                }
                canvas.drawText(
                    "KINO RAW ${settings.filmStock.code}  ISO ${settings.filmStock.iso}",
                    sidePad.toFloat(),
                    bandH * 0.86f,
                    markPaint
                )
                markPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(
                    "▸ $frameTag",
                    (totalW - sidePad).toFloat(),
                    (totalH - bandH * 0.68f),
                    markPaint
                )
                framed
            }
            FrameBorderStyle.INSTANT_PRINT -> {
                val side = (pw * 0.075f).roundToInt().coerceAtLeast(24)
                val bottom = (ph * 0.22f).roundToInt().coerceAtLeast(72)
                val totalW = pw + side * 2
                val totalH = ph + side + bottom
                val framed = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(framed)
                canvas.drawColor(Color.rgb(245, 245, 240))

                // Crisp neo-brutalist black frame around instant photo opening
                val borderPaint = Paint().apply {
                    color = Color.rgb(10, 10, 10)
                    style = Paint.Style.STROKE
                    strokeWidth = max(3f, pw * 0.005f)
                }
                canvas.drawBitmap(photo, side.toFloat(), side.toFloat(), null)
                canvas.drawRect(
                    side.toFloat(),
                    side.toFloat(),
                    (side + pw).toFloat(),
                    (side + ph).toFloat(),
                    borderPaint
                )

                val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textSize = bottom * 0.18f
                    color = Color.rgb(18, 18, 18)
                    letterSpacing = 0.10f
                }
                canvas.drawText(
                    "KINO // ${settings.filmStock.displayName}",
                    side.toFloat(),
                    (side + ph + bottom * 0.56f),
                    captionPaint
                )
                captionPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(
                    "NO.$frameTag",
                    (side + pw).toFloat(),
                    (side + ph + bottom * 0.56f),
                    captionPaint
                )
                framed
            }
            FrameBorderStyle.BRUTAL_PROOF -> {
                val pad = (pw * 0.06f).roundToInt().coerceAtLeast(22)
                val footer = (ph * 0.14f).roundToInt().coerceAtLeast(56)
                val totalW = pw + pad * 2
                val totalH = ph + pad + footer
                val framed = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(framed)
                canvas.drawColor(Color.WHITE)

                val stroke = max(4f, pw * 0.007f)
                val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(10, 10, 10)
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                }
                val fillInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(10, 10, 10)
                    style = Paint.Style.FILL
                }

                // Hard offset black shadow behind print inside proof sheet
                val shadowShift = stroke * 2.2f
                canvas.drawRect(
                    pad + shadowShift,
                    pad + shadowShift,
                    pad + pw + shadowShift,
                    pad + ph + shadowShift,
                    fillInk
                )
                canvas.drawBitmap(photo, pad.toFloat(), pad.toFloat(), null)
                canvas.drawRect(
                    pad.toFloat(),
                    pad.toFloat(),
                    (pad + pw).toFloat(),
                    (pad + ph).toFloat(),
                    inkPaint
                )
                // Outer brutalist sheet rule
                canvas.drawRect(
                    stroke / 2f,
                    stroke / 2f,
                    totalW - stroke / 2f,
                    totalH - stroke / 2f,
                    inkPaint
                )

                val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textSize = footer * 0.25f
                    color = Color.rgb(10, 10, 10)
                    letterSpacing = 0.08f
                }
                val textY = pad + ph + footer * 0.62f
                canvas.drawText(
                    "PROOF $frameTag // ${settings.filmStock.code} // GRAIN ${(settings.grainIntensity * 100).roundToInt()}%",
                    pad.toFloat(),
                    textY,
                    metaPaint
                )
                framed
            }
        }
    }
}
