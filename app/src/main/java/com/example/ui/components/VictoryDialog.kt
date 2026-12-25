package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.engine.SeededPuzzles
import com.example.ui.VictorySummary
import com.example.ui.theme.CrownGridPalette
import com.example.ui.theme.CrownGridTheme
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VictoryDialog(
    summary: VictorySummary,
    onContinueNext: () -> Unit,
    onBackToHub: () -> Unit,
    onShareResult: (() -> Unit)? = null,
) {
    val palette = CrownGridTheme.palette
    val isTutorial = summary.board.id == SeededPuzzles.tutorialBoard.id
    val entranceScale = remember { Animatable(0.84f) }
    LaunchedEffect(summary.board.id) {
        entranceScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "victory_sparkles")
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
        ),
        label = "shimmer_phase",
    )

    val dialogShape = RoundedCornerShape(22.dp)

    Dialog(onDismissRequest = onBackToHub) {
        Surface(
            shape = dialogShape,
            color = palette.card,
            border = BorderStroke(1.dp, palette.stroke),
            shadowElevation = if (palette.isDark) 0.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = entranceScale.value
                    scaleY = entranceScale.value
                }
                .testTag("victory_dialog"),
        ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Celebratory geometric confetti
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                    ) {
                        val centerX = size.width / 2f
                        val centerY = size.height * 0.48f
                        for (i in 0 until 14) {
                            val angle = shimmer + i * (2f * Math.PI.toFloat() / 14f)
                            val radius = 44.dp.toPx() + (i % 3) * 18.dp.toPx()
                            val px = centerX + cos(angle) * radius * 1.45f
                            val py = centerY + sin(angle * 1.3f) * radius * 0.55f
                            val dotColor = if (i % 2 == 0) palette.heroFill else palette.regionPalette[i % palette.regionPalette.size]
                            drawCircle(
                                color = dotColor.copy(alpha = 0.72f),
                                radius = (3f + (i % 3)).dp.toPx(),
                                center = Offset(px, py),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Refined Gold Trophy Badge
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.heroFill,
                            shadowElevation = if (palette.isDark) 0.dp else 2.dp,
                            modifier = Modifier.size(64.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "Puzzle Solved",
                                    tint = palette.onHeroFill,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (isTutorial) "Ready to Play!" else "Grid Crowned",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = summary.board.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textSecondary,
                        )

                        if (summary.starsEarned > 0 && !isTutorial) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("victory_stars_row"),
                            ) {
                                for (s in 1..3) {
                                    val earned = s <= summary.starsEarned
                                    Icon(
                                        imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = if (s == 1) "Earned ${summary.starsEarned} of 3 stars" else null,
                                        tint = if (earned) palette.crownGold else palette.textMuted.copy(alpha = 0.55f),
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            if (summary.starHeadline.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = summary.starHeadline,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.crownGoldBright,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            if (summary.parSeconds > 0) {
                                Text(
                                    text = "Par ${formatDuration(summary.parSeconds)} · Hints ${summary.hintsUsed}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        if (summary.isNewPersonalBest && !isTutorial) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.successEmerald,
                                border = BorderStroke(1.dp, palette.stroke),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    CrownBrandIcon(
                                        tint = palette.onCrownGold,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "NEW PERSONAL BEST!",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = palette.onCrownGold,
                                    )
                                }
                            }
                        }

                        summary.unlockMilestoneText?.let { milestone ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.heroFill.copy(alpha = if (palette.isDark) 0.16f else 0.45f),
                                border = BorderStroke(1.dp, palette.stroke),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("victory_milestone_banner"),
                            ) {
                                Text(
                                    text = milestone,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (palette.isDark) palette.heroFill else palette.onHeroFill,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatPill(
                                label = "TIME",
                                value = formatDuration(summary.elapsedSeconds),
                                palette = palette,
                                modifier = Modifier.weight(1f),
                            )
                            StatPill(
                                label = "MOVES",
                                value = summary.movesCount.toString(),
                                palette = palette,
                                modifier = Modifier.weight(1f),
                            )
                            if (!isTutorial) {
                                StatPill(
                                    label = "BEST",
                                    value = formatDuration(summary.personalBestSeconds),
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        if (summary.showDailyStreakBanner && summary.streakAfterSolve > 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardHigh,
                                border = BorderStroke(1.dp, palette.stroke),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = palette.crownGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "${summary.streakAfterSolve}-Day Daily Streak!",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = palette.textPrimary,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        NeoButton(
                            onClick = onContinueNext,
                            containerColor = palette.heroFill,
                            contentColor = palette.onHeroFill,
                            minHeight = 50.dp,
                            shadowOffset = 3.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("victory_next_button"),
                        ) {
                            Text(
                                text = when {
                                    isTutorial -> "START WARMUP #1"
                                    summary.board.isDaily -> "VIEW DAILY CALENDAR"
                                    else -> "NEXT PUZZLE"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }

                        if (!isTutorial && onShareResult != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            NeoButton(
                                onClick = onShareResult,
                                containerColor = palette.cardHigh,
                                contentColor = palette.textPrimary,
                                minHeight = 48.dp,
                                shadowOffset = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("victory_share_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = palette.crownGold,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = "Share Result",
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        NeoButton(
                            onClick = onBackToHub,
                            containerColor = palette.card,
                            contentColor = palette.textPrimary,
                            minHeight = 48.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("victory_hub_button"),
                        ) {
                            Text(
                                text = "Back to Hub",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
private fun StatPill(
    label: String,
    value: String,
    palette: CrownGridPalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = palette.cardHigh,
        border = BorderStroke(1.dp, palette.stroke),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = palette.textPrimary,
            )
        }
    }
}
