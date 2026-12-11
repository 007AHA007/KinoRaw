package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.engine.AnalogPhotoProcessor
import com.example.model.AnalogEffectSettings
import com.example.model.DateStampMode
import com.example.model.FrameBorderStyle
import com.example.model.GridMode
import com.example.model.LightLeakStyle
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.random.Random

/**
 * Real-time GPU-friendly analog effect overlay rendered directly over the camera viewfinder.
 * Mirrors the atmospheric split-tone haze, halation glow, chunky 35mm grain, optical vignette,
 * light leaks, dust scratches, and glowing 7-segment LED quartz stamp of AnalogPhotoProcessor.
 */
@Composable
fun LiveAnalogViewfinderOverlay(
    settings: AnalogEffectSettings,
    gridMode: GridMode,
    modifier: Modifier = Modifier
) {
    var grainTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(settings.grainIntensity) {
        if (settings.grainIntensity > 0.05f) {
            while (true) {
                delay(85L)
                grainTick = (grainTick + 1) % 24
            }
        }
    }

    val stampText = remember(settings.dateStamp) {
        AnalogPhotoProcessor.formatDateStamp(settings.dateStamp)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Live Vintage Emulsion Wash & Halation Atmosphere
            if (settings.fadeLift > 0.05f) {
                val stock = settings.filmStock
                val hazeColor = if (stock.isMonochrome) {
                    Color(0xFFEBE8E0)
                } else if (stock.warmHalation) {
                    Color(0xFFFFC878)
                } else {
                    Color(0xFF9AC8D8)
                }
                drawRect(
                    color = hazeColor.copy(alpha = (settings.fadeLift * 0.14f).coerceIn(0f, 0.14f)),
                    blendMode = BlendMode.Screen
                )
            }

            if (settings.halationIntensity > 0.1f) {
                val haloColor = if (settings.filmStock.warmHalation) Color(0xFFFF7A24) else Color.White
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            haloColor.copy(alpha = settings.halationIntensity * 0.15f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = max(w, h) * 0.65f
                    ),
                    blendMode = BlendMode.Screen
                )
            }

            // 2. Live Optical Vignette
            if (settings.vignetteIntensity > 0.01f) {
                val edgeAlpha = (settings.vignetteIntensity * 0.86f).coerceIn(0f, 0.90f)
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.30f to Color.Transparent,
                            0.72f to Color.Black.copy(alpha = edgeAlpha * 0.42f),
                            1.0f to Color.Black.copy(alpha = edgeAlpha)
                        ),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = max(w, h) * 0.74f
                    )
                )
            }

            // 3. Live Analog Light Leaks
            if (settings.lightLeak != LightLeakStyle.NONE) {
                val a = settings.lightLeakIntensity.coerceIn(0.25f, 1f)
                when (settings.lightLeak) {
                    LightLeakStyle.NONE -> Unit
                    LightLeakStyle.SILVER_HALO -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.60f * a),
                                    Color.White.copy(alpha = 0.22f * a),
                                    Color.Transparent
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(w * 0.48f, h * 0.2f)
                            ),
                            blendMode = BlendMode.Screen
                        )
                    }
                    LightLeakStyle.WARM_EDGE -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFF3A0C).copy(alpha = 0.78f * a),
                                    Color(0xFFFF921A).copy(alpha = 0.44f * a),
                                    Color(0xFFFFD258).copy(alpha = 0.18f * a),
                                    Color.Transparent
                                ),
                                start = Offset(0f, h * 0.5f),
                                end = Offset(w * 0.54f, h * 0.42f)
                            ),
                            blendMode = BlendMode.Screen
                        )
                    }
                    LightLeakStyle.SOLAR_BURN -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFD75C).copy(alpha = 0.78f * a),
                                    Color(0xFFF23E34).copy(alpha = 0.44f * a),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.88f, h * 0.14f),
                                radius = max(w, h) * 0.70f
                            ),
                            blendMode = BlendMode.Screen
                        )
                    }
                    LightLeakStyle.PRISM_BLEED -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFFF2A5C).copy(alpha = 0.62f * a), Color.Transparent),
                                start = Offset(0f, 0f),
                                end = Offset(w * 0.50f, h * 0.52f)
                            ),
                            blendMode = BlendMode.Screen
                        )
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF1CD2E8).copy(alpha = 0.62f * a), Color.Transparent),
                                start = Offset(w, h),
                                end = Offset(w * 0.50f, h * 0.48f)
                            ),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }

            // 4. Live Clumped Moving 35mm Film Grain Specks
            if (settings.grainIntensity > 0.05f) {
                val rng = Random(grainTick * 1337 + 42)
                val dotCount = (settings.grainIntensity * 460).toInt().coerceAtLeast(50)
                val dotAlpha = (settings.grainIntensity * 0.36f).coerceAtMost(0.40f)
                val dotSize = 2.8f
                repeat(dotCount) {
                    val x = rng.nextFloat() * w
                    val y = rng.nextFloat() * h
                    val light = rng.nextBoolean()
                    drawRect(
                        color = if (light) Color.White.copy(alpha = dotAlpha) else Color.Black.copy(alpha = dotAlpha),
                        topLeft = Offset(x, y),
                        size = Size(dotSize, dotSize)
                    )
                }
            }

            // 5. Live Dust & Micro-Scratches Preview
            if (settings.dustScratches > 0.05f) {
                val rng = Random(9407 + (grainTick / 4))
                val lines = (settings.dustScratches * 5).toInt().coerceAtLeast(1)
                repeat(lines) {
                    val x = rng.nextFloat() * w
                    val y0 = rng.nextFloat() * h * 0.5f
                    val len = h * (0.20f + rng.nextFloat() * 0.50f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.30f * settings.dustScratches),
                        start = Offset(x, y0),
                        end = Offset(x, (y0 + len).coerceAtMost(h)),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            // 6. Mechanical Optical Viewfinder Framing Grid
            when (gridMode) {
                GridMode.OFF -> Unit
                GridMode.THIRDS -> {
                    val guideColor = Color.White.copy(alpha = 0.42f)
                    val sw = 1.dp.toPx()
                    drawLine(guideColor, Offset(w / 3f, 0f), Offset(w / 3f, h), sw)
                    drawLine(guideColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), sw)
                    drawLine(guideColor, Offset(0f, h / 3f), Offset(w, h / 3f), sw)
                    drawLine(guideColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), sw)
                }
                GridMode.CROSSHAIR -> {
                    val guideColor = Color.White.copy(alpha = 0.75f)
                    val cx = w / 2f
                    val cy = h / 2f
                    val arm = 22.dp.toPx()
                    val gap = 8.dp.toPx()
                    val sw = 1.5.dp.toPx()
                    drawLine(guideColor, Offset(cx - arm, cy), Offset(cx - gap, cy), sw)
                    drawLine(guideColor, Offset(cx + gap, cy), Offset(cx + arm, cy), sw)
                    drawLine(guideColor, Offset(cx, cy - arm), Offset(cx, cy - gap), sw)
                    drawLine(guideColor, Offset(cx, cy + gap), Offset(cx, cy + arm), sw)
                    drawRect(
                        color = guideColor,
                        topLeft = Offset(cx - 28.dp.toPx(), cy - 28.dp.toPx()),
                        size = Size(56.dp.toPx(), 56.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }

            // 7. Physical Frame Border Preview Cue
            if (settings.frameBorder == FrameBorderStyle.FILM_35MM) {
                val stripH = 14.dp.toPx()
                drawRect(Color.Black.copy(alpha = 0.85f), Offset.Zero, Size(w, stripH))
                drawRect(Color.Black.copy(alpha = 0.85f), Offset(0f, h - stripH), Size(w, stripH))
                val holeW = 8.dp.toPx()
                val holeH = 6.dp.toPx()
                var x = 8.dp.toPx()
                while (x + holeW < w) {
                    drawRect(Color.White.copy(alpha = 0.85f), Offset(x, 4.dp.toPx()), Size(holeW, holeH))
                    drawRect(Color.White.copy(alpha = 0.85f), Offset(x, h - stripH + 4.dp.toPx()), Size(holeW, holeH))
                    x += 18.dp.toPx()
                }
            } else if (settings.frameBorder == FrameBorderStyle.INSTANT_PRINT || settings.frameBorder == FrameBorderStyle.BRUTAL_PROOF) {
                val frameColor = Color.White.copy(alpha = 0.9f)
                val borderW = 8.dp.toPx()
                val bottomW = 24.dp.toPx()
                drawRect(frameColor, Offset.Zero, Size(w, borderW))
                drawRect(frameColor, Offset.Zero, Size(borderW, h))
                drawRect(frameColor, Offset(w - borderW, 0f), Size(borderW, h))
                drawRect(frameColor, Offset(0f, h - bottomW), Size(w, bottomW))
            }

            // 8. Corner Registration L-Brackets
            val bracketLen = 14.dp.toPx()
            val inset = 10.dp.toPx()
            val bStroke = 2.dp.toPx()
            val bColor = Color.White.copy(alpha = 0.85f)
            drawLine(bColor, Offset(inset, inset), Offset(inset + bracketLen, inset), bStroke)
            drawLine(bColor, Offset(inset, inset), Offset(inset, inset + bracketLen), bStroke)
            drawLine(bColor, Offset(w - inset - bracketLen, inset), Offset(w - inset, inset), bStroke)
            drawLine(bColor, Offset(w - inset, inset), Offset(w - inset, inset + bracketLen), bStroke)
            drawLine(bColor, Offset(inset, h - inset), Offset(inset + bracketLen, h - inset), bStroke)
            drawLine(bColor, Offset(inset, h - inset - bracketLen), Offset(inset, h - inset), bStroke)
            drawLine(bColor, Offset(w - inset - bracketLen, h - inset), Offset(w - inset, h - inset), bStroke)
            drawLine(bColor, Offset(w - inset, h - inset - bracketLen), Offset(w - inset, h - inset), bStroke)

            // 9. Live Glowing 7-Segment LED Quartz Date Stamp Preview
            if (settings.dateStamp != DateStampMode.OFF && stampText.isNotEmpty()) {
                drawLiveLedStamp(
                    text = stampText,
                    monochrome = settings.filmStock.isMonochrome,
                    bottomOffsetPx = if (settings.frameBorder != FrameBorderStyle.NONE) 32.dp.toPx() else 16.dp.toPx()
                )
            }
        }
    }
}

