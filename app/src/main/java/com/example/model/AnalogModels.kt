package com.example.model

import androidx.compose.ui.graphics.ColorMatrix

/**
 * Defines authentic analog film emulsion curves, split-toning, halation glow,
 * lens chromatic aberration, and color matrices for both live GPU preview
 * and full darkroom print development.
 */
enum class FilmStock(
    val code: String,
    val displayName: String,
    val iso: Int,
    val toneTag: String,
    val isMonochrome: Boolean,
    val defaultGrain: Float,
    val defaultVignette: Float,
    val defaultFade: Float,
    val defaultHalation: Float,
    val defaultChromatic: Float,
    val defaultLightLeak: LightLeakStyle,
    // Split-tone RGB tint for shadows (-1..1) and highlights (-1..1)
    val shadowTintR: Float,
    val shadowTintG: Float,
    val shadowTintB: Float,
    val highlightTintR: Float,
    val highlightTintG: Float,
    val highlightTintB: Float,
    val sCurveStrength: Float, // 0f = linear, 1f = dramatic analog S-curve
    val saturationScale: Float, // 0f = pure B&W, 1f = natural, >1f = vivid retro
    val warmHalation: Boolean,
    val colorMatrixValues: FloatArray
) {
    BRUTAL_MONO(
        code = "BM-800",
        displayName = "BRUTAL MONO",
        iso = 800,
        toneTag = "B&W // HARD",
        isMonochrome = true,
        defaultGrain = 0.72f,
        defaultVignette = 0.62f,
        defaultFade = 0.18f,
        defaultHalation = 0.45f,
        defaultChromatic = 0.25f,
        defaultLightLeak = LightLeakStyle.SILVER_HALO,
        shadowTintR = 0.0f, shadowTintG = 0.0f, shadowTintB = 0.02f,
        highlightTintR = 0.04f, highlightTintG = 0.03f, highlightTintB = 0.0f,
        sCurveStrength = 0.85f,
        saturationScale = 0.0f,
        warmHalation = false,
        colorMatrixValues = floatArrayOf(
            0.50f, 0.94f, 0.16f, 0f, -64f,
            0.50f, 0.94f, 0.16f, 0f, -64f,
            0.50f, 0.94f, 0.16f, 0f, -64f,
            0f,    0f,    0f,    1f,   0f
        )
    ),
    TRI_X_400(
        code = "TX-400",
        displayName = "TRI-X 400",
        iso = 400,
        toneTag = "B&W // STREET",
        isMonochrome = true,
        defaultGrain = 0.80f,
        defaultVignette = 0.52f,
        defaultFade = 0.30f,
        defaultHalation = 0.40f,
        defaultChromatic = 0.20f,
        defaultLightLeak = LightLeakStyle.NONE,
        shadowTintR = 0.04f, shadowTintG = 0.03f, shadowTintB = 0.01f,
        highlightTintR = 0.06f, highlightTintG = 0.04f, highlightTintB = -0.02f,
        sCurveStrength = 0.65f,
        saturationScale = 0.0f,
        warmHalation = false,
        colorMatrixValues = floatArrayOf(
            0.40f, 0.78f, 0.14f, 0f, -16f,
            0.39f, 0.77f, 0.14f, 0f, -17f,
            0.36f, 0.72f, 0.13f, 0f, -20f,
            0f,    0f,    0f,    1f,   0f
        )
    ),
    KODAK_GOLD(
        code = "GD-200",
        displayName = "GOLD 200",
        iso = 200,
        toneTag = "WARM // 90S",
        isMonochrome = false,
        defaultGrain = 0.62f,
        defaultVignette = 0.50f,
        defaultFade = 0.34f,
        defaultHalation = 0.65f,
        defaultChromatic = 0.48f,
        defaultLightLeak = LightLeakStyle.WARM_EDGE,
        // Authentic 90s golden amber highlights + dusty olive-teal shadows
        shadowTintR = -0.04f, shadowTintG = 0.08f, shadowTintB = 0.06f,
        highlightTintR = 0.24f, highlightTintG = 0.12f, highlightTintB = -0.18f,
        sCurveStrength = 0.55f,
        saturationScale = 0.86f,
        warmHalation = true,
        colorMatrixValues = floatArrayOf(
            1.24f, 0.12f, -0.08f, 0f,  16f,
            0.04f, 1.06f,  0.00f, 0f,   8f,
            -0.10f, 0.06f, 0.72f, 0f, -10f,
            0f,    0f,     0f,    1f,   0f
        )
    ),
    POLAROID_70(
        code = "PL-70",
        displayName = "INSTANT 70",
        iso = 600,
        toneTag = "FADED // COOL",
        isMonochrome = false,
        defaultGrain = 0.60f,
        defaultVignette = 0.66f,
        defaultFade = 0.52f,
        defaultHalation = 0.70f,
        defaultChromatic = 0.60f,
        defaultLightLeak = LightLeakStyle.SOLAR_BURN,
        // Milky cyan-green shadows + creamy vintage yellow-ivory highlights
        shadowTintR = -0.08f, shadowTintG = 0.14f, shadowTintB = 0.18f,
        highlightTintR = 0.20f, highlightTintG = 0.14f, highlightTintB = -0.12f,
        sCurveStrength = 0.42f,
        saturationScale = 0.74f,
        warmHalation = true,
        colorMatrixValues = floatArrayOf(
            0.94f, 0.16f,  0.02f, 0f,  22f,
            0.04f, 0.98f,  0.08f, 0f,  24f,
            0.00f, 0.14f,  0.80f, 0f,  26f,
            0f,    0f,     0f,    1f,   0f
        )
    ),
    SEPIA_1974(
        code = "SP-74",
        displayName = "SEPIA 1974",
        iso = 100,
        toneTag = "ARCHIVAL",
        isMonochrome = true,
        defaultGrain = 0.70f,
        defaultVignette = 0.72f,
        defaultFade = 0.44f,
        defaultHalation = 0.55f,
        defaultChromatic = 0.30f,
        defaultLightLeak = LightLeakStyle.WARM_EDGE,
        shadowTintR = 0.16f, shadowTintG = 0.04f, shadowTintB = -0.10f,
        highlightTintR = 0.26f, highlightTintG = 0.15f, highlightTintB = -0.16f,
        sCurveStrength = 0.55f,
        saturationScale = 0.0f,
        warmHalation = true,
        colorMatrixValues = floatArrayOf(
            0.48f, 0.84f, 0.20f, 0f,  18f,
            0.38f, 0.70f, 0.16f, 0f,   4f,
            0.22f, 0.42f, 0.10f, 0f, -14f,
            0f,    0f,    0f,    1f,   0f
        )
    ),
    CINE_800T(
        code = "CS-800",
        displayName = "CINE 800T",
        iso = 800,
        toneTag = "TUNGSTEN",
        isMonochrome = false,
        defaultGrain = 0.68f,
        defaultVignette = 0.58f,
        defaultFade = 0.28f,
        defaultHalation = 0.90f, // Signature red-orange Cinestill halation!
        defaultChromatic = 0.52f,
        defaultLightLeak = LightLeakStyle.NONE,
        // Deep cyan-teal night shadows + warm tungsten amber highlights
        shadowTintR = -0.14f, shadowTintG = 0.10f, shadowTintB = 0.24f,
        highlightTintR = 0.22f, highlightTintG = 0.06f, highlightTintB = -0.12f,
        sCurveStrength = 0.68f,
        saturationScale = 0.92f,
        warmHalation = true,
        colorMatrixValues = floatArrayOf(
            0.98f, -0.06f, 0.06f, 0f, -14f,
            0.00f,  1.08f, 0.10f, 0f,  -2f,
            0.02f,  0.16f, 1.26f, 0f,  18f,
            0f,     0f,    0f,    1f,   0f
        )
    ),
    X_PRO_800(
        code = "XP-800",
        displayName = "X-PRO 800",
        iso = 800,
        toneTag = "CROSS-PRO",
        isMonochrome = false,
        defaultGrain = 0.72f,
        defaultVignette = 0.64f,
        defaultFade = 0.24f,
        defaultHalation = 0.60f,
        defaultChromatic = 0.72f,
        defaultLightLeak = LightLeakStyle.PRISM_BLEED,
        // Radical cross-process: deep emerald-blue shadows + acid yellow-warm highlights
        shadowTintR = -0.16f, shadowTintG = 0.18f, shadowTintB = 0.14f,
        highlightTintR = 0.26f, highlightTintG = 0.22f, highlightTintB = -0.24f,
        sCurveStrength = 0.80f,
        saturationScale = 1.18f,
        warmHalation = true,
        colorMatrixValues = floatArrayOf(
            1.30f, -0.12f, -0.08f, 0f, -20f,
            -0.06f, 1.32f, -0.10f, 0f,  12f,
            0.02f, -0.08f,  1.06f, 0f, -16f,
            0f,     0f,     0f,    1f,   0f
        )
    ),
    CYANOTYPE(
        code = "CY-1842",
        displayName = "CYANOTYPE",
        iso = 50,
        toneTag = "BLUEPRINT",
        isMonochrome = true,
        defaultGrain = 0.58f,
        defaultVignette = 0.58f,
        defaultFade = 0.24f,
        defaultHalation = 0.45f,
        defaultChromatic = 0.20f,
        defaultLightLeak = LightLeakStyle.SILVER_HALO,
        shadowTintR = -0.18f, shadowTintG = -0.02f, shadowTintB = 0.26f,
        highlightTintR = -0.04f, highlightTintG = 0.08f, highlightTintB = 0.18f,
        sCurveStrength = 0.70f,
        saturationScale = 0.0f,
        warmHalation = false,
        colorMatrixValues = floatArrayOf(
            0.10f, 0.22f, 0.06f, 0f, -18f,
            0.26f, 0.56f, 0.16f, 0f,   4f,
            0.46f, 0.90f, 0.28f, 0f,  42f,
            0f,    0f,    0f,    1f,   0f
        )
    ),
    FADE_1988(
        code = "FD-88",
        displayName = "FADE 1988",
        iso = 400,
        toneTag = "DISPOSABLE",
        isMonochrome = false,
        defaultGrain = 0.78f,
        defaultVignette = 0.62f,
        defaultFade = 0.56f,
        defaultHalation = 0.65f,
        defaultChromatic = 0.68f,
        defaultLightLeak = LightLeakStyle.WARM_EDGE,
        // Sun-bleached disposable 80s camera: washed-out matte green-brown shadows + dusty peach highlights
        shadowTintR = 0.04f, shadowTintG = 0.14f, shadowTintB = 0.08f,
        highlightTintR = 0.22f, highlightTintG = 0.10f, highlightTintB = -0.10f,
        sCurveStrength = 0.35f,
        saturationScale = 0.64f,
        warmHalation = true,
        colorMatrixValues = floatArrayOf(
            0.94f, 0.18f,  0.02f, 0f,  26f,
            0.08f, 0.92f,  0.08f, 0f,  22f,
            0.06f, 0.12f,  0.70f, 0f,  20f,
            0f,    0f,     0f,    1f,   0f
        )
    );

    fun toComposeColorMatrix(
        contrastBoost: Float = 0f,
        fadeLift: Float = defaultFade
    ): ColorMatrix {
        val composed = buildCombinedMatrixValues(colorMatrixValues, contrastBoost, fadeLift)
        return ColorMatrix(composed)
    }

    companion object {
        fun buildCombinedMatrixValues(
            base: FloatArray,
            contrastBoost: Float,
            fadeLift: Float
        ): FloatArray {
            val scale = (1f + contrastBoost).coerceIn(0.6f, 1.6f)
            val contrastShift = 128f * (1f - scale)
            val liftShift = fadeLift.coerceIn(0f, 1f) * 44f
            val liftCompression = 1f - (fadeLift.coerceIn(0f, 1f) * 0.18f)

            val out = FloatArray(20)
            for (row in 0..2) {
                val offset = row * 5
                out[offset] = base[offset] * scale * liftCompression
                out[offset + 1] = base[offset + 1] * scale * liftCompression
                out[offset + 2] = base[offset + 2] * scale * liftCompression
                out[offset + 3] = base[offset + 3]
                out[offset + 4] = base[offset + 4] * scale * liftCompression + contrastShift + liftShift
            }
            out[15] = 0f
            out[16] = 0f
            out[17] = 0f
            out[18] = 1f
            out[19] = 0f
            return out
        }

        fun fromCode(code: String): FilmStock = entries.firstOrNull { it.code == code } ?: BRUTAL_MONO
    }
}

