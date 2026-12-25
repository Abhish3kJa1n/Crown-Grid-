package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.SeededPuzzles
import com.example.ui.theme.CrownGridPalette
import com.example.ui.theme.CrownGridTheme
import kotlinx.coroutines.launch

private val OvershootBackEasing = CubicBezierEasing(0.34f, 1.48f, 0.64f, 1f)

@Composable
fun AnimatedSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = CrownGridTheme.palette
    val timeline = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val timerJob = launch {
            timeline.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1350, easing = LinearEasing),
            )
        }
        timerJob.join()
        onFinished()
    }

    val t = timeline.value
    val gridBoard = SeededPuzzles.tutorialBoard
    val wordmarkProgress = ((t - 0.34f) / 0.24f).coerceIn(0f, 1f)
    val wordmarkEased = FastOutSlowInEasing.transform(wordmarkProgress)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .semantics { contentDescription = "Crown Grid splash screen, tap to skip" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = "Skip intro",
                onClick = onFinished,
            )
            .testTag("splash_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(220.dp)
                        .aspectRatio(1f)
                        .testTag("splash_living_grid"),
                ) {
                    val boardSizePx = size.minDimension * 0.80f
                    val boardLeft = (size.width - boardSizePx) / 2f
                    val boardTop = (size.height - boardSizePx) / 2f
                    val n = gridBoard.size
                    val cellSize = boardSizePx / n.toFloat()

                    val frameAlpha = (t / 0.08f).coerceIn(0f, 1f)
                    drawRoundRect(
                        color = palette.boardBorderColor.copy(alpha = frameAlpha),
                        topLeft = Offset(boardLeft - 3.dp.toPx(), boardTop - 3.dp.toPx()),
                        size = Size(boardSizePx + 6.dp.toPx(), boardSizePx + 6.dp.toPx()),
                        cornerRadius = CornerRadius(16.dp.toPx()),
                    )

                    val solutionSet = gridBoard.solution.mapIndexed { row, col -> row * n + col }.toSet()
                    val crownOrder = gridBoard.solution.mapIndexed { row, col -> row * n + col }

                    for (r in 0 until n) {
                        for (c in 0 until n) {
                            val idx = r * n + c
                            val reg = gridBoard.regions[idx]
                            val diagNorm = (r + c) / 6f
                            val cellStart = diagNorm * 0.10f
                            val cellLocal = ((t - cellStart) / 0.08f).coerceIn(0f, 1f)
                            if (cellLocal <= 0f) continue

                            val cellScale = 0.72f + 0.28f * OvershootBackEasing.transform(cellLocal)
                            val left = boardLeft + c * cellSize
                            val top = boardTop + r * cellSize
                            val tileCenter = Offset(left + cellSize / 2f, top + cellSize / 2f)

                            withTransform({
                                scale(scaleX = cellScale, scaleY = cellScale, pivot = tileCenter)
                            }) {
                                drawRoundRect(
                                    color = palette.regionPalette[reg % palette.regionPalette.size].copy(alpha = cellLocal),
                                    topLeft = Offset(left + 0.8f, top + 0.8f),
                                    size = Size(cellSize - 1.6f, cellSize - 1.6f),
                                    cornerRadius = CornerRadius(4.dp.toPx()),
                                )

                                if (idx !in solutionSet && t >= 0.14f) {
                                    val xStart = 0.14f + diagNorm * 0.08f
                                    val xProgress = ((t - xStart) / 0.08f).coerceIn(0f, 1f)
                                    if (xProgress > 0.01f) {
                                        val xAlpha = 0.36f * FastOutSlowInEasing.transform(xProgress)
                                        val half = cellSize * 0.14f
                                        val xStroke = (cellSize * 0.048f).coerceAtLeast(1.3.dp.toPx())
                                        drawLine(
                                            color = palette.autoXColor.copy(alpha = xAlpha),
                                            start = Offset(tileCenter.x - half, tileCenter.y - half),
                                            end = Offset(tileCenter.x + half, tileCenter.y + half),
                                            strokeWidth = xStroke,
                                            cap = StrokeCap.Round,
                                        )
                                        drawLine(
                                            color = palette.autoXColor.copy(alpha = xAlpha),
                                            start = Offset(tileCenter.x + half, tileCenter.y - half),
                                            end = Offset(tileCenter.x - half, tileCenter.y + half),
                                            strokeWidth = xStroke,
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val borderAlpha = ((t - 0.08f) / 0.10f).coerceIn(0f, 1f)
                    if (borderAlpha > 0.01f) {
                        val innerStroke = 0.85.dp.toPx()
                        val regionStroke = 2.5.dp.toPx()
                        for (r in 0 until n) {
                            for (c in 0 until n) {
                                val reg = gridBoard.regions[r * n + c]
                                val x = boardLeft + c * cellSize
                                val y = boardTop + r * cellSize
                                if (c + 1 < n) {
                                    val sameReg = gridBoard.regions[r * n + c + 1] == reg
                                    drawLine(
                                        color = palette.boardBorderColor.copy(alpha = borderAlpha * if (sameReg) 0.28f else 1f),
                                        start = Offset(x + cellSize, y),
                                        end = Offset(x + cellSize, y + cellSize),
                                        strokeWidth = if (sameReg) innerStroke else regionStroke,
                                        cap = StrokeCap.Square,
                                    )
                                }
                                if (r + 1 < n) {
                                    val sameReg = gridBoard.regions[(r + 1) * n + c] == reg
                                    drawLine(
                                        color = palette.boardBorderColor.copy(alpha = borderAlpha * if (sameReg) 0.28f else 1f),
                                        start = Offset(x, y + cellSize),
                                        end = Offset(x + cellSize, y + cellSize),
                                        strokeWidth = if (sameReg) innerStroke else regionStroke,
                                        cap = StrokeCap.Square,
                                    )
                                }
                            }
                        }
                        drawRoundRect(
                            color = palette.boardBorderColor.copy(alpha = borderAlpha),
                            topLeft = Offset(boardLeft, boardTop),
                            size = Size(boardSizePx, boardSizePx),
                            cornerRadius = CornerRadius(12.dp.toPx()),
                            style = Stroke(width = regionStroke * 1.35f),
                        )
                    }

                    crownOrder.forEachIndexed { orderIdx, cellIdx ->
                        val crownStart = 0.18f + orderIdx * 0.045f
                        val crownLocal = ((t - crownStart) / 0.10f).coerceIn(0f, 1f)
                        if (crownLocal > 0.01f) {
                            val r = cellIdx / n
                            val c = cellIdx % n
                            val tileCenter = Offset(
                                boardLeft + c * cellSize + cellSize / 2f,
                                boardTop + r * cellSize + cellSize / 2f,
                            )
                            val crownScale = 0.35f + 0.65f * OvershootBackEasing.transform(crownLocal)

                            withTransform({
                                scale(scaleX = crownScale, scaleY = crownScale, pivot = tileCenter)
                            }) {
                                drawSplashCrown(center = tileCenter, cellSize = cellSize, palette = palette)
                            }
                        }
                    }

                    val shimmerProgress = ((t - 0.50f) / 0.32f).coerceIn(0f, 1f)
                    if (shimmerProgress in 0.01f..0.99f) {
                        val sweep = boardLeft - boardSizePx * 0.35f + (boardSizePx * 1.7f) * shimmerProgress
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    palette.heroFill.copy(alpha = 0.25f),
                                    Color.Transparent,
                                ),
                                start = Offset(sweep - cellSize * 0.9f, boardTop),
                                end = Offset(sweep + cellSize * 0.9f, boardTop + boardSizePx),
                            ),
                            topLeft = Offset(boardLeft, boardTop),
                            size = Size(boardSizePx, boardSizePx),
                            cornerRadius = CornerRadius(12.dp.toPx()),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkEased
                    translationY = (1f - wordmarkEased) * 16.dp.toPx()
                },
            ) {
                Text(
                    text = "Crown Grid",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 38.sp,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.stroke),
                ) {
                    Text(
                        text = "ONE CROWN · ROW · COL · REGION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.7.sp,
                        ),
                        color = palette.crownGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSplashCrown(
    center: Offset,
    cellSize: Float,
    palette: CrownGridPalette,
) {
    val w = cellSize * 0.54f
    val h = cellSize * 0.44f
    val cy = center.y + cellSize * 0.03f
    val left = center.x - w / 2f
    val right = center.x + w / 2f
    val bottom = cy + h * 0.44f
    val top = cy - h * 0.48f
    val midY = cy + h * 0.02f

    fun crownPath(dy: Float = 0f): Path = Path().apply {
        moveTo(left + w * 0.08f, bottom - h * 0.16f + dy)
        lineTo(left, top + h * 0.24f + dy)
        lineTo(left + w * 0.27f, midY + dy)
        lineTo(center.x, top + dy)
        lineTo(right - w * 0.27f, midY + dy)
        lineTo(right, top + h * 0.24f + dy)
        lineTo(right - w * 0.08f, bottom - h * 0.16f + dy)
        close()
    }

    val shadowDy = (cellSize * 0.045f).coerceAtLeast(1.4.dp.toPx())
    drawPath(path = crownPath(shadowDy), color = palette.crownOutline.copy(alpha = 0.45f))
    drawPath(
        path = crownPath(),
        color = palette.crownOutline,
        style = Stroke(width = cellSize * 0.085f, join = StrokeJoin.Round),
    )
    drawPath(
        path = crownPath(),
        brush = Brush.verticalGradient(
            colors = listOf(palette.crownFillTop, palette.crownFillBottom),
            startY = top,
            endY = bottom,
        ),
    )

    val bandTop = bottom - h * 0.14f
    val bandHeight = h * 0.14f
    drawRoundRect(
        color = palette.crownOutline,
        topLeft = Offset(left + w * 0.07f - 1f, bandTop - 1f),
        size = Size(w * 0.86f + 2f, bandHeight + 2f),
        cornerRadius = CornerRadius(bandHeight / 2f),
    )
    drawRoundRect(
        color = palette.crownGoldDeep,
        topLeft = Offset(left + w * 0.07f, bandTop),
        size = Size(w * 0.86f, bandHeight),
        cornerRadius = CornerRadius(bandHeight / 2f),
    )

    val tipRadius = cellSize * 0.042f
    val tips = listOf(
        Offset(left, top + h * 0.24f),
        Offset(center.x, top),
        Offset(right, top + h * 0.24f),
    )
    for (tip in tips) {
        drawCircle(color = palette.crownOutline, radius = tipRadius * 1.35f, center = tip)
        drawCircle(color = palette.crownFillTop, radius = tipRadius, center = tip)
    }
}
