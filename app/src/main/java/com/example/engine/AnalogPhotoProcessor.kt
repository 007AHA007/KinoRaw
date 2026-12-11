package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Authentic analog film darkroom processor.
 * Combines vintage lens softness, RGB chromatic aberration, highlight halation bloom,
 * non-linear film S-curve & split-tone LUTs, resolution-scaled clumped silver-halide grain,
 * heavy optical vignette, multi-layered chemical light leaks, film dust & hairs,
 * glowing 1990s 7-segment quartz LED date stamps, and physical film borders.
 */
object AnalogPhotoProcessor {

    fun processBitmap(
        source: Bitmap,
        settings: AnalogEffectSettings,
        frameNumber: Int = 1,
        maxEdgePx: Int = 1800,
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

        // 1. Base color pass with vintage lens micro-softening (removes harsh smartphone oversharpening)
        val matrixValues = FilmStock.buildCombinedMatrixValues(
            base = settings.filmStock.colorMatrixValues,
            contrastBoost = settings.contrastBoost,
            fadeLift = settings.fadeLift * 0.45f // Rest of matte lift happens in non-linear LUT toe!
        )
        val colorPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(matrixValues))
        }
        canvas.drawBitmap(scaled, 0f, 0f, colorPaint)

        // Subtle vintage plastic/glass lens softness blend
        val softScale = 0.42f
        val softW = max(1, (width * softScale).roundToInt())
        val softH = max(1, (height * softScale).roundToInt())
        val softSmall = Bitmap.createScaledBitmap(output, softW, softH, true)
        val softUp = Bitmap.createScaledBitmap(softSmall, width, height, true)
        softSmall.recycle()
        val softPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (52 + (settings.halationIntensity * 48f).roundToInt()).coerceIn(45, 115)
        }
        canvas.drawBitmap(softUp, 0f, 0f, softPaint)
        softUp.recycle()

        if (scaled !== source) {
            scaled.recycle()
        }

        // 2. Highlight Halation & Vintage Film Bloom (glowing red-orange/silver film halo around highlights!)
        if (settings.halationIntensity > 0.05f) {
            applyFilmHalationBloom(output, canvas, settings.halationIntensity, settings.filmStock.warmHalation)
        }

        // 3. Combined Pixel Pass:
        //    - Radial RGB Chromatic Aberration (vintage lens color fringing at edges)
        //    - Non-linear Film S-Curve + Matte Shadow Toe + Highlight Roll-off
        //    - Authentic Split-Toning (shadow color cast vs highlight color cast)
        //    - Resolution-scaled Clumped Silver-Halide Film Grain (visible on modern high-DPI screens!)
        applyEmulsionLutFringingAndGrain(
            bitmap = output,
            settings = settings,
            seed = seed
        )

        // 4. Deep Optical Lens Vignette (with subtle warm/dark mechanical corner falloff)
        if (settings.vignetteIntensity > 0.01f) {
            drawOpticalVignette(canvas, width, height, settings.vignetteIntensity)
        }

        // 5. Multi-Layered Chemical Light Leaks
        if (settings.lightLeak != LightLeakStyle.NONE && settings.lightLeakIntensity > 0.01f) {
            drawLightLeak(canvas, width, height, settings.lightLeak, settings.lightLeakIntensity)
        }

        // 6. Film Dust, Micro-Hairs & Transport Scratches
        if (settings.dustScratches > 0.01f) {
            drawDustAndScratches(canvas, width, height, settings.dustScratches, seed)
        }

        // 7. Authentic 1990s Point-and-Shoot Glowing 7-Segment LED Quartz Date Stamp
        if (settings.dateStamp != DateStampMode.OFF) {
            drawSevenSegmentQuartzStamp(
                canvas = canvas,
                width = width,
                height = height,
                mode = settings.dateStamp,
                monochrome = settings.filmStock.isMonochrome
            )
        }

        // 8. Physical Film Frame Border
        return if (settings.frameBorder != FrameBorderStyle.NONE) {
            val framed = applyFrameBorder(output, settings, frameNumber)
            output.recycle()
            framed
        } else {
            output
        }
    }

    /**
     * Extracts bright highlights into a low-res tinted buffer and blends it back with SCREEN mode,
     * replicating genuine 35mm film halation (warm amber-red glow on color stock, dreamy silver bloom on B&W).
     */
    private fun applyFilmHalationBloom(
        source: Bitmap,
        targetCanvas: Canvas,
        intensity: Float,
        warmHalation: Boolean
    ) {
        val w = source.width
        val h = source.height
        val bw = max(32, w / 14)
        val bh = max(32, h / 14)
        val small = Bitmap.createScaledBitmap(source, bw, bh, true)
        val pixels = IntArray(bw * bh)
        small.getPixels(pixels, 0, bw, 0, 0, bw, bh)

        val threshold = 165
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val luma = (r * 3 + g * 6 + b) / 10
            if (luma <= threshold) {
                pixels[i] = 0xFF000000.toInt()
            } else {
                val excess = ((luma - threshold) * 255 / (255 - threshold)).coerceIn(0, 255)
                if (warmHalation) {
                    // Red-amber emulsion halation (Cinestill / Kodak glow)
                    val hr = excess
                    val hg = (excess * 0.44f).roundToInt()
                    val hb = (excess * 0.12f).roundToInt()
                    pixels[i] = (0xFF shl 24) or (hr shl 16) or (hg shl 8) or hb
                } else {
                    // Silver gelatin white highlight bloom
                    val hv = (excess * 0.85f).roundToInt()
                    pixels[i] = (0xFF shl 24) or (hv shl 16) or (hv shl 8) or hv
                }
            }
        }
        small.setPixels(pixels, 0, bw, 0, 0, bw, bh)

        // Two-stage downsample blur for creamy optical falloff
        val blur1 = Bitmap.createScaledBitmap(small, max(16, bw / 2), max(16, bh / 2), true)
        small.recycle()
        val bloom = Bitmap.createScaledBitmap(blur1, w, h, true)
        blur1.recycle()

        val bloomPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            alpha = (intensity.coerceIn(0f, 1f) * 185f).roundToInt().coerceIn(0, 210)
        }
        targetCanvas.drawBitmap(bloom, 0f, 0f, bloomPaint)
        bloom.recycle()
    }

    /**
     * Single high-speed pixel pass applying:
     * 1. Radial RGB chromatic aberration (vintage lens edge fringing)
     * 2. Per-channel film S-curve + matte lifted black toe + rolled-off creamy whites
     * 3. Shadow / highlight split-toning
     * 4. Resolution-proportional clumped organic silver-halide grain
     */
    private fun applyEmulsionLutFringingAndGrain(
        bitmap: Bitmap,
        settings: AnalogEffectSettings,
        seed: Long
    ) {
        val width = bitmap.width
        val height = bitmap.height
        val srcPixels = IntArray(width * height)
        bitmap.getPixels(srcPixels, 0, width, 0, 0, width, height)
        val dstPixels = IntArray(width * height)

        val stock = settings.filmStock
        val fade = settings.fadeLift.coerceIn(0f, 1f)
        val sCurve = stock.sCurveStrength.coerceIn(0f, 1f)

        // Build 256-entry non-linear film tone curve LUT (matte toe + punchy midtone S-curve + soft shoulder)
        val curveLut = IntArray(256)
        val blackFloor = (fade * 38f).roundToInt() // Genuine faded vintage print black floor
        val whiteCeiling = (255f - fade * 16f).roundToInt() // Creamy vintage paper highlights (not harsh 255)
        for (v in 0..255) {
            val norm = v / 255f
            // Smooth cosine S-curve blended with linear
            val sShaped = (0.5f - 0.5f * cos(norm * PI).toFloat())
            val blended = norm * (1f - sCurve * 0.65f) + sShaped * (sCurve * 0.65f)
            val mapped = blackFloor + blended * (whiteCeiling - blackFloor)
            curveLut[v] = mapped.roundToInt().coerceIn(0, 255)
        }

        // Precompute split-tone offsets by luminance (0..255)
        val splitR = IntArray(256)
        val splitG = IntArray(256)
        val splitB = IntArray(256)
        for (l in 0..255) {
            val t = l / 255f
            val shadowW = (1f - t) * (1f - t)
            val highW = t * t
            splitR[l] = ((stock.shadowTintR * shadowW + stock.highlightTintR * highW) * 82f).roundToInt()
            splitG[l] = ((stock.shadowTintG * shadowW + stock.highlightTintG * highW) * 82f).roundToInt()
            splitB[l] = ((stock.shadowTintB * shadowW + stock.highlightTintB * highW) * 82f).roundToInt()
        }

        // Chromatic aberration horizontal edge shift (scaled to image width)
        val maxShift = if (settings.chromaticAberration > 0.02f && !stock.isMonochrome) {
            max(1, (width * 0.0048f * settings.chromaticAberration).roundToInt())
        } else {
            0
        }

        // Resolution-scaled clumped film grain grid (2x2 or 3x3 organic grain clusters so grain is visibly tactile!)
        val grainBlock = max(1, (max(width, height) / 560f).roundToInt()).coerceIn(1, 3)
        val gw = (width + grainBlock - 1) / grainBlock
        val gh = (height + grainBlock - 1) / grainBlock
        val grainAmp = (settings.grainIntensity.coerceIn(0f, 1f) * 84f).roundToInt()
        val grainField = if (grainAmp > 1) {
            IntArray(gw * gh).also { field ->
                var rng = seed xor 0x5DEECE66DL
                if (rng == 0L) rng = 0x9E3779B97F4A7C15UL.toLong()
                val half = grainAmp / 2
                for (i in field.indices) {
                    // Sum of 2 uniform samples -> triangular Gaussian-like organic film grain distribution
                    rng = rng xor (rng shl 13); rng = rng xor (rng ushr 7); rng = rng xor (rng shl 17)
                    val n1 = ((rng and 0xFF).toInt() * grainAmp) shr 8
                    rng = rng xor (rng shl 13); rng = rng xor (rng ushr 7); rng = rng xor (rng shl 17)
                    val n2 = ((rng and 0xFF).toInt() * grainAmp) shr 8
                    field[i] = ((n1 + n2) shr 1) - half
                }
            }
        } else {
            null
        }

        val sat = stock.saturationScale
        val cx = width * 0.5f

        for (y in 0 until height) {
            val rowOff = y * width
            val gyOff = (y / grainBlock) * gw

            for (x in 0 until width) {
                val idx = rowOff + x

                // Radial edge chromatic aberration (shifts Red outward, Blue inward near frame edges)
                val rRaw: Int
                val gRaw: Int
                val bRaw: Int
                if (maxShift > 0) {
                    val edgeFactor = abs((x - cx) / cx)
                    val shift = (edgeFactor * edgeFactor * maxShift).roundToInt()
                    val rx = (x + shift).coerceIn(0, width - 1)
                    val bx = (x - shift).coerceIn(0, width - 1)
                    rRaw = (srcPixels[rowOff + rx] shr 16) and 0xFF
                    gRaw = (srcPixels[idx] shr 8) and 0xFF
                    bRaw = srcPixels[rowOff + bx] and 0xFF
                } else {
                    val c = srcPixels[idx]
                    rRaw = (c shr 16) and 0xFF
                    gRaw = (c shr 8) and 0xFF
                    bRaw = c and 0xFF
                }

                // Apply film S-curve & faded matte toe/shoulder LUT
                var r = curveLut[rRaw]
                var g = curveLut[gRaw]
                var b = curveLut[bRaw]

                // Vintage saturation adjustment (faded 70s/80s stocks vs vivid cross-pro)
                val luma = ((r * 3 + g * 6 + b) / 10).coerceIn(0, 255)
                if (!stock.isMonochrome && abs(sat - 1f) > 0.01f) {
                    r = (luma + ((r - luma) * sat)).roundToInt().coerceIn(0, 255)
                    g = (luma + ((g - luma) * sat)).roundToInt().coerceIn(0, 255)
                    b = (luma + ((b - luma) * sat)).roundToInt().coerceIn(0, 255)
                }

                // Split-tone cast (cool shadows / warm creamy highlights)
                r = (r + splitR[luma]).coerceIn(0, 255)
                g = (g + splitG[luma]).coerceIn(0, 255)
                b = (b + splitB[luma]).coerceIn(0, 255)

                // Organic clumped silver-halide grain (strongest in shadows & midtones like real film)
                if (grainField != null) {
                    val baseNoise = grainField[gyOff + (x / grainBlock)]
                    val midWeight = 255 - abs(luma - 118)
                    val weighted = (baseNoise * (155 + (midWeight shr 1))) shr 8
                    if (stock.isMonochrome) {
                        r = (r + weighted).coerceIn(0, 255)
                        g = (g + weighted).coerceIn(0, 255)
                        b = (b + weighted).coerceIn(0, 255)
                    } else {
                        val tintJitter = (baseNoise shr 2)
                        r = (r + weighted + (tintJitter shr 1)).coerceIn(0, 255)
                        g = (g + weighted).coerceIn(0, 255)
                        b = (b + weighted - (tintJitter shr 1)).coerceIn(0, 255)
                    }
                }

                dstPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        bitmap.setPixels(dstPixels, 0, width, 0, 0, width, height)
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

    private fun drawOpticalVignette(
        canvas: Canvas,
        width: Int,
        height: Int,
        intensity: Float
    ) {
        val cx = width * 0.5f
        val cy = height * 0.5f
        val radius = max(width, height) * 0.74f
        val edgeAlpha = (intensity.coerceIn(0f, 1f) * 235f).roundToInt().coerceIn(0, 242)
        val midAlpha = (edgeAlpha * 0.44f).roundToInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                radius,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(midAlpha, 8, 6, 4),
                    Color.argb(edgeAlpha, 4, 3, 2)
                ),
                floatArrayOf(0.32f, 0.72f, 1.0f),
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
                val a1 = (195 * alphaScale).roundToInt()
                val a2 = (85 * alphaScale).roundToInt()
                paint.shader = LinearGradient(
                    0f, 0f, w * 0.48f, h * 0.14f,
                    intArrayOf(
                        Color.argb(a1, 250, 250, 244),
                        Color.argb(a2, 225, 225, 218),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.36f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)

                val a3 = (150 * alphaScale).roundToInt()
                paint.shader = RadialGradient(
                    w * 0.94f, h * 0.86f, max(w, h) * 0.44f,
                    intArrayOf(Color.argb(a3, 255, 255, 252), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.WARM_EDGE -> {
                // Authentic 35mm back-door film seal red-orange vertical burn band
                val a1 = (230 * alphaScale).roundToInt()
                val a2 = (145 * alphaScale).roundToInt()
                val a3 = (65 * alphaScale).roundToInt()
                paint.shader = LinearGradient(
                    0f, h * 0.5f, w * 0.54f, h * 0.42f,
                    intArrayOf(
                        Color.argb(a1, 255, 58, 12),
                        Color.argb(a2, 255, 146, 26),
                        Color.argb(a3, 255, 210, 88),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.28f, 0.62f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)

                // Secondary subtle lower-right ember flare
                paint.shader = RadialGradient(
                    w * 0.96f, h * 0.72f, max(w, h) * 0.36f,
                    intArrayOf(Color.argb((120 * alphaScale).roundToInt(), 255, 84, 24), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.SOLAR_BURN -> {
                val a1 = (230 * alphaScale).roundToInt()
                val a2 = (140 * alphaScale).roundToInt()
                paint.shader = RadialGradient(
                    w * 0.88f, h * 0.14f, max(w, h) * 0.72f,
                    intArrayOf(
                        Color.argb(a1, 255, 215, 92),
                        Color.argb(a2, 242, 62, 52),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.42f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.PRISM_BLEED -> {
                val a1 = (195 * alphaScale).roundToInt()
                paint.shader = LinearGradient(
                    0f, 0f, w * 0.52f, h * 0.52f,
                    intArrayOf(Color.argb(a1, 255, 42, 92), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)

                paint.shader = LinearGradient(
                    w, h, w * 0.48f, h * 0.48f,
                    intArrayOf(Color.argb(a1, 28, 210, 232), Color.TRANSPARENT),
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
        val scratchCount = (intensity * 10f).roundToInt().coerceAtLeast(2)
        val dustCount = (intensity * 68f).roundToInt().coerceAtLeast(8)
        val fiberCount = (intensity * 6f).roundToInt().coerceAtLeast(1)

        val scratchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.1f, minDim * 0.0016f)
        }

        // Hairline vertical film transport scratches
        repeat(scratchCount) {
            val x = random.nextFloat() * width
            val yStart = random.nextFloat() * height * 0.55f
            val length = height * (0.18f + random.nextFloat() * 0.62f)
            val isLight = random.nextFloat() > 0.3f
            val alpha = ((65 + random.nextInt(115)) * intensity).roundToInt().coerceIn(30, 180)
            scratchPaint.color = if (isLight) {
                Color.argb(alpha, 248, 245, 238)
            } else {
                Color.argb(alpha, 12, 12, 12)
            }
            val drift = (random.nextFloat() - 0.5f) * minDim * 0.008f
            canvas.drawLine(x, yStart, x + drift, (yStart + length).coerceAtMost(height.toFloat()), scratchPaint)
        }

        // Tiny curved organic darkroom dust fibers
        val fiberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, minDim * 0.0014f)
            strokeCap = Paint.Cap.ROUND
        }
        repeat(fiberCount) {
            val fx = random.nextFloat() * width
            val fy = random.nextFloat() * height
            val len = minDim * (0.014f + random.nextFloat() * 0.025f)
            val alpha = ((90 + random.nextInt(110)) * intensity).roundToInt().coerceIn(45, 200)
            fiberPaint.color = Color.argb(alpha, 246, 244, 236)
            val path = Path().apply {
                moveTo(fx, fy)
                quadTo(
                    fx + (random.nextFloat() - 0.5f) * len,
                    fy + (random.nextFloat() - 0.5f) * len,
                    fx + (random.nextFloat() - 0.5f) * len * 1.4f,
                    fy + (random.nextFloat() - 0.5f) * len * 1.4f
                )
            }
            canvas.drawPath(path, fiberPaint)
        }

        // Micro dust specks
        val dustPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        repeat(dustCount) {
            val cx = random.nextFloat() * width
            val cy = random.nextFloat() * height
            val r = max(1.0f, minDim * (0.0009f + random.nextFloat() * 0.0028f))
            val alpha = ((85 + random.nextInt(135)) * intensity).roundToInt().coerceIn(45, 220)
            dustPaint.color = if (random.nextFloat() > 0.30f) {
                Color.argb(alpha, 248, 246, 240)
            } else {
                Color.argb(alpha, 14, 12, 10)
            }
            canvas.drawCircle(cx, cy, r, dustPaint)
        }
    }

    /**
     * Draws authentic 1990s 35mm point-and-shoot glowing 7-segment LED quartz date characters
     * (like Olympus Mju / Contax T2 / Yashica T4) with warm red-orange phosphor halation.
     */
    private fun drawSevenSegmentQuartzStamp(
        canvas: Canvas,
        width: Int,
        height: Int,
        mode: DateStampMode,
        monochrome: Boolean
    ) {
        val text = formatDateStamp(mode)
        if (text.isEmpty()) return

        val minDim = min(width, height).toFloat()
        val digitH = max(20f, minDim * 0.042f)
        val digitW = digitH * 0.56f
        val stroke = max(2.2f, digitH * 0.135f)
        val gap = digitW * 0.34f
        val spaceW = digitW * 0.65f
        val marginX = width * 0.055f
        val marginY = height * 0.055f

        var totalW = 0f
        text.forEach { ch ->
            totalW += when (ch) {
                ' ' -> spaceW
                '\'' -> digitW * 0.32f
                else -> digitW + gap
            }
        }
        val startX = width - marginX - totalW
        val topY = height - marginY - digitH

        val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = stroke * 2.5f
            color = if (monochrome) Color.argb(95, 255, 255, 255) else Color.argb(120, 255, 48, 0)
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = stroke
            color = if (monochrome) Color.rgb(245, 245, 238) else Color.rgb(255, 118, 22)
        }
        val hotCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = stroke * 0.45f
            color = if (monochrome) Color.WHITE else Color.rgb(255, 212, 130)
        }

        // Draw 3 layers (phosphor halo -> LED orange -> hot inner filament)
        for (paint in listOf(outerGlowPaint, corePaint, hotCorePaint)) {
            var cursorX = startX
            text.forEach { ch ->
                when (ch) {
                    ' ' -> cursorX += spaceW
                    '\'' -> {
                        canvas.drawLine(
                            cursorX + digitW * 0.14f,
                            topY,
                            cursorX + digitW * 0.08f,
                            topY + digitH * 0.28f,
                            paint
                        )
                        cursorX += digitW * 0.32f
                    }
                    in '0'..'9' -> {
                        drawLedDigit(canvas, ch - '0', cursorX, topY, digitW, digitH, paint)
                        cursorX += digitW + gap
                    }
                    else -> cursorX += digitW * 0.5f
                }
            }
        }
    }

    private fun drawLedDigit(
        canvas: Canvas,
        digit: Int,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        paint: Paint
    ) {
        // Segment bitmask: A(top)=1, B(top-right)=2, C(bot-right)=4, D(bot)=8, E(bot-left)=16, F(top-left)=32, G(mid)=64
        val masks = intArrayOf(
            0b0111111, // 0
            0b0000110, // 1
            0b1011011, // 2
            0b1001111, // 3
            0b1100110, // 4
            0b1101101, // 5
            0b1111101, // 6
            0b0000111, // 7
            0b1111111, // 8
            0b1101111  // 9
        )
        val mask = masks[digit.coerceIn(0, 9)]
        val midY = y + h * 0.5f
        val inset = w * 0.12f
        val slant = w * 0.08f // Subtle classic italic LED slant!

        if ((mask and 1) != 0) canvas.drawLine(x + inset + slant, y, x + w - inset + slant, y, paint) // A
        if ((mask and 2) != 0) canvas.drawLine(x + w + slant, y + inset, x + w + slant * 0.5f, midY - inset, paint) // B
        if ((mask and 4) != 0) canvas.drawLine(x + w + slant * 0.5f, midY + inset, x + w, y + h - inset, paint) // C
        if ((mask and 8) != 0) canvas.drawLine(x + inset, y + h, x + w - inset, y + h, paint) // D
        if ((mask and 16) != 0) canvas.drawLine(x + slant * 0.5f, midY + inset, x, y + h - inset, paint) // E
        if ((mask and 32) != 0) canvas.drawLine(x + slant, y + inset, x + slant * 0.5f, midY - inset, paint) // F
        if ((mask and 64) != 0) canvas.drawLine(x + inset + slant * 0.5f, midY, x + w - inset + slant * 0.5f, midY, paint) // G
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

                val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textSize = bandH * 0.24f
                    color = Color.rgb(235, 220, 175)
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
                canvas.drawColor(Color.rgb(245, 243, 236))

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
                    color = Color.rgb(22, 22, 22)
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
