package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrownGridTheme

/**
 * Refined Warm Tactile Editorial card with subtle hairline border, gentle ambient lift
 * in Day mode, flat tonal elevation in Night mode, and physical spring press-scale.
 */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = CrownGridTheme.palette.card,
    borderColor: Color = CrownGridTheme.palette.stroke,
    @Suppress("UNUSED_PARAMETER") shadowColor: Color = Color.Transparent,
    borderWidth: Dp = 1.dp,
    cornerRadius: Dp = 18.dp,
    @Suppress("UNUSED_PARAMETER") shadowOffset: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = CrownGridTheme.palette
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "editorial_card_press",
    )

    // Normalize legacy 2.dp black borders cleanly to crisp 1.dp hairline (keep accent borders slightly richer)
    val isStrongAccent = borderColor != palette.inkBorder && borderColor != palette.stroke
    val resolvedBorderWidth = if (isStrongAccent) 1.25.dp else minOf(borderWidth, 1.dp)
    val resolvedBorderColor = if (borderColor == palette.inkBorder) palette.stroke else borderColor
    val ambientElevation = if (palette.isDark) 0.dp else if (shadowOffset >= 3.dp) 2.dp else 1.dp

    Surface(
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(resolvedBorderWidth, resolvedBorderColor),
        shadowElevation = ambientElevation,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick,
                        )
                } else {
                    Modifier
                }
            ),
    ) {
        Box(content = content)
    }
}

/**
 * Refined tactile button with smooth spring press-scale, crisp hairline border, and generous touch target.
 */
