package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Custom-drawn 3-peak Crown emblem matching Crown Grid's in-board piece silhouette,
 * replacing generic Material ribbon icons across premium surfaces.
 */
@Composable
fun CrownBrandIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width * 0.84f
        val h = size.height * 0.68f
        val cx = size.width / 2f
        val cy = size.height / 2f + size.height * 0.03f
        val left = cx - w / 2f
        val right = cx + w / 2f
        val bottom = cy + h * 0.44f
        val top = cy - h * 0.48f
        val midY = cy + h * 0.04f

        val crownPath = Path().apply {
            moveTo(left + w * 0.08f, bottom - h * 0.16f)
            lineTo(left, top + h * 0.24f)
            lineTo(left + w * 0.28f, midY)
            lineTo(cx, top)
            lineTo(right - w * 0.28f, midY)
            lineTo(right, top + h * 0.24f)
            lineTo(right - w * 0.08f, bottom - h * 0.16f)
            close()
        }

        drawPath(
            path = crownPath,
            color = tint,
        )
        drawPath(
            path = crownPath,
            color = tint,
            style = Stroke(width = (size.minDimension * 0.06f).coerceAtLeast(1f), join = StrokeJoin.Round),
        )

        val bandTop = bottom - h * 0.12f
        val bandHeight = h * 0.14f
        drawRoundRect(
            color = tint,
            topLeft = Offset(left + w * 0.07f, bandTop),
            size = Size(w * 0.86f, bandHeight),
            cornerRadius = CornerRadius(bandHeight / 2f),
        )

        val tipRadius = size.minDimension * 0.06f
        val tips = listOf(
            Offset(left, top + h * 0.24f),
            Offset(cx, top),
            Offset(right, top + h * 0.24f),
        )
        for (tip in tips) {
            drawCircle(color = tint, radius = tipRadius, center = tip)
        }
    }
}
