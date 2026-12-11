package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a crisp neo-brutalist hard offset solid shadow behind a rectangular block.
 */
fun Modifier.brutalistShadow(
    shadowColor: Color,
    offsetX: Dp = 4.dp,
    offsetY: Dp = 4.dp
): Modifier = this.drawBehind {
    val dx = offsetX.toPx()
    val dy = offsetY.toPx()
    if (dx != 0f || dy != 0f) {
        drawRect(
            color = shadowColor,
            topLeft = Offset(dx, dy),
            size = Size(size.width, size.height)
        )
    }
}

/**
 * Stark neo-brutalist card with thick outline and solid hard-offset drop shadow.
 */
@Composable
fun BrutalistCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    shadowColor: Color = MaterialTheme.colorScheme.outline,
    borderWidth: Dp = 2.5.dp,
    shadowOffset: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .brutalistShadow(shadowColor = shadowColor, offsetX = shadowOffset, offsetY = shadowOffset)
            .background(backgroundColor, RectangleShape)
            .border(borderWidth, borderColor, RectangleShape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Tactile neo-brutalist button that physically depresses into its hard shadow when pressed.
 */
@Composable
fun BrutalistButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    inverted: Boolean = false,
    enabled: Boolean = true,
    shadowOffset: Dp = 4.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedShift by animateDpAsState(
        targetValue = if (isPressed && enabled) shadowOffset else 0.dp,
        animationSpec = spring(stiffness = 900f),
        label = "brutal_press"
    )

    val bgColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant
        inverted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val fgColor = when {
        !enabled -> MaterialTheme.colorScheme.outlineVariant
        inverted -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .defaultMinSize(minHeight = 48.dp)
            .brutalistShadow(
                shadowColor = if (enabled) borderColor else MaterialTheme.colorScheme.outlineVariant,
                offsetX = shadowOffset,
                offsetY = shadowOffset
            )
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .offset(x = animatedShift, y = animatedShift)
                .background(bgColor, RectangleShape)
                .border(2.5.dp, borderColor, RectangleShape)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(color = fgColor),
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp)
                )
                Box(modifier = Modifier.size(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Square 48dp+ tactile neo-brutalist icon trigger with optional micro-label.
 */
@Composable
fun BrutalistIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    size: Dp = 48.dp,
    shadowOffset: Dp = 3.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (isPressed) shadowOffset else 0.dp,
        animationSpec = spring(stiffness = 900f),
        label = "brutal_icon_press"
    )

    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .size(size)
            .brutalistShadow(shadowColor = border, offsetX = shadowOffset, offsetY = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shift, y = shift)
                .background(bg, RectangleShape)
                .border(2.dp, border, RectangleShape)
                .clickable(
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(color = fg),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Compact brutalist chip for camera telemetry toggles (aspect ratio, flash, EV, filter modes).
 */
@Composable
fun BrutalistChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    minHeight: Dp = 40.dp
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = MaterialTheme.colorScheme.outline

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = minHeight)
            .background(bg, RectangleShape)
            .border(2.dp, border, RectangleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Box(modifier = Modifier.size(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1
        )
    }
}

/**
 * Mechanical segmented selector strip for analog effect levels (0..N).
 */
@Composable
fun BrutalistSegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val border = MaterialTheme.colorScheme.outline
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, border, RectangleShape)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
            val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .background(bg, RectangleShape)
                    .drawBehind {
                        if (index > 0) {
                            drawLine(
                                color = border,
                                start = Offset(0f, 0f),
                                end = Offset(0f, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                    .clickable(role = Role.RadioButton) { onSelect(index) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Decorative 35mm film sprocket strip accent in stark black & white.
 */
@Composable
fun FilmSprocketBar(
    modifier: Modifier = Modifier,
    inverted: Boolean = false
) {
    val stripColor = if (inverted) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary
    val holeColor = if (inverted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .background(stripColor)
    ) {
        val holeW = 10.dp.toPx()
        val holeH = 7.dp.toPx()
        val gap = 10.dp.toPx()
        val step = holeW + gap
        val top = (size.height - holeH) / 2f
        var x = 6.dp.toPx()
        while (x + holeW < size.width) {
            drawRect(
                color = holeColor,
                topLeft = Offset(x, top),
                size = Size(holeW, holeH)
            )
            x += step
        }
    }
}

/**
 * Diagonal brutalist stripe divider bar.
 */
@Composable
fun BrutalistHatchStrip(
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val ink = MaterialTheme.colorScheme.outline
    val paper = MaterialTheme.colorScheme.surface
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(paper)
            .border(1.5.dp, ink)
    ) {
        val spacing = 8.dp.toPx()
        val stroke = 2.dp.toPx()
        var x = -size.height
        while (x < size.width + size.height) {
            drawLine(
                color = ink,
                start = Offset(x, size.height),
                end = Offset(x + size.height, 0f),
                strokeWidth = stroke
            )
            x += spacing
        }
    }
}
