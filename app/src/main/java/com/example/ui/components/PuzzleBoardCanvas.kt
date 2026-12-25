package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.model.CellMark
import com.example.domain.model.HighlightScope
import com.example.domain.model.HintResult
import com.example.domain.model.PuzzleBoard
import com.example.ui.theme.CrownGridPalette
import com.example.ui.theme.CrownGridTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.hypot

@Stable
class BoardZoomState(
    val zoomSupported: Boolean,
    val isSmartZoomTier: Boolean,
) {
    var scale by mutableFloatStateOf(1f)
        private set
    var panOffset by mutableStateOf(Offset.Zero)
        private set
    var boardSizePx by mutableFloatStateOf(0f)
    var boardOriginInRoot by mutableStateOf(Offset.Zero)
    var zoomContainerOriginInRoot by mutableStateOf(Offset.Zero)
    var lastInteractedCellIndex by mutableStateOf<Int?>(null)

    private var animJob: Job? = null

    val isZoomed: Boolean
        get() = scale > 1.02f

    fun clampPan(rawPan: Offset, targetScale: Float, boardPx: Float = boardSizePx): Offset {
        if (boardPx <= 0f || targetScale <= 1f) return Offset.Zero
        val minOffset = boardPx * (1f - targetScale)
        return Offset(
            x = rawPan.x.coerceIn(minOffset, 0f),
            y = rawPan.y.coerceIn(minOffset, 0f),
        )
    }

    fun panBy(delta: Offset) {
        if (!zoomSupported || boardSizePx <= 0f || scale <= 1.02f) return
        animJob?.cancel()
        panOffset = clampPan(panOffset + delta, scale)
    }

    fun snapTransform(zoomChange: Float, panChange: Offset, centroid: Offset) {
        if (!zoomSupported || boardSizePx <= 0f) return
        animJob?.cancel()
        val oldScale = scale
        val oldPan = panOffset
        val rawScale = (oldScale * zoomChange).coerceIn(1f, 2.6f)
        if (rawScale <= 1.005f) {
            scale = 1f
            panOffset = Offset.Zero
            return
        }
        val boardPoint = (centroid - oldPan) / oldScale
        val rawPan = (centroid + panChange) - boardPoint * rawScale
        scale = rawScale
        panOffset = clampPan(rawPan, rawScale)
    }

    fun snapReset() {
        animJob?.cancel()
        scale = 1f
        panOffset = Offset.Zero
    }

    fun animateTo(
        scope: CoroutineScope,
        targetScale: Float,
        focusNormalized: Offset? = null,
    ) {
        animJob?.cancel()
        val clampedTargetScale = if (zoomSupported) targetScale.coerceIn(1f, 2.6f) else 1f
        val startScale = scale
        val startPan = panOffset
        val boardPx = boardSizePx
        val endPan = if (boardPx <= 0f || clampedTargetScale <= 1f) {
            Offset.Zero
        } else if (focusNormalized != null) {
            val focusPx = Offset(focusNormalized.x * boardPx, focusNormalized.y * boardPx)
            clampPan(
                Offset(boardPx / 2f, boardPx / 2f) - focusPx * clampedTargetScale,
                clampedTargetScale,
                boardPx,
            )
        } else {
            val viewCenter = Offset(boardPx / 2f, boardPx / 2f)
            val boardCenter = (viewCenter - startPan) / startScale
            clampPan(viewCenter - boardCenter * clampedTargetScale, clampedTargetScale, boardPx)
        }

        animJob = scope.launch {
            val progress = Animatable(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) {
                val t = value
                val s = startScale + (clampedTargetScale - startScale) * t
                val px = startPan.x + (endPan.x - startPan.x) * t
                val py = startPan.y + (endPan.y - startPan.y) * t
                scale = s
                panOffset = clampPan(Offset(px, py), s, boardPx)
            }
            scale = clampedTargetScale
            panOffset = endPan
        }
    }
}