@Composable
fun NeoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = CrownGridTheme.palette.heroFill,
    contentColor: Color = CrownGridTheme.palette.onHeroFill,
    borderColor: Color = CrownGridTheme.palette.stroke,
    @Suppress("UNUSED_PARAMETER") shadowColor: Color = Color.Transparent,
    cornerRadius: Dp = 14.dp,
    @Suppress("UNUSED_PARAMETER") shadowOffset: Dp = 0.dp,
    minHeight: Dp = 48.dp,
    fillWidth: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val palette = CrownGridTheme.palette
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "editorial_btn_press",
    )

    val resolvedBg = if (enabled) containerColor else palette.cardHigh
    val resolvedFg = if (enabled) contentColor else palette.textMuted
    val isSolidColored = enabled && (containerColor == palette.heroFill ||
        containerColor == palette.onHeroFill ||
        containerColor == palette.successEmerald ||
        containerColor == palette.hintAzure ||
        containerColor == palette.conflictCoral)
    val resolvedBorder = when {
        !enabled -> BorderStroke(1.dp, palette.stroke.copy(alpha = 0.5f))
        isSolidColored && (borderColor == palette.inkBorder || borderColor == palette.stroke) -> null
        borderColor == palette.inkBorder -> BorderStroke(1.dp, palette.stroke)
        else -> BorderStroke(1.dp, borderColor)
    }
    val elevation = if (enabled && isSolidColored && !palette.isDark) 1.dp else 0.dp

    Surface(
        shape = shape,
        color = resolvedBg,
        border = resolvedBorder,
        shadowElevation = elevation,
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minHeight = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            ),
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedFg) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                Row(
                    modifier = Modifier.padding(contentPadding),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

/**
 * Clean ceramic 4x4 Crown Grid miniature artwork showcased inside the Home Daily Hero card.
 */
@Composable
fun MiniBoardShowcase(
    modifier: Modifier = Modifier,
) {
    val palette = CrownGridTheme.palette
    val regions = remember {
        intArrayOf(
            2, 0, 1, 1,
            2, 2, 1, 1,
            2, 2, 3, 3,
            2, 3, 3, 3,
        )
    }
    val crownCells = remember { setOf(1, 7, 8, 14) }
    val xCells = remember { setOf(0, 2, 5, 6, 13) }
    val shape = RoundedCornerShape(14.dp)

    Surface(
        shape = shape,
        color = palette.boardBorderColor,
        border = if (palette.isDark) BorderStroke(1.dp, palette.inkBorder) else null,
        shadowElevation = if (palette.isDark) 0.dp else 3.dp,
        modifier = modifier,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp)
                .clip(RoundedCornerShape(12.dp)),
        ) {
            val n = 4
            val cell = size.width / n.toFloat()
            val innerCorner = CornerRadius(2.dp.toPx())
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val idx = r * n + c
                    val color = palette.regionPalette[regions[idx] % palette.regionPalette.size]
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell, cell),
                        cornerRadius = innerCorner,
                    )
                    drawRect(
                        color = palette.boardBorderColor.copy(alpha = 0.22f),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell, cell),
                        style = Stroke(width = 0.75.dp.toPx()),
                    )
                    if (idx in xCells) {
                        val cx = c * cell + cell / 2f
                        val cy = r * cell + cell / 2f
                        val d = cell * 0.14f
                        val xColor = palette.boardBorderColor.copy(alpha = 0.32f)
                        drawLine(xColor, Offset(cx - d, cy - d), Offset(cx + d, cy + d), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(xColor, Offset(cx + d, cy - d), Offset(cx - d, cy + d), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                    }
                    if (idx in crownCells) {
                        val cx = c * cell + cell / 2f
                        val cy = r * cell + cell / 2f
                        val w = cell * 0.56f
                        val h = cell * 0.44f
                        val left = cx - w / 2f
                        val top = cy - h / 2f
                        val crownPath = Path().apply {
                            moveTo(left + w * 0.08f, top + h * 0.86f)
                            lineTo(left, top + h * 0.26f)
                            lineTo(left + w * 0.30f, top + h * 0.56f)
                            lineTo(left + w * 0.50f, top + h * 0.08f)
                            lineTo(left + w * 0.70f, top + h * 0.56f)
                            lineTo(left + w, top + h * 0.26f)
                            lineTo(left + w * 0.92f, top + h * 0.86f)
                            close()
                        }
                        drawPath(path = crownPath, color = palette.heroFill)
                        drawPath(
                            path = crownPath,
                            color = palette.crownOutline,
                            style = Stroke(width = 1.25.dp.toPx(), join = StrokeJoin.Round),
                        )
                    }
                }
            }
            val regionStroke = 2.dp.toPx()
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val reg = regions[r * n + c]
                    val x0 = c * cell
                    val y0 = r * cell
                    val x1 = x0 + cell
                    val y1 = y0 + cell
                    if (c < n - 1 && regions[r * n + c + 1] != reg) {
                        drawLine(palette.boardBorderColor, Offset(x1, y0), Offset(x1, y1), strokeWidth = regionStroke, cap = StrokeCap.Square)
                    }
                    if (r < n - 1 && regions[(r + 1) * n + c] != reg) {
                        drawLine(palette.boardBorderColor, Offset(x0, y1), Offset(x1, y1), strokeWidth = regionStroke, cap = StrokeCap.Square)
                    }
                }
            }
        }
    }
}

/**
 * Refined subtle drag handle pill shared by all ModalBottomSheets.
 */
@Composable
fun TactileSheetDragHandle() {
    val palette = CrownGridTheme.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(palette.stroke)
                .defaultMinSize(minWidth = 36.dp, minHeight = 4.dp),
        )
    }
}

/**
 * Quiet editorial rounded-square icon button with guaranteed 48.dp touch target.
 */
@Composable
fun TactileIconSquareButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = CrownGridTheme.palette.card,
) {
    val palette = CrownGridTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, palette.stroke),
            shadowElevation = if (palette.isDark) 0.dp else 1.dp,
        ) {
            Box(
                modifier = Modifier.padding(9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.defaultMinSize(minWidth = 18.dp, minHeight = 18.dp),
                )
            }
        }
    }
}
