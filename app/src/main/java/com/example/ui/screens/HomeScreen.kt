package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SimpleDate
import com.example.domain.engine.PuzzleGenerator
import com.example.domain.engine.SeededPuzzles
import com.example.domain.model.DifficultyTier
import com.example.domain.model.GameProgress
import com.example.ui.components.BannerAdSlot
import com.example.ui.components.CrownBrandIcon
import com.example.ui.components.MiniBoardShowcase
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.formatDuration
import com.example.ui.theme.CrownGridTheme

@Composable
fun HomeScreen(
    progress: GameProgress,
    isAdFree: Boolean,
    isProUnlocked: Boolean,
    isVaultUnlocked: Boolean,
    hintBalance: Int,
    formattedRemoveAdsPrice: String,
    onPlayTodayDaily: () -> Unit,
    onRepairYesterdayStreak: (String) -> Unit,
    onOpenDailyCalendar: () -> Unit,
    onResumeActive: () -> Unit,
    onSelectTier: (DifficultyTier) -> Unit,
    onOpenStats: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit,
    onReplayTutorial: () -> Unit,
) {
    val palette = CrownGridTheme.palette
    val animatedBg by animateColorAsState(palette.bg, tween(280), label = "home_bg")

    val today = SimpleDate.today()
    val todayKey = today.toKey()
    val yesterdayKey = today.plusDays(-1).toKey()
    val canRepairYesterday = progress.canRepairYesterday(today)
    val potentialStreak = progress.yesterdayPotentialStreak(today)
    val todayTier = PuzzleGenerator.difficultyForDate(todayKey)
    val todayBest = progress.dailyCompletions[todayKey]

    Scaffold(
        containerColor = animatedBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding()) {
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Bold Editorial Game Masthead
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.heroFill,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CrownBrandIcon(
                                        tint = palette.onHeroFill,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Crown Grid",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 25.sp,
                                        letterSpacing = (-0.2).sp,
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "LOGIC PUZZLE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Hint Balance / Shop Chip (48dp touch target)
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenShop)
                                    .testTag("home_shop_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.card,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isProUnlocked || isVaultUnlocked) palette.successEmerald else palette.stroke,
                                    ),
                                    shadowElevation = if (palette.isDark) 0.dp else 1.dp,
                                    modifier = Modifier.height(38.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lightbulb,
                                            contentDescription = stringResource(R.string.cd_shop),
                                            tint = if (palette.isDark) palette.heroFill else palette.crownGold,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "$hintBalance",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }

                            TactileIconSquare(
                                onClick = onOpenStats,
                                contentDescription = stringResource(R.string.cd_stats),
                                icon = Icons.Rounded.BarChart,
                                tint = palette.textPrimary,
                                testTag = "home_stats_button",
                            )
                            TactileIconSquare(
                                onClick = onOpenSettings,
                                contentDescription = "Settings",
                                icon = Icons.Rounded.Settings,
                                tint = palette.textPrimary,
                                testTag = "home_settings_button",
                            )
                        }
                    }
                }

                // Signature Poster Daily Challenge Hero Card (with live Mini 4×4 Board!)
                item {
                    NeoCard(
                        backgroundColor = palette.card,
                        cornerRadius = 20.dp,
                        shadowOffset = 4.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            // Top sunshine-gold color-blocked showcase strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.heroFill)
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.onHeroFill,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                                    contentDescription = null,
                                                    tint = palette.heroFill,
                                                    modifier = Modifier.size(12.dp),
                                                )
                                                Text(
                                                    text = "${progress.currentStreak}D",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    color = palette.heroFill,
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.White.copy(alpha = 0.72f),
                                            border = BorderStroke(1.dp, palette.onHeroFill.copy(alpha = 0.18f)),
                                        ) {
                                            Text(
                                                text = todayTier.gridLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.onHeroFill,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Daily\nChallenge",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 28.sp,
                                            lineHeight = 30.sp,
                                        ),
                                        color = palette.onHeroFill,
                                    )
                                    Text(
                                        text = "${today.shortDisplayLabel()} • ${todayTier.title}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.onHeroFill.copy(alpha = 0.80f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                MiniBoardShowcase(
                                    modifier = Modifier.size(92.dp),
                                )
                            }

                            // Subtle 1dp horizontal hairline separating poster art & controls
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(palette.stroke),
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (canRepairYesterday) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.cardHigh,
                                        border = BorderStroke(1.dp, palette.stroke),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onRepairYesterdayStreak(yesterdayKey) }
                                            .testTag("home_repair_streak_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = palette.crownGold,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Missed yesterday · Save $potentialStreak-day streak",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = palette.textPrimary,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "REPAIR",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.crownGold,
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    NeoButton(
                                        onClick = onPlayTodayDaily,
                                        containerColor = if (todayBest != null) palette.successEmerald else palette.onHeroFill,
                                        contentColor = if (todayBest != null) palette.onCrownGold else palette.heroFill,
                                        shadowOffset = 3.dp,
                                        modifier = Modifier
                                            .weight(1.35f)
                                            .testTag("play_daily_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (todayBest != null) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (todayBest != null) "Solved • ${formatDuration(todayBest)}" else "Play Today",
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                        )
                                    }

                                    NeoButton(
                                        onClick = onOpenDailyCalendar,
                                        containerColor = palette.cardHigh,
                                        contentColor = palette.textPrimary,
                                        shadowOffset = 3.dp,
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .testTag("open_calendar_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = "Daily Calendar",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Archive",
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Active In-Progress Session Bar
                progress.activeSession?.let { session ->
                    item {
                        NeoCard(
                            backgroundColor = palette.card,
                            cornerRadius = 14.dp,
                            shadowOffset = 3.dp,
                            onClick = onResumeActive,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("resume_session_card"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(palette.hintAzure),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "RESUME GAME",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.hintAzure,
                                    )
                                    Text(
                                        text = session.board.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "${formatDuration(session.elapsedSeconds)} • ${session.movesCount} moves",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                        color = palette.textSecondary,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.hintAzure,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "Resume puzzle",
                                            tint = palette.onCrownGold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Campaign Section Masthead
                item {
                    val totalCurated = SeededPuzzles.curatedPuzzles.size
                    val totalCuratedSolved = DifficultyTier.entries.sumOf { progress.curatedSolvedCountForTier(it) }
                    val totalStars = progress.totalCuratedStarsEarned()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Campaign",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 22.sp,
                                ),
                                color = palette.textPrimary,
                            )
                            if (isProUnlocked || isVaultUnlocked) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.heroFill,
                                ) {
                                    Text(
                                        text = if (isVaultUnlocked) "VAULT" else "PRO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onHeroFill,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.cardHigh,
                            border = BorderStroke(1.dp, palette.stroke),
                        ) {
                            Text(
                                text = "$totalCuratedSolved/$totalCurated • $totalStars ★",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Color-Blocked 2×2 Neo-Brutalist Tier Tiles
                val tierRows = DifficultyTier.entries.chunked(2)
                items(tierRows.size) { rowIndex ->
                    val rowTiers = tierRows[rowIndex]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowTiers.forEachIndexed { colIndex, tier ->
                            val index = rowIndex * 2 + colIndex
                            val curatedList = SeededPuzzles.curatedByDifficulty(tier)
                            val solvedCurated = progress.curatedSolvedCountForTier(tier)
                            val curatedStars = progress.curatedStarsForTier(tier)
                            val bestSeconds = progress.bestTimesByDifficulty[tier]
                            val tierColor = palette.regionPalette[index % palette.regionPalette.size]
                            val isUnlocked = progress.isTierUnlocked(tier, isProUnlocked)
                            val isProcUnlocked = progress.isProceduralUnlocked(tier, isProUnlocked)
                            val unlockStatus = progress.tierUnlockStatus(tier)
                            val headerBg = if (isUnlocked) tierColor else palette.cardHigh
                            val headerInk = if (palette.isDark && isUnlocked) Color.White else palette.textPrimary
                            val statusLine = when {
                                !isUnlocked && unlockStatus != null ->
                                    "${unlockStatus.prevWins}/${unlockStatus.requiredWins} • ${unlockStatus.prevStars}/${unlockStatus.requiredStars} ★"
                                isProcUnlocked ->
                                    "$solvedCurated/${curatedList.size} • Endless"
                                else ->
                                    "$solvedCurated/${curatedList.size} • $curatedStars ★"
                            }
                            val progressFraction = if (isUnlocked && curatedList.isNotEmpty()) {
                                (solvedCurated.toFloat() / curatedList.size.toFloat()).coerceIn(0f, 1f)
                            } else if (!isUnlocked && unlockStatus != null && unlockStatus.requiredStars > 0) {
                                (unlockStatus.prevStars.toFloat() / unlockStatus.requiredStars.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }

                            NeoCard(
                                backgroundColor = palette.card,
                                cornerRadius = 16.dp,
                                shadowOffset = 3.dp,
                                onClick = { onSelectTier(tier) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("tier_card_${tier.name.lowercase()}"),
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Bold color-blocked top band with oversized grid size
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(headerBg)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = tier.gridLabel,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontSize = 26.sp,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (isUnlocked) headerInk else palette.textMuted,
                                        )
                                        if (!isUnlocked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "${tier.title} locked",
                                                tint = palette.textMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        } else if (isProcUnlocked) {
                                            Icon(
                                                imageVector = Icons.Rounded.AllInclusive,
                                                contentDescription = "Endless unlocked",
                                                tint = headerInk,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = "Open ${tier.title}",
                                                tint = headerInk,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }

                                    // Refined hairline divider
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(palette.stroke),
                                    )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = tier.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (isUnlocked) palette.textPrimary else palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (bestSeconds != null && isUnlocked) {
                                                Text(
                                                    text = formatDuration(bestSeconds),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.crownGold,
                                                )
                                            }
                                        }
                                        Text(
                                            text = statusLine,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 12.sp,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (isUnlocked) palette.textSecondary else palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        // Clean hairline progress bar
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(palette.cardHigh),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = Color.Transparent,
                                                border = BorderStroke(1.dp, palette.stroke),
                                                modifier = Modifier.fillMaxSize(),
                                            ) {}
                                            if (progressFraction > 0f) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(progressFraction)
                                                        .fillMaxHeight()
                                                        .padding(1.5.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(if (isUnlocked) tierColor else palette.heroFill),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tactile How To Play Shortcut
                item {
                    NeoButton(
                        onClick = onReplayTutorial,
                        containerColor = palette.card,
                        contentColor = palette.textPrimary,
                        shadowOffset = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_tutorial_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = if (palette.isDark) palette.heroFill else palette.crownGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("How to Play • 4×4 Interactive Guide")
                    }
                }
            }
        }
    }
}

@Composable
private fun TactileIconSquare(
    onClick: () -> Unit,
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    testTag: String,
) {
    val palette = CrownGridTheme.palette
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.stroke),
            shadowElevation = if (palette.isDark) 0.dp else 1.dp,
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