fun computeSmartFocusNormalized(
    board: PuzzleBoard,
    manualMarks: List<CellMark>,
    activeHint: HintResult?,
    lastInteractedCellIndex: Int?,
): Offset {
    val n = board.size
    if (activeHint != null) {
        return Offset(
            x = (activeHint.col + 0.5f) / n.toFloat(),
            y = (activeHint.row + 0.5f) / n.toFloat(),
        )
    }
    if (lastInteractedCellIndex != null && lastInteractedCellIndex in 0 until (n * n)) {
        val r = lastInteractedCellIndex / n
        val c = lastInteractedCellIndex % n
        return Offset(
            x = (c + 0.5f) / n.toFloat(),
            y = (r + 0.5f) / n.toFloat(),
        )
    }
    val crownedRegions = manualMarks.indices
        .filter { manualMarks[it] == CellMark.CROWN }
        .map { board.regions[it] }
        .toSet()
    val candidateIndices = board.regions.indices.filter { board.regions[it] !in crownedRegions }
    if (candidateIndices.isEmpty()) return Offset(0.5f, 0.5f)

    var sumX = 0f
    var sumY = 0f
    for (idx in candidateIndices) {
        sumX += (idx % n) + 0.5f
        sumY += (idx / n) + 0.5f
    }
    return Offset(
        x = (sumX / candidateIndices.size) / n.toFloat(),
        y = (sumY / candidateIndices.size) / n.toFloat(),
    )
}