enum class LightLeakStyle(val label: String) {
    NONE("OFF"),
    SILVER_HALO("HALO"),
    WARM_EDGE("BURN"),
    SOLAR_BURN("FLARE"),
    PRISM_BLEED("PRISM")
}

enum class FrameBorderStyle(val label: String) {
    NONE("FULL"),
    FILM_35MM("35MM"),
    INSTANT_PRINT("INSTANT"),
    BRUTAL_PROOF("PROOF")
}

enum class DateStampMode(val label: String) {
    OFF("OFF"),
    RETRO_94("'94"),
    TODAY("NOW")
}

enum class AspectRatioMode(val label: String, val widthRatio: Float, val heightRatio: Float) {
    RATIO_4_3("4:3", 3f, 4f),
    RATIO_1_1("1:1", 1f, 1f),
    RATIO_3_2("3:2", 2f, 3f),
    RATIO_9_16("9:16", 9f, 16f);

    fun next(): AspectRatioMode {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }
}

enum class GridMode(val label: String) {
    OFF("OFF"),
    THIRDS("3X3"),
    CROSSHAIR("CROSS");

    fun next(): GridMode {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }
}

enum class FlashOption(val label: String) {
    OFF("OFF"),
    AUTO("AUTO"),
    ON("ON");

    fun next(): FlashOption {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }
}

