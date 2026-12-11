package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AnalogPhotoProcessor
import com.example.model.AnalogEffectSettings
import com.example.model.DateStampMode
import com.example.model.FrameBorderStyle
import com.example.model.GridMode
import com.example.model.LightLeakStyle
import com.example.ui.theme.QuartzStampAmber
import com.example.ui.theme.SpaceMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.random.Random

/**
 * Real-time GPU-friendly analog effect overlay rendered directly over the camera viewfinder.
 * Mirrors the exact visual vocabulary of AnalogPhotoProcessor at smooth 60fps.
 */
@Composable
fun LiveAnalogViewfinderOverlay(
    settings: AnalogEffectSettings,
    gridMode: GridMode,
    modifier: Modifier = Modifier
) {
    // Subtle grain shimmer ticker for authentic moving 35mm cinema grain in live preview
    var grainTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(settings.grainIntensity) {
        if (settings.grainIntensity > 0.05f) {
            while (true) {
                delay(90L)
                grainTick = (grainTick + 1) % 24
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Live Optical Vignette
            if (settings.vignetteIntensity > 0.01f) {
                val edgeAlpha = (settings.vignetteIntensity * 0.78f).coerceIn(0f, 0.85f)
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.38f to Color.Transparent,
                            0.76f to Color.Black.copy(alpha = edgeAlpha * 0.38f),
                            1.0f to Color.Black.copy(alpha = edgeAlpha)
                        ),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = max(w, h) * 0.75f
                    )
                )
            }

            // 2. Live Analog Light Leaks
            if (settings.lightLeak != LightLeakStyle.NONE) {
                val a = settings.lightLeakIntensity.coerceIn(0.2f, 1f)
                when (settings.lightLeak) {
                    LightLeakStyle.NONE -> Unit
                    LightLeakStyle.SILVER_HALO -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f * a),
                                    Color.White.copy(alpha = 0.18f * a),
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
                                    Color(0xFFFF4810).copy(alpha = 0.70f * a),
                                    Color(0xFFFFA224).copy(alpha = 0.35f * a),
                                    Color.Transparent
                                ),
                                start = Offset(0f, h * 0.5f),
                                end = Offset(w * 0.52f, h * 0.45f)
                            ),
                            blendMode = BlendMode.Screen
                        )
                    }
                    LightLeakStyle.SOLAR_BURN -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFC84B).copy(alpha = 0.72f * a),
                                    Color(0xFFF03A48).copy(alpha = 0.38f * a),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.88f, h * 0.14f),
                                radius = max(w, h) * 0.65f
                            ),
                            blendMode = BlendMode.Screen
                        )
                    }
                    LightLeakStyle.PRISM_BLEED -> {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFFF325F).copy(alpha = 0.55f * a), Color.Transparent),
                                start = Offset(0f, 0f),
                                end = Offset(w * 0.45f, h * 0.5f)
                            ),
                            blendMode = BlendMode.Screen
                        )
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF28CDE1).copy(alpha = 0.55f * a), Color.Transparent),
                                start = Offset(w, h),
                                end = Offset(w * 0.55f, h * 0.5f)
                            ),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }

            // 3. Live Animated Film Grain Specks
            if (settings.grainIntensity > 0.05f) {
                val rng = Random(grainTick * 1337 + 42)
                val dotCount = (settings.grainIntensity * 320).toInt().coerceAtLeast(30)
                val dotAlpha = (settings.grainIntensity * 0.28f).coerceAtMost(0.32f)
                repeat(dotCount) {
                    val x = rng.nextFloat() * w
                    val y = rng.nextFloat() * h
                    val light = rng.nextBoolean()
                    drawRect(
                        color = if (light) Color.White.copy(alpha = dotAlpha) else Color.Black.copy(alpha = dotAlpha),
                        topLeft = Offset(x, y),
                        size = Size(2.2f, 2.2f)
                    )
                }
            }

            // 4. Live Dust & Micro-Scratches Preview
            if (settings.dustScratches > 0.05f) {
                val rng = Random(9407 + (grainTick / 4))
                val lines = (settings.dustScratches * 4).toInt().coerceAtLeast(1)
                repeat(lines) {
                    val x = rng.nextFloat() * w
                    val y0 = rng.nextFloat() * h * 0.5f
                    val len = h * (0.18f + rng.nextFloat() * 0.45f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.25f * settings.dustScratches),
                        start = Offset(x, y0),
                        end = Offset(x, (y0 + len).coerceAtMost(h)),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            // 5. Mechanical Optical Viewfinder Framing Grid
            when (gridMode) {
                GridMode.OFF -> Unit
                GridMode.THIRDS -> {
                    val guideColor = Color.White.copy(alpha = 0.45f)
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
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    )
                }
            }

            // 6. Subtle Border Preview Cue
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

            // 7. Viewfinder Corner Registration L-Brackets
            val bracketLen = 14.dp.toPx()
            val inset = 10.dp.toPx()
            val bStroke = 2.dp.toPx()
            val bColor = Color.White.copy(alpha = 0.85f)
            // Top-left
            drawLine(bColor, Offset(inset, inset), Offset(inset + bracketLen, inset), bStroke)
            drawLine(bColor, Offset(inset, inset), Offset(inset, inset + bracketLen), bStroke)
            // Top-right
            drawLine(bColor, Offset(w - inset - bracketLen, inset), Offset(w - inset, inset), bStroke)
            drawLine(bColor, Offset(w - inset, inset), Offset(w - inset, inset + bracketLen), bStroke)
            // Bottom-left
            drawLine(bColor, Offset(inset, h - inset), Offset(inset + bracketLen, h - inset), bStroke)
            drawLine(bColor, Offset(inset, h - inset - bracketLen), Offset(inset, h - inset), bStroke)
            // Bottom-right
            drawLine(bColor, Offset(w - inset - bracketLen, h - inset), Offset(w - inset, h - inset), bStroke)
            drawLine(bColor, Offset(w - inset, h - inset - bracketLen), Offset(w - inset, h - inset), bStroke)
        }

        // 8. Live Quartz Date Stamp Preview
        if (settings.dateStamp != DateStampMode.OFF) {
            val stamp = remember(settings.dateStamp) {
                AnalogPhotoProcessor.formatDateStamp(settings.dateStamp)
            }
            Text(
                text = stamp,
                style = TextStyle(
                    fontFamily = SpaceMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.6.sp
                ),
                color = if (settings.filmStock.isMonochrome) Color(0xFFF5F5F0) else QuartzStampAmber,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = if (settings.frameBorder != FrameBorderStyle.NONE) 30.dp else 14.dp
                    )
            )
        }
    }
}
