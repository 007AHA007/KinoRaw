package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BrutalPaperColorScheme = lightColorScheme(
    primary = PureInk,
    onPrimary = PurePaper,
    primaryContainer = PureInk,
    onPrimaryContainer = PurePaper,
    secondary = CharcoalDark,
    onSecondary = PurePaper,
    secondaryContainer = ConcreteLight,
    onSecondaryContainer = PureInk,
    tertiary = GraphiteMid,
    onTertiary = PurePaper,
    background = NewsprintPaper,
    onBackground = PureInk,
    surface = PurePaper,
    onSurface = PureInk,
    surfaceVariant = ConcreteLight,
    onSurfaceVariant = CharcoalDark,
    outline = PureInk,
    outlineVariant = AshGray,
    inverseSurface = PureInk,
    inverseOnSurface = PurePaper,
    error = PureInk,
    onError = PurePaper
)

private val BrutalDarkroomColorScheme = darkColorScheme(
    primary = PurePaper,
    onPrimary = PureInk,
    primaryContainer = PurePaper,
    onPrimaryContainer = PureInk,
    secondary = ConcreteLight,
    onSecondary = PureInk,
    secondaryContainer = CharcoalDark,
    onSecondaryContainer = PurePaper,
    tertiary = AshGray,
    onTertiary = PureInk,
    background = PureInk,
    onBackground = PurePaper,
    surface = CharcoalDark,
    onSurface = PurePaper,
    surfaceVariant = VoidBlack,
    onSurfaceVariant = ConcreteLight,
    outline = PurePaper,
    outlineVariant = GraphiteMid,
    inverseSurface = PurePaper,
    inverseOnSurface = PureInk,
    error = PurePaper,
    onError = PureInk
)

val BrutalShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

@Composable
fun KinoRawTheme(
    darkroomMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkroomMode) BrutalDarkroomColorScheme else BrutalPaperColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = BrutalShapes,
        content = content
    )
}
