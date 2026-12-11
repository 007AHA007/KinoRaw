package com.example.model

import androidx.compose.ui.graphics.ColorMatrix

enum class FilmStock(
    val code: String,
    val displayName: String,
    val iso: Int,
    val toneTag: String,
    val isMonochrome: Boolean,
    val defaultGrain: Float,
    val defaultVignette: Float,
    val colorMatrixValues: FloatArray
) {
    BRUTAL_MONO(
        code = "BM-800",
        displayName = "BRUTAL MONO",
        iso = 800,
        toneTag = "B&W // HARD",
        isMonochrome = true,
        defaultGrain = 0.55f,
        defaultVignette = 0.45f,
        // High-contrast silver gelatin monochrome (crushed blacks, punchy whites)
        colorMatrixValues = floatArrayOf(
            0.46f, 0.90f, 0.14f, 0f, -52f,
            0.46f, 0.90f, 0.14f, 0f, -52f,
            0.46f, 0.90f, 0.14f, 0f, -52f,
            0f,    0f,    0f,    1f,   0f
        )
    ),
    TRI_X_400(
        code = "TX-400",
        displayName = "TRI-X 400",
        iso = 400,
        toneTag = "B&W // STREET",
        isMonochrome = true,
        defaultGrain = 0.65f,
        defaultVignette = 0.35f,
        // Classic gritty street B&W with lifted charcoal shadows
        colorMatrixValues = floatArrayOf(
            0.36f, 0.72f, 0.12f, 0f, -14f,
            0.36f, 0.72f, 0.12f, 0f, -14f,
            0.35f, 0.70f, 0.12f, 0f, -16f,
            0f,    0f,    0f,    1f,   0f
        )
    ),
    KODAK_GOLD(
        code = "GD-200",
        displayName = "GOLD 200",
        iso = 200,
        toneTag = "WARM // 90S",
        isMonochrome = false,
        defaultGrain = 0.35f,
        defaultVignette = 0.30f,
        // Warm amber-gold consumer 35mm film
        colorMatrixValues = floatArrayOf(
            1.16f, 0.08f, -0.04f, 0f,  10f,
            0.03f, 1.04f,  0.00f, 0f,   4f,
            -0.06f, 0.04f, 0.84f, 0f,  -8f,
            0f,    0f,     0f,    1f,   0f
        )
    ),
    POLAROID_70(
        code = "PL-70",
        displayName = "INSTANT 70",
        iso = 600,
        toneTag = "FADED // COOL",
        isMonochrome = false,
        defaultGrain = 0.40f,
        defaultVignette = 0.50f,
        // Creamy faded highlights, lifted milky shadows with slight cyan-green shift
        colorMatrixValues = floatArrayOf(
            0.94f, 0.12f,  0.04f, 0f,  14f,
            0.04f, 0.98f,  0.06f, 0f,  16f,
            0.02f, 0.10f,  0.88f, 0f,  20f,
            0f,    0f,     0f,    1f,   0f
        )
    ),
    SEPIA_1974(
        code = "SP-74",
        displayName = "SEPIA 1974",
        iso = 100,
        toneTag = "ARCHIVAL",
        isMonochrome = true,
        defaultGrain = 0.45f,
        defaultVignette = 0.55f,
        // Warm archival darkroom silver-sepia toning
        colorMatrixValues = floatArrayOf(
            0.44f, 0.78f, 0.18f, 0f,  10f,
            0.37f, 0.68f, 0.16f, 0f,   2f,
            0.26f, 0.49f, 0.12f, 0f,  -8f,
            0f,    0f,    0f,    1f,   0f
        )
    ),
    CINE_800T(
        code = "CS-800",
        displayName = "CINE 800T",
        iso = 800,
        toneTag = "TUNGSTEN",
        isMonochrome = false,
        defaultGrain = 0.50f,
        defaultVignette = 0.45f,
        // Moody tungsten night cinema stock with cool blue-teal shadows
        colorMatrixValues = floatArrayOf(
            1.02f, -0.04f, 0.06f, 0f, -12f,
            0.00f,  1.05f, 0.08f, 0f,  -4f,
            0.04f,  0.12f, 1.18f, 0f,  12f,
            0f,     0f,    0f,    1f,   0f
        )
    ),
    X_PRO_800(
        code = "XP-800",
        displayName = "X-PRO 800",
        iso = 800,
        toneTag = "CROSS-PRO",
        isMonochrome = false,
        defaultGrain = 0.55f,
        defaultVignette = 0.50f,
        // Punchy cross-processed slide film in C-41 chemistry
        colorMatrixValues = floatArrayOf(
            1.26f, -0.10f, -0.06f, 0f, -18f,
            -0.04f, 1.24f, -0.08f, 0f,   8f,
            0.02f, -0.06f,  1.12f, 0f, -14f,
            0f,     0f,     0f,    1f,   0f
        )
    ),
    CYANOTYPE(
        code = "CY-1842",
        displayName = "CYANOTYPE",
        iso = 50,
        toneTag = "BLUEPRINT",
        isMonochrome = true,
        defaultGrain = 0.35f,
        defaultVignette = 0.40f,
        // Prussian blue monochrome darkroom blueprint
        colorMatrixValues = floatArrayOf(
            0.14f, 0.28f, 0.08f, 0f, -12f,
            0.28f, 0.58f, 0.16f, 0f,   4f,
            0.44f, 0.84f, 0.24f, 0f,  34f,
            0f,    0f,    0f,    1f,   0f
        )
    ),
    FADE_1988(
        code = "FD-88",
        displayName = "FADE 1988",
        iso = 400,
        toneTag = "DISPOSABLE",
        isMonochrome = false,
        defaultGrain = 0.60f,
        defaultVignette = 0.45f,
        // Sun-bleached nostalgic disposable camera palette
        colorMatrixValues = floatArrayOf(
            0.96f, 0.14f,  0.02f, 0f,  16f,
            0.08f, 0.92f,  0.06f, 0f,  12f,
            0.06f, 0.10f,  0.78f, 0f,  14f,
            0f,    0f,     0f,    1f,   0f
        )
    );

    fun toComposeColorMatrix(
        contrastBoost: Float = 0f,
        fadeLift: Float = 0f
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
            val liftShift = fadeLift.coerceIn(0f, 1f) * 34f
            val liftCompression = 1f - (fadeLift.coerceIn(0f, 1f) * 0.14f)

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
    val filmStock: FilmStock = FilmStock.BRUTAL_MONO,
    val grainIntensity: Float = 0.55f,
    val vignetteIntensity: Float = 0.45f,
    val fadeLift: Float = 0.12f,
    val contrastBoost: Float = 0.05f,
    val lightLeak: LightLeakStyle = LightLeakStyle.NONE,
    val lightLeakIntensity: Float = 0.70f,
    val dustScratches: Float = 0.25f,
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