@Composable
fun PuzzleBoardCanvas(
    board: PuzzleBoard,
    manualMarks: List<CellMark>,
    autoXIndices: Set<Int>,
    visibleConflicts: Set<Int>,
    activeHint: HintResult?,
    tutorialHighlightCells: Set<Int>,
    zoomState: BoardZoomState,
    onCellTap: (Int) -> Unit,
    onDragMarkCell: ((index: Int, markAsX: Boolean, startNewUndoEntry: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = CrownGridTheme.palette
    val currentOnCellTap by rememberUpdatedState(onCellTap)
    val currentOnDragMarkCell by rememberUpdatedState(onDragMarkCell)
    val currentManualMarks by rememberUpdatedState(manualMarks)
    val currentZoomState by rememberUpdatedState(zoomState)

    val infiniteTransition = rememberInfiniteTransition(label = "board_pulses")
    val conflictPulse by infiniteTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.54f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "conflict_pulse",
    )
    val guidePulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "guide_pulse",
    )

    val crownScales = remember(board.id, board.size) {
        List(board.size * board.size) { Animatable(1f) }
    }
    val xScales = remember(board.id, board.size) {
        List(board.size * board.size) { Animatable(1f) }
    }
    val autoXAlphas = remember(board.id, board.size) {
        List(board.size * board.size) { i -> Animatable(if (i in autoXIndices) 1f else 0f) }
    }
    var lastTappedIndex by remember(board.id) { mutableStateOf<Int?>(null) }
    val tapPulse = remember(board.id) { Animatable(1f) }

    var prevCrowns by remember(board.id, board.size) {
        mutableStateOf(manualMarks.indices.filter { manualMarks[it] == CellMark.CROWN }.toSet())
    }
    var prevUserXs by remember(board.id, board.size) {
        mutableStateOf(manualMarks.indices.filter { manualMarks[it] == CellMark.USER_X }.toSet())
    }
    var prevAutoXs by remember(board.id, board.size) {
        mutableStateOf(autoXIndices)
    }

    LaunchedEffect(board.id, manualMarks) {
        val currentCrowns = manualMarks.indices.filter { manualMarks[it] == CellMark.CROWN }.toSet()
        val addedCrowns = currentCrowns - prevCrowns
        val removedCrowns = prevCrowns - currentCrowns
        prevCrowns = currentCrowns
        for (idx in removedCrowns) {
            if (idx in crownScales.indices) crownScales[idx].snapTo(1f)
        }
        for (idx in addedCrowns) {
            if (idx in crownScales.indices) {
                launch {
                    crownScales[idx].snapTo(0.42f)
                    crownScales[idx].animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            }
        }

        val currentXs = manualMarks.indices.filter { manualMarks[it] == CellMark.USER_X }.toSet()
        val addedXs = currentXs - prevUserXs
        val removedXs = prevUserXs - currentXs
        prevUserXs = currentXs
        for (idx in removedXs) {
            if (idx in xScales.indices) xScales[idx].snapTo(1f)
        }
        for (idx in addedXs) {
            if (idx in xScales.indices) {
                launch {
                    xScales[idx].snapTo(0.65f)
                    xScales[idx].animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                }
            }
        }
    }

    LaunchedEffect(board.id, autoXIndices) {
        val addedAuto = autoXIndices - prevAutoXs
        val removedAuto = prevAutoXs - autoXIndices
        prevAutoXs = autoXIndices
        for (idx in removedAuto) {
            if (idx in autoXAlphas.indices) {
                launch {
                    autoXAlphas[idx].animateTo(0f, animationSpec = tween(durationMillis = 120))
                }
            }
        }
        for (idx in addedAuto) {
            if (idx in autoXAlphas.indices) {
                launch {
                    autoXAlphas[idx].animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    )
                }
            }
        }
    }

    LaunchedEffect(lastTappedIndex) {
        if (lastTappedIndex != null) {
            tapPulse.snapTo(0f)
            tapPulse.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "${board.size} by ${board.size} Crown Grid puzzle board" },
        contentAlignment = Alignment.Center,
    ) {
        val boardDim = minOf(maxWidth - 4.dp, maxHeight - 4.dp, 456.dp).coerceAtLeast(120.dp)
        val outerShape = RoundedCornerShape(16.dp)
        androidx.compose.material3.Surface(
            shape = outerShape,
            color = palette.boardBorderColor,
            border = if (palette.isDark) androidx.compose.foundation.BorderStroke(1.dp, palette.inkBorder) else null,
            shadowElevation = if (palette.isDark) 0.dp else 4.dp,
            modifier = Modifier.size(boardDim),
        ) {
            Canvas(
                modifier = Modifier
                    .size(boardDim)
                    .aspectRatio(1f)
                    .padding(2.5.dp)
                    .clip(RoundedCornerShape(13.5.dp))
                    .onSizeChanged { intSize ->
                        currentZoomState.boardSizePx = intSize.width.toFloat()
                    }
                .onGloballyPositioned { coords ->
                    currentZoomState.boardOriginInRoot = coords.positionInRoot()
                    currentZoomState.boardSizePx = coords.size.width.toFloat()
                }
                .testTag("puzzle_board_canvas")
                .pointerInput(board.id, board.size, zoomState.zoomSupported) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.isConsumed) return@awaitEachGesture
                        val zs = currentZoomState
                        zs.boardSizePx = size.width.toFloat()
                        val cellPx = size.width / board.size.toFloat()

                        fun cellAt(screenPos: Offset): Int? {
                            if (screenPos.x < 0f || screenPos.y < 0f || screenPos.x >= size.width || screenPos.y >= size.height) {
                                return null
                            }
                            val s = zs.scale.coerceAtLeast(1f)
                            val p = zs.panOffset
                            val boardPos = Offset(
                                x = (screenPos.x - p.x) / s,
                                y = (screenPos.y - p.y) / s,
                            )
                            if (boardPos.x < 0f || boardPos.y < 0f || boardPos.x >= size.width || boardPos.y >= size.height) {
                                return null
                            }
                            val col = (boardPos.x / cellPx).toInt().coerceIn(0, board.size - 1)
                            val row = (boardPos.y / cellPx).toInt().coerceIn(0, board.size - 1)
                            return row * board.size + col
                        }

                        val startIdx = cellAt(down.position)
                        var isTapCandidate = true
                        var isDragXActive = false
                        var dragModeMarkX: Boolean? = null
                        var dragUndoOpened = false
                        val visitedDragCells = mutableSetOf<Int>()
                        var activePointerId = down.id
                        var lastPos = down.position

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                if (isTapCandidate && !isDragXActive && startIdx != null && !event.changes.any { it.isConsumed }) {
                                    zs.lastInteractedCellIndex = startIdx
                                    lastTappedIndex = startIdx
                                    currentOnCellTap(startIdx)
                                }
                                break
                            }

                            if (pressed.size >= 2 || event.changes.any { it.isConsumed }) {
                                isTapCandidate = false
                                isDragXActive = false
                                dragModeMarkX = null
                                activePointerId = pressed[0].id
                                lastPos = pressed[0].position
                                continue
                            }

                            val change = pressed[0]
                            if (change.id != activePointerId) {
                                isTapCandidate = false
                                isDragXActive = false
                                dragModeMarkX = null
                                activePointerId = change.id
                                lastPos = change.position
                                continue
                            }

                            val movedDist = hypot(
                                (change.position.x - down.position.x).toDouble(),
                                (change.position.y - down.position.y).toDouble(),
                            ).toFloat()
                            val currPointerCell = cellAt(change.position)
                            val movedPastSlop = movedDist > touchSlop
                            val dragHandler = currentOnDragMarkCell
                            if (zs.zoomSupported && zs.isZoomed) {
                                if (movedPastSlop) {
                                    isTapCandidate = false
                                    val delta = change.position - lastPos
                                    if (delta != Offset.Zero) {
                                        zs.panBy(delta)
                                        change.consume()
                                    }
                                }
                            } else if (!zs.isZoomed && dragHandler != null) {
                                if (currPointerCell == null) {
                                    isTapCandidate = false
                                }
                                if (!isDragXActive && startIdx != null && movedPastSlop && currPointerCell != null && currPointerCell != startIdx) {
                                    isTapCandidate = false
                                    isDragXActive = true
                                    val startMark = currentManualMarks.getOrNull(startIdx)
                                    dragModeMarkX = when (startMark) {
                                        CellMark.EMPTY -> true
                                        CellMark.USER_X -> false
                                        else -> null
                                    }
                                    val initialMode = dragModeMarkX
                                    if (initialMode != null && visitedDragCells.add(startIdx)) {
                                        dragHandler(startIdx, initialMode, !dragUndoOpened)
                                        dragUndoOpened = true
                                        zs.lastInteractedCellIndex = startIdx
                                    }
                                }
                                val activeMode = dragModeMarkX
                                if (isDragXActive && activeMode != null) {
                                    val stepDist = hypot(
                                        (change.position.x - lastPos.x).toDouble(),
                                        (change.position.y - lastPos.y).toDouble(),
                                    ).toFloat()
                                    val steps = ((stepDist / (cellPx * 0.4f)).toInt()).coerceIn(1, 24)
                                    val targetMark = if (activeMode) CellMark.USER_X else CellMark.EMPTY
                                    for (s in 1..steps) {
                                        val t = s.toFloat() / steps.toFloat()
                                        val sample = Offset(
                                            x = lastPos.x + (change.position.x - lastPos.x) * t,
                                            y = lastPos.y + (change.position.y - lastPos.y) * t,
                                        )
                                        val currIdx = cellAt(sample)
                                        if (currIdx != null && visitedDragCells.add(currIdx)) {
                                            val currMark = currentManualMarks.getOrNull(currIdx)
                                            if (currMark != null && currMark != CellMark.CROWN && currMark != targetMark) {
                                                dragHandler(currIdx, activeMode, !dragUndoOpened)
                                                dragUndoOpened = true
                                                zs.lastInteractedCellIndex = currIdx
                                            }
                                        }
                                    }
                                    change.consume()
                                }
                            } else if (movedPastSlop) {
                                isTapCandidate = false
                            }
                            lastPos = change.position
                        }
                    }
                },
        ) {
            val n = board.size
            val cellSize = size.width / n.toFloat()
            val innerDividerStroke = 0.75.dp.toPx()
            val regionBorderStroke = 2.5.dp.toPx()
            val activeScale = zoomState.scale
            val activePan = zoomState.panOffset

            withTransform({
                translate(left = activePan.x, top = activePan.y)
                scale(scaleX = activeScale, scaleY = activeScale, pivot = Offset.Zero)
            }) {
            // 1. Region fills, non-overlapping corner micro-glyphs, highlights, and marks
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val idx = r * n + c
                    val reg = board.regions[idx]
                    val left = c * cellSize
                    val top = r * cellSize
                    val fillColor = palette.regionPalette[reg % palette.regionPalette.size]

                    drawRect(
                        color = fillColor,
                        topLeft = Offset(left, top),
                        size = Size(cellSize + 0.5f, cellSize + 0.5f),
                    )

                    // Subtle top-edge tile bevel for tactile ceramic inlay depth
                    drawLine(
                        color = Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.28f),
                        start = Offset(left + 1.dp.toPx(), top + 0.75.dp.toPx()),
                        end = Offset(left + cellSize - 1.dp.toPx(), top + 0.75.dp.toPx()),
                        strokeWidth = 0.85.dp.toPx(),
                    )

                    // Corner micro-glyph with tight padding & clear contrast so it never collides with X or Crowns
                    drawRegionMicroGlyph(
                        regionId = reg,
                        topLeft = Offset(left, top),
                        cellSize = cellSize,
                        palette = palette,
                    )

                    // Smart Hint scope tint
                    if (activeHint != null && isCellInHintScope(r, c, reg, activeHint, n)) {
                        drawRect(
                            color = palette.hintAzure.copy(alpha = 0.22f),
                            topLeft = Offset(left, top),
                            size = Size(cellSize, cellSize),
                        )
                        drawRect(
                            color = palette.hintAzure.copy(alpha = 0.55f),
                            topLeft = Offset(left + 1.dp.toPx(), top + 1.dp.toPx()),
                            size = Size(cellSize - 2.dp.toPx(), cellSize - 2.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }

                    // Conflict pulse (after 600ms grace delay)
                    if (idx in visibleConflicts) {
                        drawRect(
                            color = palette.conflictCoral.copy(alpha = conflictPulse),
                            topLeft = Offset(left, top),
                            size = Size(cellSize, cellSize),
                        )
                        drawRect(
                            color = palette.conflictCoral,
                            topLeft = Offset(left + 2.dp.toPx(), top + 2.dp.toPx()),
                            size = Size(cellSize - 4.dp.toPx(), cellSize - 4.dp.toPx()),
                            style = Stroke(width = 2.25.dp.toPx()),
                        )
                    }

                    val mark = manualMarks.getOrElse(idx) { CellMark.EMPTY }

                    // Tutorial or Hint target pulse (distinct from placed Crowns)
                    val isTutorialTarget = idx in tutorialHighlightCells && mark != CellMark.CROWN
                    val isPureBatchElim = activeHint != null &&
                        activeHint.targetMark == CellMark.USER_X &&
                        activeHint.batchEliminateIndices.isNotEmpty()
                    val isBatchElimCell = isPureBatchElim && idx in activeHint.batchEliminateIndices
                    val isHintTarget = activeHint != null &&
                        !isPureBatchElim &&
                        activeHint.row == r &&
                        activeHint.col == c
                    if (isTutorialTarget || isHintTarget || isBatchElimCell) {
                        val pulseColor = when {
                            isTutorialTarget || isBatchElimCell -> palette.hintAzure
                            else -> palette.crownGold
                        }
                        val inset = 4.dp.toPx()
                        drawRoundRect(
                            color = pulseColor.copy(alpha = 0.16f * guidePulse),
                            topLeft = Offset(left + inset, top + inset),
                            size = Size(cellSize - inset * 2f, cellSize - inset * 2f),
                            cornerRadius = CornerRadius(8.dp.toPx()),
                        )
                        drawRoundRect(
                            color = pulseColor.copy(alpha = guidePulse),
                            topLeft = Offset(left + inset, top + inset),
                            size = Size(cellSize - inset * 2f, cellSize - inset * 2f),
                            cornerRadius = CornerRadius(8.dp.toPx()),
                            style = Stroke(width = 2.5.dp.toPx()),
                        )
                    }

                    val center = Offset(left + cellSize / 2f, top + cellSize / 2f)
                    if (lastTappedIndex == idx && tapPulse.value < 0.99f) {
                        val rippleProgress = tapPulse.value
                        val rippleAlpha = (1f - rippleProgress) * 0.42f
                        val rippleColor = if (mark == CellMark.CROWN) palette.crownGold else palette.userXColor
                        drawCircle(
                            color = rippleColor.copy(alpha = rippleAlpha),
                            radius = cellSize * (0.16f + 0.28f * rippleProgress),
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }

                    val autoAlpha = autoXAlphas.getOrNull(idx)?.value ?: 0f
                    when {
                        mark == CellMark.CROWN -> {
                            val scale = crownScales[idx].value
                            withTransform({
                                scale(scaleX = scale, scaleY = scale, pivot = center)
                            }) {
                                drawCrownVector(
                                    center = center,
                                    cellSize = cellSize,
                                    palette = palette,
                                )
                            }
                        }
                        mark == CellMark.USER_X -> {
                            val scale = xScales[idx].value
                            withTransform({
                                scale(scaleX = scale, scaleY = scale, pivot = center)
                            }) {
                                drawXMark(
                                    center = center,
                                    cellSize = cellSize,
                                    isAuto = false,
                                    palette = palette,
                                )
                            }
                        }
                        idx in autoXIndices || autoAlpha > 0.02f -> {
                            drawXMark(
                                center = center,
                                cellSize = cellSize,
                                isAuto = true,
                                palette = palette,
                                alphaMultiplier = if (idx in autoXIndices && autoAlpha < 0.02f) 1f else autoAlpha,
                            )
                        }
                    }
                }
            }

            // 2. Subtle 0.75dp inner cell dividers (same-region edges)
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val reg = board.regions[r * n + c]
                    val x = c * cellSize
                    val y = r * cellSize
                    if (c + 1 < n && board.regions[r * n + (c + 1)] == reg) {
                        drawLine(
                            color = palette.boardBorderColor.copy(alpha = 0.26f),
                            start = Offset(x + cellSize, y),
                            end = Offset(x + cellSize, y + cellSize),
                            strokeWidth = innerDividerStroke,
                        )
                    }
                    if (r + 1 < n && board.regions[(r + 1) * n + c] == reg) {
                        drawLine(
                            color = palette.boardBorderColor.copy(alpha = 0.26f),
                            start = Offset(x, y + cellSize),
                            end = Offset(x + cellSize, y + cellSize),
                            strokeWidth = innerDividerStroke,
                        )
                    }
                }
            }

            // 3. Crisp 2.5dp region borders + rounded outer frame
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val reg = board.regions[r * n + c]
                    val x = c * cellSize
                    val y = r * cellSize
                    if (c + 1 < n && board.regions[r * n + (c + 1)] != reg) {
                        drawLine(
                            color = palette.boardBorderColor,
                            start = Offset(x + cellSize, y),
                            end = Offset(x + cellSize, y + cellSize),
                            strokeWidth = regionBorderStroke,
                            cap = StrokeCap.Square,
                        )
                    }
                    if (r + 1 < n && board.regions[(r + 1) * n + c] != reg) {
                        drawLine(
                            color = palette.boardBorderColor,
                            start = Offset(x, y + cellSize),
                            end = Offset(x + cellSize, y + cellSize),
                            strokeWidth = regionBorderStroke,
                            cap = StrokeCap.Square,
                        )
                    }
                }
            }

            drawRoundRect(
                color = palette.boardBorderColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(width = regionBorderStroke * 1.4f),
            )
            }
        }
        }
    }
}

