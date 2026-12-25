package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DifficultyStats
import com.example.domain.model.DifficultyTier
import com.example.domain.model.GameProgress
import com.example.ui.theme.CrownGridPalette
import com.example.ui.theme.CrownGridTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsBottomSheet(
    progress: GameProgress,
    isProUnlocked: Boolean = false,
    onShareClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = CrownGridTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var revealProgress by remember { mutableStateOf(false) }
    var showZeroShareNotice by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        revealProgress = true
    }

    val targetOverallRatio = if (revealProgress) (progress.overallWinRateRatio ?: 0f) else 0f
    val animatedOverallRatio by animateFloatAsState(
        targetValue = targetOverallRatio,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "overall_win_rate_bar",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bg,
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { TactileSheetDragHandle() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("stats_bottom_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Player Stats",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Completed & abandoned boards · 5×5 to 8×8",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val canShare = progress.totalGamesPlayed > 0
                        TactileIconSquareButton(
                            onClick = {
                                if (canShare) {
                                    onShareClick()
                                } else {
                                    showZeroShareNotice = true
                                }
                            },
                            contentDescription = stringResource(R.string.cd_share_stats),
                            icon = Icons.Rounded.IosShare,
                            tint = if (canShare) palette.onHeroFill else palette.textMuted,
                            containerColor = if (canShare) palette.heroFill else palette.card,
                            modifier = Modifier.testTag("stats_share_button"),
                        )
                        TactileIconSquareButton(
                            onClick = onDismiss,
                            contentDescription = "Close statistics",
                            icon = Icons.Rounded.Close,
                            tint = palette.textPrimary,
                            modifier = Modifier.testTag("stats_close_button"),
                        )
                    }
                }

                // Zero-State Guidance
                if (progress.totalGamesPlayed == 0) {
                    NeoCard(
                        backgroundColor = palette.card,
                        borderColor = if (showZeroShareNotice) palette.crownGold else palette.stroke,
                        shadowOffset = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stats_empty_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.heroFill,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Insights,
                                        contentDescription = null,
                                        tint = palette.onHeroFill,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                            Text(
                                text = if (showZeroShareNotice) {
                                    "Finish at least one 5×5–8×8 board first to unlock your shareable scorecard!"
                                } else {
                                    "Finish or abandon a 5×5–8×8 board to build your ledger. Paused games and Reset Board never hurt your win rate."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (showZeroShareNotice) palette.crownGoldBright else palette.textSecondary,
                            )
                        }
                    }
                }

                // Overall Hero KPI Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NeoCard(
                        backgroundColor = palette.heroFill,
                        borderColor = palette.stroke,
                        shadowOffset = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("stats_games_played_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "GAMES PLAYED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.onHeroFill.copy(alpha = 0.78f),
                            )
                            Text(
                                text = "${progress.totalGamesPlayed}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.onHeroFill,
                            )
                            Text(
                                text = "${progress.totalWins} won · ${progress.totalAbandoned} quit",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.onHeroFill.copy(alpha = 0.85f),
                            )
                        }
                    }

                    val winRatePct = progress.overallWinRatePercent
                    val winRateColor = winRateColorFor(winRatePct, palette)
                    NeoCard(
                        backgroundColor = palette.card,
                        borderColor = palette.stroke,
                        shadowOffset = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("stats_win_rate_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "WIN RATE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary,
                            )
                            Text(
                                text = winRatePct?.let { "$it%" } ?: "--",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = winRateColor,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.cardHigh,
                                border = BorderStroke(1.dp, palette.stroke),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                            ) {
                                if (winRatePct != null) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedOverallRatio.coerceIn(0f, 1f))
                                                .fillMaxHeight()
                                                .background(winRateColor),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = progress.overallAverageSeconds?.let { "Avg ${formatDuration(it)}" }
                                    ?: "No solves yet",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.textSecondary,
                            )
                        }
                    }
                }

                // Best Streaks Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_streaks_card"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StreakMetricCard(
                        icon = Icons.Rounded.EmojiEvents,
                        label = "BEST WIN STREAK",
                        bestValue = "${progress.bestWinStreak}",
                        currentLabel = "Now: ${progress.currentWinStreak}",
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                    StreakMetricCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = "BEST DAILY STREAK",
                        bestValue = "${progress.longestStreak}d",
                        currentLabel = "Now: ${progress.currentStreak}d",
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Section Header for Difficulties
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "By Difficulty",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "5×5 TO 8×8",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textMuted,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DifficultyTier.entries.forEachIndexed { index, tier ->
                        val stats = progress.statsForTier(tier)
                        val isUnlocked = progress.isTierUnlocked(tier, isProUnlocked)
                        val accentColor = palette.regionPalette[index % palette.regionPalette.size]
                        DifficultyStatCard(
                            tier = tier,
                            stats = stats,
                            isUnlocked = isUnlocked,
                            accentColor = accentColor,
                            revealProgress = revealProgress,
                            palette = palette,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakMetricCard(
    icon: ImageVector,
    label: String,
    bestValue: String,
    currentLabel: String,
    palette: CrownGridPalette,
    modifier: Modifier = Modifier,
) {
    NeoCard(
        backgroundColor = palette.card,
        borderColor = palette.stroke,
        shadowOffset = 2.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.crownGold,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = bestValue,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = palette.crownGoldBright,
                )
                Text(
                    text = currentLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun DifficultyStatCard(
    tier: DifficultyTier,
    stats: DifficultyStats,
    isUnlocked: Boolean,
    accentColor: Color,
    revealProgress: Boolean,
    palette: CrownGridPalette,
) {
    val winRatePct = stats.winRatePercent
    val winRateColor = winRateColorFor(winRatePct, palette)
    val targetRatio = if (revealProgress) (stats.winRateRatio ?: 0f) else 0f
    val animatedTierRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "tier_win_rate_${tier.name}",
    )

    NeoCard(
        backgroundColor = palette.card,
        borderColor = palette.stroke,
        shadowOffset = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_tier_${tier.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isUnlocked) accentColor else palette.cardHigh,
                    border = if (isUnlocked) null else BorderStroke(1.dp, palette.stroke),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tier.gridLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (isUnlocked) palette.textPrimary else palette.textMuted,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = tier.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isUnlocked) palette.textPrimary else palette.textSecondary,
                        )
                        if (!isUnlocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "${tier.title} locked",
                                tint = palette.textMuted,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Text(
                        text = when {
                            stats.gamesPlayed > 0 -> "${stats.wins} won · ${stats.abandoned} quit"
                            isUnlocked -> "No completed or abandoned games yet"
                            else -> "Unlock in Campaign to start tracking"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (isUnlocked) palette.textSecondary else palette.textMuted,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.cardHigh,
                    border = BorderStroke(1.dp, if (winRatePct != null) winRateColor.copy(alpha = 0.6f) else palette.stroke),
                ) {
                    Text(
                        text = winRatePct?.let { "$it% win" } ?: "--",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = winRateColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.cardHigh,
                border = BorderStroke(1.dp, palette.stroke),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TierMetricColumn(
                        label = "PLAYED",
                        value = "${stats.gamesPlayed}",
                        valueColor = palette.textPrimary,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                    TierMetricColumn(
                        label = "AVG TIME",
                        value = stats.averageSolveSeconds?.let(::formatDuration) ?: "--",
                        valueColor = if (stats.averageSolveSeconds != null) palette.hintAzure else palette.textMuted,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                    TierMetricColumn(
                        label = "BEST TIME",
                        value = stats.bestTimeSeconds?.let(::formatDuration) ?: "--",
                        valueColor = if (stats.bestTimeSeconds != null) palette.crownGold else palette.textMuted,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (stats.gamesPlayed > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.cardHigh,
                    border = BorderStroke(1.dp, palette.stroke),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedTierRatio.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(winRateColor),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TierMetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    palette: CrownGridPalette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
            color = valueColor,
        )
    }
}

private fun winRateColorFor(winRatePercent: Int?, palette: CrownGridPalette): Color = when {
    winRatePercent == null -> palette.textMuted
    winRatePercent >= 75 -> palette.successEmerald
    winRatePercent >= 50 -> palette.crownGold
    else -> palette.textPrimary
}