private fun DrawScope.drawLiveLedStamp(
    text: String,
    monochrome: Boolean,
    bottomOffsetPx: Float
) {
    val digitH = 14.dp.toPx()
    val digitW = digitH * 0.56f
    val stroke = 2.dp.toPx()
    val gap = digitW * 0.34f
    val spaceW = digitW * 0.65f
    val marginX = 16.dp.toPx()

    var totalW = 0f
    text.forEach { ch ->
        totalW += when (ch) {
            ' ' -> spaceW
            '\'' -> digitW * 0.32f
            else -> digitW + gap
        }
    }
    val startX = size.width - marginX - totalW
    val topY = size.height - bottomOffsetPx - digitH

    val layers = listOf(
        Pair(if (monochrome) Color.White.copy(alpha = 0.35f) else Color(0xFFFF3000).copy(alpha = 0.45f), stroke * 2.4f),
        Pair(if (monochrome) Color(0xFFF5F5EE) else Color(0xFFFF7616), stroke),
        Pair(if (monochrome) Color.White else Color(0xFFFFD482), stroke * 0.45f)
    )

    val masks = intArrayOf(
        0b0111111, 0b0000110, 0b1011011, 0b1001111, 0b1100110,
        0b1101101, 0b1111101, 0b0000111, 0b1111111, 0b1101111
    )

    for ((color, sw) in layers) {
        var cx = startX
        text.forEach { ch ->
            when (ch) {
                ' ' -> cx += spaceW
                '\'' -> {
                    drawLine(
                        color = color,
                        start = Offset(cx + digitW * 0.14f, topY),
                        end = Offset(cx + digitW * 0.08f, topY + digitH * 0.28f),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                    cx += digitW * 0.32f
                }
                in '0'..'9' -> {
                    val mask = masks[ch - '0']
                    val midY = topY + digitH * 0.5f
                    val inset = digitW * 0.12f
                    val slant = digitW * 0.08f
                    if ((mask and 1) != 0) drawLine(color, Offset(cx + inset + slant, topY), Offset(cx + digitW - inset + slant, topY), sw, StrokeCap.Round)
                    if ((mask and 2) != 0) drawLine(color, Offset(cx + digitW + slant, topY + inset), Offset(cx + digitW + slant * 0.5f, midY - inset), sw, StrokeCap.Round)
                    if ((mask and 4) != 0) drawLine(color, Offset(cx + digitW + slant * 0.5f, midY + inset), Offset(cx + digitW, topY + digitH - inset), sw, StrokeCap.Round)
                    if ((mask and 8) != 0) drawLine(color, Offset(cx + inset, topY + digitH), Offset(cx + digitW - inset, topY + digitH), sw, StrokeCap.Round)
                    if ((mask and 16) != 0) drawLine(color, Offset(cx + slant * 0.5f, midY + inset), Offset(cx, topY + digitH - inset), sw, StrokeCap.Round)
                    if ((mask and 32) != 0) drawLine(color, Offset(cx + slant, topY + inset), Offset(cx + slant * 0.5f, midY - inset), sw, StrokeCap.Round)
                    if ((mask and 64) != 0) drawLine(color, Offset(cx + inset + slant * 0.5f, midY), Offset(cx + digitW - inset + slant * 0.5f, midY), sw, StrokeCap.Round)
                    cx += digitW + gap
                }
                else -> cx += digitW * 0.5f
            }
        }
    }
}