private fun isCellInHintScope(
    row: Int,
    col: Int,
    reg: Int,
    hint: HintResult,
    size: Int,
): Boolean = when (hint.highlightScope) {
    HighlightScope.ROW -> row == hint.highlightIndex
    HighlightScope.COLUMN -> col == hint.highlightIndex
    HighlightScope.REGION -> reg == hint.highlightIndex
    HighlightScope.CELL -> (row * size + col) == hint.highlightIndex
}

private fun DrawScope.drawXMark(
    center: Offset,
    cellSize: Float,
    isAuto: Boolean,
    palette: CrownGridPalette,
    alphaMultiplier: Float = 1f,
) {
    if (isAuto) {
        // Faint, compact Auto-X clearly subordinate to user-placed X
        val half = cellSize * 0.115f
        val strokeW = (cellSize * 0.036f).coerceAtLeast(1.2.dp.toPx())
        val autoColor = palette.autoXColor.copy(alpha = palette.autoXColor.alpha * alphaMultiplier)
        drawLine(
            color = autoColor,
            start = Offset(center.x - half, center.y - half),
            end = Offset(center.x + half, center.y + half),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = autoColor,
            start = Offset(center.x + half, center.y - half),
            end = Offset(center.x - half, center.y + half),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    } else {
        // Crisp user-placed X with subtle halo for pop across every region color
        val half = cellSize * 0.175f
        val strokeW = (cellSize * 0.078f).coerceAtLeast(2.2.dp.toPx())
        val shadowColor = palette.userXShadow
        drawLine(
            color = shadowColor,
            start = Offset(center.x - half, center.y - half + 1.dp.toPx()),
            end = Offset(center.x + half, center.y + half + 1.dp.toPx()),
            strokeWidth = strokeW * 1.15f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = shadowColor,
            start = Offset(center.x + half, center.y - half + 1.dp.toPx()),
            end = Offset(center.x - half, center.y + half + 1.dp.toPx()),
            strokeWidth = strokeW * 1.15f,
            cap = StrokeCap.Round,
        )
        val userColor = palette.userXColor
        drawLine(
            color = userColor,
            start = Offset(center.x - half, center.y - half),
            end = Offset(center.x + half, center.y + half),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = userColor,
            start = Offset(center.x + half, center.y - half),
            end = Offset(center.x - half, center.y + half),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCrownVector(
    center: Offset,
    cellSize: Float,
    palette: CrownGridPalette,
) {
    val w = cellSize * 0.50f
    val h = cellSize * 0.40f
    val cy = center.y + cellSize * 0.03f
    val left = center.x - w / 2f
    val right = center.x + w / 2f
    val bottom = cy + h * 0.44f
    val top = cy - h * 0.48f
    val midY = cy + h * 0.02f

    fun buildCrownPath(dy: Float = 0f): Path = Path().apply {
        moveTo(left + w * 0.08f, bottom - h * 0.16f + dy)
        lineTo(left, top + h * 0.24f + dy)
        lineTo(left + w * 0.27f, midY + dy)
        lineTo(center.x, top + dy)
        lineTo(right - w * 0.27f, midY + dy)
        lineTo(right, top + h * 0.24f + dy)
        lineTo(right - w * 0.08f, bottom - h * 0.16f + dy)
        close()
    }

    val shadowOffset = (cellSize * 0.045f).coerceAtLeast(1.5.dp.toPx())
    val crownShadowPath = buildCrownPath(dy = shadowOffset)
    val crownPath = buildCrownPath()

    // Subtle soft drop shadow so Crown pops even inside red conflict highlights
    drawPath(
        path = crownShadowPath,
        color = palette.crownOutline.copy(alpha = 0.38f),
    )

    // Crisp outline
    drawPath(
        path = crownPath,
        color = palette.crownOutline,
        style = Stroke(width = cellSize * 0.085f, join = StrokeJoin.Round),
    )

    // Luminous gold gradient fill for high contrast on every region color
    drawPath(
        path = crownPath,
        brush = Brush.verticalGradient(
            colors = listOf(palette.crownFillTop, palette.crownFillBottom),
            startY = top,
            endY = bottom,
        ),
    )

    // Subtle specular sheen along the center spire for physical brushed-brass depth
    val sheenPath = Path().apply {
        moveTo(center.x, top + h * 0.05f)
        lineTo(center.x - w * 0.14f, bottom - h * 0.22f)
        lineTo(center.x, bottom - h * 0.22f)
        close()
    }
    drawPath(
        path = sheenPath,
        color = Color.White.copy(alpha = 0.22f),
    )

    // Crown base band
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

    // Crown tip pearls
    val tipRadius = cellSize * 0.040f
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

private fun DrawScope.drawRegionMicroGlyph(
    regionId: Int,
    topLeft: Offset,
    cellSize: Float,
    palette: CrownGridPalette,
) {
    // Positioned cleanly in top-left corner with generous margin away from center X & Crowns
    val glyphColor = palette.microGlyphColor
    val pad = cellSize * 0.135f
    val cx = topLeft.x + pad
    val cy = topLeft.y + pad
    val r = (cellSize * 0.050f).coerceAtLeast(1.8.dp.toPx())
    val stroke = (cellSize * 0.024f).coerceAtLeast(1.dp.toPx())

    when (regionId % 8) {
        0 -> { // Solid dot
            drawCircle(color = glyphColor, radius = r * 0.78f, center = Offset(cx, cy))
        }
        1 -> { // Hollow ring
            drawCircle(
                color = glyphColor,
                radius = r * 0.85f,
                center = Offset(cx, cy),
                style = Stroke(width = stroke),
            )
        }
        2 -> { // Diamond
            val p = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(p, color = glyphColor, style = Stroke(width = stroke))
        }
        3 -> { // Triangle
            val p = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy + r * 0.8f)
                lineTo(cx - r, cy + r * 0.8f)
                close()
            }
            drawPath(p, color = glyphColor, style = Stroke(width = stroke))
        }
        4 -> { // Plus
            drawLine(glyphColor, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(glyphColor, Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = stroke, cap = StrokeCap.Round)
        }
        5 -> { // Horizontal bar
            drawLine(glyphColor, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
        }
        6 -> { // Chevron
            val p = Path().apply {
                moveTo(cx - r, cy + r * 0.4f)
                lineTo(cx, cy - r * 0.5f)
                lineTo(cx + r, cy + r * 0.4f)
            }
            drawPath(p, color = glyphColor, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
        else -> { // Hollow square
            drawRect(
                color = glyphColor,
                topLeft = Offset(cx - r * 0.8f, cy - r * 0.8f),
                size = Size(r * 1.6f, r * 1.6f),
                style = Stroke(width = stroke),
            )
        }
    }
}
