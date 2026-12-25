package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CellMark
import com.example.ui.GameUiState
import com.example.ui.components.BannerAdSlot
import com.example.ui.components.BoardZoomState
import com.example.ui.components.CrownBrandIcon
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.PuzzleBoardCanvas
import com.example.ui.components.computeSmartFocusNormalized
import com.example.ui.components.formatDuration
import com.example.ui.theme.CrownGridTheme
import java.util.Locale
import kotlin.math.hypot

@Composable
fun GameScreen(
    gameState: GameUiState,
    tutorialStep: Int?,
    isAdFree: Boolean,
    hasUnlimitedUndos: Boolean,
    hintBalance: Int,
    formattedRemoveAdsPrice: String,
    onBack: () -> Unit,
    onSkipTutorial: () -> Unit,
    onCellTap: (Int) -> Unit,
    onDragMarkCell: ((index: Int, markAsX: Boolean, startNewUndoEntry: Boolean) -> Unit)? = null,
    onUndo: () -> Unit,
    onSmartHint: () -> Unit,
    onDismissHint: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    BackHandler { onBack() }

    val palette = CrownGridTheme.palette
    val animatedBg by animateColorAsState(palette.bg, tween(260), label = "game_bg")
    val coroutineScope = rememberCoroutineScope()

    val zoomSupported = tutorialStep == null && gameState.board.size >= 5
    val isSmartZoomTier = tutorialStep == null && gameState.board.size >= 7
    val zoomState = remember(gameState.board.id, zoomSupported, isSmartZoomTier) {
        BoardZoomState(zoomSupported = zoomSupported, isSmartZoomTier = isSmartZoomTier)
    }
    val currentZoomState by rememberUpdatedState(zoomState)

    LaunchedEffect(gameState.board.id) {
        zoomState.snapReset()
    }
    LaunchedEffect(gameState.isSolved) {
        if (gameState.isSolved && zoomState.isZoomed) {
            zoomState.animateTo(this, targetScale = 1f)
        }
    }
    LaunchedEffect(gameState.manualMarks) {
        if (gameState.manualMarks.all { it == CellMark.EMPTY } &&
            gameState.undoStack.isNotEmpty() &&
            zoomState.isZoomed
        ) {
            zoomState.animateTo(this, targetScale = 1f)
        }
    }
    LaunchedEffect(gameState.activeHint) {
        val hint = gameState.activeHint ?: return@LaunchedEffect
        val boardPx = zoomState.boardSizePx
        if (zoomState.isZoomed && boardPx > 0f) {
            val n = gameState.board.size.toFloat()
            val cellNorm = Offset((hint.col + 0.5f) / n, (hint.row + 0.5f) / n)
            val screenPt = Offset(
                x = cellNorm.x * boardPx * zoomState.scale + zoomState.panOffset.x,
                y = cellNorm.y * boardPx * zoomState.scale + zoomState.panOffset.y,
            )
            val margin = boardPx * 0.14f
            if (screenPt.x < margin || screenPt.x > boardPx - margin || screenPt.y < margin || screenPt.y > boardPx - margin) {
                zoomState.animateTo(this, targetScale = zoomState.scale, focusNormalized = cellNorm)
            }
        }
    }

    val placedCrowns = gameState.manualMarks.count { it == CellMark.CROWN }
    val tutorialHighlightCells = when (tutorialStep) {
        0 -> setOf(1)
        1 -> setOf(7)
        2 -> setOf(8, 14).filter { gameState.manualMarks.getOrNull(it) != CellMark.CROWN }.toSet()
        else -> emptySet()
    }
    val undoEnabled = gameState.undoStack.isNotEmpty() && !gameState.isLoading && !gameState.isSolved
    val remainingUndos = if (tutorialStep != null) null else gameState.remainingUndos(hasUnlimitedUndos)
    val undoEmptyNeedsRefill = remainingUndos != null && remainingUndos <= 0 && undoEnabled
    val hasHints = hintBalance > 0
    val hintEnabled = !gameState.isLoading && !gameState.isSolved && tutorialStep == null

    Scaffold(
        containerColor = animatedBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NeoButton(
                        onClick = onUndo,
                        enabled = undoEnabled,
                        containerColor = if (undoEmptyNeedsRefill) palette.cardHigh else palette.card,
                        contentColor = if (undoEmptyNeedsRefill) palette.crownGold else palette.textPrimary,
                        borderColor = if (undoEmptyNeedsRefill) palette.crownGold else palette.stroke,
                        minHeight = 50.dp,
                        shadowOffset = 3.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("undo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                remainingUndos == null -> "Undo"
                                remainingUndos > 0 -> "Undo ($remainingUndos)"
                                else -> "Undo +5"
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }

                    if (hasHints) {
                        NeoButton(
                            onClick = onSmartHint,
                            enabled = hintEnabled,
                            containerColor = palette.heroFill,
                            contentColor = palette.onHeroFill,
                            borderColor = palette.stroke,
                            minHeight = 50.dp,
                            shadowOffset = 3.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .testTag("smart_hint_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Hint ($hintBalance)",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    } else {
                        NeoButton(
                            onClick = onSmartHint,
                            enabled = hintEnabled,
                            containerColor = palette.cardHigh,
                            contentColor = palette.crownGold,
                            borderColor = if (hintEnabled) palette.crownGold else palette.stroke.copy(alpha = 0.55f),
                            minHeight = 50.dp,
                            shadowOffset = 3.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .testTag("smart_hint_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Get Hint",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                }

                BannerAdSlot(
                    isAdFree = isAdFree,
                    formattedRemoveAdsPrice = formattedRemoveAdsPrice,
                    onUpgradeClick = onOpenShop,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(animatedBg)
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    GameIconSquare(
                        onClick = onBack,
                        contentDescription = "Back",
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        tint = palette.textPrimary,
                        testTag = "game_back_button",
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    ) {
                        Text(
                            text = gameState.board.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.stroke),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    CrownBrandIcon(
                                        tint = palette.crownGold,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "$placedCrowns/${gameState.board.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = palette.crownGold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                )
                                Text(
                                    text = formatDuration(gameState.elapsedSeconds),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                if (gameState.board.isCurated && tutorialStep == null) {
                                    val parSec = gameState.board.difficulty.parSeconds
                                    val onParPace = gameState.elapsedSeconds <= parSec
                                    Text(
                                        text = "·",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                    )
                                    Text(
                                        text = "Par ${formatDuration(parSec)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (onParPace) palette.successEmerald else palette.textMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    GameIconSquare(
                        onClick = onOpenSettings,
                        contentDescription = "Settings",
                        icon = Icons.Rounded.Settings,
                        tint = palette.textPrimary,
                        testTag = "game_settings_button",
                    )
                }

                if (tutorialStep != null) {
                    val remainingCrowns = (gameState.board.size - placedCrowns).coerceAtLeast(0)
                    TutorialGuideCard(
                        step = tutorialStep,
                        remainingCrowns = remainingCrowns,
                        hasConflict = gameState.visibleConflicts.isNotEmpty(),
                        onSkip = onSkipTutorial,
                    )
                } else {
                    val conflictVisible = gameState.visibleConflicts.isNotEmpty()
                    val bannerMode = when {
                        gameState.activeHint != null -> 2
                        conflictVisible -> 1
                        else -> 0
                    }
                    AnimatedContent(
                        targetState = bannerMode,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(),
                        label = "game_status_banner",
                    ) { mode ->
                        when (mode) {
                            2 -> {
                                val hint = gameState.activeHint
                                if (hint != null) {
                                    NeoCard(
                                        backgroundColor = palette.cardHigh,
                                        borderColor = palette.hintAzure,
                                        cornerRadius = 14.dp,
                                        shadowOffset = 2.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp)
                                            .testTag("smart_hint_banner"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = palette.hintAzure,
                                                modifier = Modifier.size(30.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Lightbulb,
                                                        contentDescription = null,
                                                        tint = palette.onCrownGold,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = hint.explanation,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = palette.textPrimary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(
                                                onClick = onDismissHint,
                                                modifier = Modifier.size(48.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Dismiss hint",
                                                    tint = palette.textSecondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            1 -> {
                                NeoCard(
                                    backgroundColor = palette.conflictBannerBg,
                                    borderColor = palette.conflictCoral,
                                    cornerRadius = 14.dp,
                                    shadowOffset = 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                        .testTag("conflict_alert_banner"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = palette.conflictCoral,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "Crowns can't touch or share a row, column, or region.",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.conflictBannerText,
                                        )
                                    }
                                }
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 36.dp)
                                        .padding(vertical = 4.dp)
                                        .testTag("rule_hint_banner"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = when {
                                            zoomState.isZoomed -> "DRAG TO PAN  ·  PINCH TO ZOOM  ·  1× TO RESET"
                                            isSmartZoomTier -> "DRAG = X  ·  2 TAPS = CROWN  ·  PINCH TO ZOOM"
                                            else -> "TAP / DRAG = X  ·  2 TAPS = CROWN"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.55.sp,
                                        ),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .onGloballyPositioned { coords ->
                            currentZoomState.zoomContainerOriginInRoot = coords.positionInRoot()
                        }
                        .pointerInput(gameState.board.id, zoomSupported) {
                            if (!zoomSupported) return@pointerInput
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                var prevCentroid = Offset.Zero
                                var prevSpan = 0f
                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) break
                                    val zs = currentZoomState
                                    if (pressed.size >= 2) {
                                        val p1 = pressed[0].position
                                        val p2 = pressed[1].position
                                        val centroid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                                        val span = hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble()).toFloat()
                                        if (prevSpan > 10f && span > 10f) {
                                            val boardOffset = zs.boardOriginInRoot - zs.zoomContainerOriginInRoot
                                            zs.snapTransform(
                                                zoomChange = span / prevSpan,
                                                panChange = centroid - prevCentroid,
                                                centroid = centroid - boardOffset,
                                            )
                                        }
                                        prevCentroid = centroid
                                        prevSpan = span
                                        pressed.forEach { it.consume() }
                                    } else {
                                        prevSpan = 0f
                                    }
                                }
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (gameState.isLoading) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                color = palette.crownGold,
                                strokeWidth = 3.dp,
                            )
                            Text(
                                text = "Generating unique ${gameState.board.size}×${gameState.board.size} grid…",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textSecondary,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            PuzzleBoardCanvas(
                                board = gameState.board,
                                manualMarks = gameState.manualMarks,
                                autoXIndices = gameState.autoXIndices,
                                visibleConflicts = gameState.visibleConflicts,
                                activeHint = gameState.activeHint,
                                tutorialHighlightCells = tutorialHighlightCells,
                                zoomState = zoomState,
                                onCellTap = onCellTap,
                                onDragMarkCell = if (tutorialStep == null) onDragMarkCell else null,
                            )
                        }

                        if (zoomSupported) {
                            Spacer(modifier = Modifier.height(10.dp))
                            BoardZoomPillRow(
                                zoomState = zoomState,
                                isSmartZoomTier = isSmartZoomTier,
                                onZoomOut = {
                                    val nextScale = (zoomState.scale - 0.4f).coerceAtLeast(1f)
                                    zoomState.animateTo(coroutineScope, targetScale = nextScale)
                                },
                                onZoomIn = {
                                    val nextScale = (zoomState.scale + 0.4f).coerceAtMost(2.6f)
                                    val focus = if (!zoomState.isZoomed) {
                                        computeSmartFocusNormalized(
                                            board = gameState.board,
                                            manualMarks = gameState.manualMarks,
                                            activeHint = gameState.activeHint,
                                            lastInteractedCellIndex = zoomState.lastInteractedCellIndex,
                                        )
                                    } else {
                                        null
                                    }
                                    zoomState.animateTo(coroutineScope, targetScale = nextScale, focusNormalized = focus)
                                },
                                onCycleZoom = {
                                    val nextScale = when {
                                        zoomState.scale < 1.15f -> if (isSmartZoomTier) 1.8f else 1.6f
                                        isSmartZoomTier && zoomState.scale < 2.15f -> 2.4f
                                        else -> 1f
                                    }
                                    val focus = if (zoomState.scale < 1.15f && nextScale > 1.05f) {
                                        computeSmartFocusNormalized(
                                            board = gameState.board,
                                            manualMarks = gameState.manualMarks,
                                            activeHint = gameState.activeHint,
                                            lastInteractedCellIndex = zoomState.lastInteractedCellIndex,
                                        )
                                    } else {
                                        null
                                    }
                                    zoomState.animateTo(coroutineScope, targetScale = nextScale, focusNormalized = focus)
                                },
                                onResetZoom = {
                                    zoomState.animateTo(coroutineScope, targetScale = 1f)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameIconSquare(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
) {
    val palette = CrownGridTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = shape,
            color = palette.card,
            border = BorderStroke(1.dp, palette.stroke),
            shadowElevation = if (palette.isDark) 0.dp else 1.5.dp,
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun TutorialGuideCard(
    step: Int,
    remainingCrowns: Int,
    hasConflict: Boolean,
    onSkip: () -> Unit,
) {
    val palette = CrownGridTheme.palette
    val crownWord = if (remainingCrowns == 1) "Crown" else "Crowns"
    val (badge, message) = when {
        hasConflict -> "CONFLICT DETECTED" to
            "Crowns can't touch or share a row, column, or region. Tap a highlighted Crown to clear it."
        step == 0 -> "STEP 1 OF 3 · $remainingCrowns $crownWord LEFT" to
            "Tap once to mark X, twice to place a Crown. Tap the glowing blue tile twice to crown the single-cell region."
        step == 1 -> "STEP 2 OF 3 · $remainingCrowns $crownWord LEFT" to
            "Smart Assist auto-X'd impossible cells! Only one valid cell remains in the top-right region — tap it twice for a Crown."
        remainingCrowns == 1 -> "FINAL STEP · 1 CROWN LEFT" to
            "One Crown remains! Tap the glowing blue tile twice to finish the grid."
        else -> "STEP 3 OF 3 · $remainingCrowns $crownWord LEFT" to
            "Place the final $remainingCrowns $crownWord in the glowing blue tiles to complete the grid."
    }
    val accentColor = if (hasConflict) palette.conflictCoral else palette.hintAzure

    NeoCard(
        backgroundColor = if (hasConflict) palette.conflictBannerBg else palette.cardHigh,
        borderColor = accentColor,
        cornerRadius = 16.dp,
        shadowOffset = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("tutorial_guide_card"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor,
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.onCrownGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("tutorial_skip_button"),
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary,
                    )
                }
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = if (hasConflict) palette.conflictBannerText else palette.textPrimary,
            )
        }
    }
}

@Composable
private fun BoardZoomPillRow(
    zoomState: BoardZoomState,
    isSmartZoomTier: Boolean,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onCycleZoom: () -> Unit,
    onResetZoom: () -> Unit,
) {
    val palette = CrownGridTheme.palette
    val isZoomed = zoomState.isZoomed
    val canZoomOut = zoomState.scale > 1.02f
    val canZoomIn = zoomState.scale < 2.55f
    val scaleLabel = String.format(Locale.US, "%.1f×", zoomState.scale)
    val shape = RoundedCornerShape(12.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = shape,
            color = palette.card,
            border = BorderStroke(
                1.dp,
                if (isZoomed) palette.crownGold else palette.stroke,
            ),
            shadowElevation = if (palette.isDark) 0.dp else 2.dp,
        ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(48.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(enabled = canZoomOut, onClick = onZoomOut)
                            .testTag("board_zoom_out_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = "Zoom out",
                            tint = if (canZoomOut) palette.textPrimary else palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    VerticalDivider(
                        thickness = 1.dp,
                        color = palette.stroke,
                        modifier = Modifier.height(24.dp),
                    )

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(onClick = onCycleZoom)
                            .padding(horizontal = 14.dp)
                            .testTag("board_zoom_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                isZoomed -> scaleLabel
                                isSmartZoomTier -> "Smart $scaleLabel"
                                else -> scaleLabel
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (isZoomed) palette.crownGoldBright else palette.textPrimary,
                        )
                    }

                    VerticalDivider(
                        thickness = 1.dp,
                        color = palette.stroke,
                        modifier = Modifier.height(24.dp),
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(enabled = canZoomIn, onClick = onZoomIn)
                            .testTag("board_zoom_in_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Zoom in",
                            tint = if (canZoomIn) palette.crownGold else palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                }
            }
        }

        if (isZoomed) {
            NeoButton(
                onClick = onResetZoom,
                containerColor = palette.heroFill,
                contentColor = palette.onHeroFill,
                borderColor = palette.stroke,
                minHeight = 48.dp,
                fillWidth = false,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.testTag("board_zoom_reset_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ZoomOutMap,
                    contentDescription = "Reset zoom to 1x",
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "1×",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }
    }
}