data class AnalogEffectSettings(
    val filmStock: FilmStock = FilmStock.KODAK_GOLD,
    val grainIntensity: Float = FilmStock.KODAK_GOLD.defaultGrain,
    val vignetteIntensity: Float = FilmStock.KODAK_GOLD.defaultVignette,
    val fadeLift: Float = FilmStock.KODAK_GOLD.defaultFade,
    val contrastBoost: Float = 0.08f,
    val halationIntensity: Float = FilmStock.KODAK_GOLD.defaultHalation,
    val chromaticAberration: Float = FilmStock.KODAK_GOLD.defaultChromatic,
    val lightLeak: LightLeakStyle = FilmStock.KODAK_GOLD.defaultLightLeak,
    val lightLeakIntensity: Float = 0.72f,
    val dustScratches: Float = 0.42f,
    val dateStamp: DateStampMode = DateStampMode.RETRO_94,
    val frameBorder: FrameBorderStyle = FrameBorderStyle.NONE,
    val aspectRatio: AspectRatioMode = AspectRatioMode.RATIO_4_3
)

data class CapturedPhoto(
    val id: String,
    val frameNumber: Int,
    val filePath: String,
    val rawFilePath: String?,
    val mediaStoreUri: String?,
    val filmCode: String,
    val filmName: String,
    val timestampMillis: Long,
    val grainPercent: Int,
    val vignettePercent: Int,
    val lightLeakName: String,
    val frameStyleName: String,
    val aspectRatioLabel: String
)
