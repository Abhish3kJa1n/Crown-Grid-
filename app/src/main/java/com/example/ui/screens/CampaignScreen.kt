package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SeededPuzzles
import com.example.domain.model.DifficultyTier
import com.example.domain.model.GameProgress
import com.example.domain.model.PuzzleBoard
import com.example.ui.components.BannerAdSlot
import com.example.ui.components.CrownBrandIcon
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.formatDuration
import com.example.ui.theme.CrownGridTheme

@Composable
fun CampaignScreen(
    tier: DifficultyTier,
    progress: GameProgress,
    isAdFree: Boolean,
    isProUnlocked: Boolean,
    formattedRemoveAdsPrice: String,
    formattedProBundlePrice: String,
    onBack: () -> Unit,
    onPlayCurated: (PuzzleBoard) -> Unit,
    onPlayProcedural: (DifficultyTier) -> Unit,
    onUnlockPro: () -> Unit,
    onOpenShop: () -> Unit,
) {
    BackHandler { onBack() }

    val palette = CrownGridTheme.palette
    val animatedBg by animateColorAsState(palette.bg, tween(280), label = "campaign_bg")
    val curated = SeededPuzzles.curatedByDifficulty(tier)
    val bestForTier = progress.bestTimesByDifficulty[tier]
    val isUnlocked = progress.isTierUnlocked(tier, isProUnlocked)
    val isProceduralUnlocked = progress.isProceduralUnlocked(tier, isProUnlocked)
    val solvedCount = progress.curatedSolvedCountForTier(tier)
    val tierStars = progress.curatedStarsForTier(tier)
    val tierMaxStars = progress.maxStarsForTier(tier)
    val tierAccent = palette.regionPalette[tier.ordinal % palette.regionPalette.size]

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
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onBack)
                                .testTag("campaign_back_button"),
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
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = tier.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = tierAccent,
                                ) {
                                    Text(
                                        text = tier.gridLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (palette.isDark) Color.White else palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = tier.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (bestForTier != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.stroke),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    Text("BEST", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    Text(
                                        text = formatDuration(bestForTier),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = palette.crownGold,
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenShop)
                                .testTag("campaign_shop_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.heroFill,
                                shadowElevation = if (palette.isDark) 0.dp else 1.dp,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = "Open Shop",
                                        tint = palette.onHeroFill,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isUnlocked) {
                    item {
                        val unlockStatus = progress.tierUnlockStatus(tier)
                        NeoCard(
                            backgroundColor = palette.card,
                            cornerRadius = 20.dp,
                            shadowOffset = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("campaign_locked_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = palette.crownGold,
                                    )
                                    Text(
                                        text = "${tier.title} Tier Locked",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = palette.textPrimary,
                                    )
                                }
                                if (unlockStatus != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.cardHigh,
                                            border = BorderStroke(1.dp, palette.stroke),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = "${unlockStatus.prevTier.title.uppercase()} BOARDS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary,
                                                )
                                                Text(
                                                    text = "${unlockStatus.prevWins}/${unlockStatus.requiredWins}",
                                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                                    color = if (unlockStatus.prevWins >= unlockStatus.requiredWins) {
                                                        palette.successEmerald
                                                    } else {
                                                        palette.textPrimary
                                                    },
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.cardHigh,
                                            border = BorderStroke(1.dp, palette.stroke),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = "MASTERY STARS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary,
                                                )
                                                Text(
                                                    text = "${unlockStatus.prevStars}/${unlockStatus.requiredStars} ★",
                                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                                    color = if (unlockStatus.prevStars >= unlockStatus.requiredStars) {
                                                        palette.successEmerald
                                                    } else {
                                                        palette.crownGold
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Complete ${unlockStatus.requiredWins} ${unlockStatus.prevTier.title} boards and earn ${unlockStatus.requiredStars} ★ to unlock ${tier.gridLabel} free.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                    )
                                }
                                NeoButton(
                                    onClick = onUnlockPro,
                                    containerColor = palette.heroFill,
                                    contentColor = palette.onHeroFill,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("campaign_unlock_pro_button"),
                                ) {
                                    CrownBrandIcon(
                                        tint = palette.onHeroFill,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Unlock All with Pro ($formattedProBundlePrice)")
                                }
                                TextButton(
                                    onClick = onOpenShop,
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("campaign_open_shop_button"),
                                ) {
                                    Text(
                                        text = "View all packs & passes in Shop",
                                        color = palette.crownGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Endless Mode Poster Card
                    item {
                        val requiredEndlessStars = progress.requiredEndlessStarsForTier(tier)
                        NeoCard(
                            backgroundColor = if (isProceduralUnlocked) tierAccent else palette.card,
                            cornerRadius = 18.dp,
                            shadowOffset = 4.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val onCard = if (isProceduralUnlocked && palette.isDark) Color.White else palette.textPrimary
                            val onSub = if (isProceduralUnlocked && palette.isDark) Color.White.copy(alpha = 0.85f) else palette.textSecondary
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isProceduralUnlocked) Icons.Rounded.AllInclusive else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = if (isProceduralUnlocked) onCard else palette.textMuted,
                                        )
                                        Text(
                                            text = "Endless ${tier.gridLabel}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = onCard,
                                        )
                                    }
                                    if (!isProceduralUnlocked) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.heroFill,
                                        ) {
                                            Text(
                                                text = "$tierStars/$requiredEndlessStars ★",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.onHeroFill,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (isProceduralUnlocked) {
                                        "Unlimited fresh ${tier.gridLabel} boards with unique solutions."
                                    } else {
                                        "Earn $requiredEndlessStars ${tier.title} stars ($tierStars/$requiredEndlessStars ★) to unlock Endless ${tier.gridLabel}."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = onSub,
                                )
                                if (isProceduralUnlocked) {
                                    NeoButton(
                                        onClick = { onPlayProcedural(tier) },
                                        containerColor = palette.onHeroFill,
                                        contentColor = palette.heroFill,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("play_procedural_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("GENERATE & PLAY")
                                    }
                                } else {
                                    NeoButton(
                                        onClick = onUnlockPro,
                                        containerColor = palette.cardHigh,
                                        contentColor = palette.textPrimary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("campaign_procedural_pro_button"),
                                    ) {
                                        CrownBrandIcon(
                                            tint = if (palette.isDark) palette.heroFill else palette.crownGold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Unlock with Pro ($formattedProBundlePrice)")
                                    }
                                }
                            }
                        }
                    }

                    if (curated.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "BOARDS ($solvedCount/${curated.size} • $tierStars/$tierMaxStars ★)",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.textPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.cardHigh,
                                    border = BorderStroke(1.dp, palette.stroke),
                                ) {
                                    Text(
                                        text = "PAR ${formatDuration(tier.parSeconds)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        items(curated, key = { it.id }) { board ->
                            val isSolved = progress.solvedCampaignIds.contains(board.id)
                            val isLevelUnlocked = progress.isCuratedLevelUnlocked(board.id, tier, isProUnlocked)
                            val stars = progress.starsForLevel(board.id)
                            val levelBest = progress.bestTimesByLevelId[board.id]

                            NeoCard(
                                backgroundColor = if (isLevelUnlocked) palette.card else palette.cardHigh,
                                borderColor = when {
                                    isSolved -> palette.successEmerald
                                    isLevelUnlocked -> palette.stroke
                                    else -> palette.stroke.copy(alpha = 0.55f)
                                },
                                cornerRadius = 14.dp,
                                shadowOffset = if (isLevelUnlocked) 2.5.dp else 0.dp,
                                onClick = { onPlayCurated(board) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("curated_level_${board.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        val badgeBg = when {
                                            isSolved -> palette.successEmerald
                                            isLevelUnlocked -> palette.heroFill
                                            else -> palette.card
                                        }
                                        val badgeIconTint = when {
                                            isSolved -> palette.onCrownGold
                                            isLevelUnlocked -> palette.onHeroFill
                                            else -> palette.textMuted
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = badgeBg,
                                            border = if (isLevelUnlocked) null else BorderStroke(1.dp, palette.stroke),
                                            modifier = Modifier.size(38.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = when {
                                                        isSolved -> Icons.Rounded.CheckCircle
                                                        isLevelUnlocked -> Icons.Rounded.PlayArrow
                                                        else -> Icons.Rounded.Lock
                                                    },
                                                    contentDescription = if (!isLevelUnlocked) "Locked" else null,
                                                    tint = badgeIconTint,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = board.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (isLevelUnlocked) palette.textPrimary else palette.textSecondary,
                                            )
                                            Text(
                                                text = when {
                                                    !isLevelUnlocked -> "Solve an earlier puzzle first"
                                                    isSolved && levelBest != null ->
                                                        "Best ${formatDuration(levelBest)} • Par ${formatDuration(tier.parSeconds)}"
                                                    else -> "Par ${formatDuration(tier.parSeconds)} • 0 Hints = ★★★"
                                                },
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                                color = if (isLevelUnlocked) palette.textSecondary else palette.textMuted,
                                            )
                                        }
                                    }

                                    if (isSolved || stars > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            for (s in 1..3) {
                                                Icon(
                                                    imageVector = if (s <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                    contentDescription = if (s == 1) "$stars of 3 stars" else null,
                                                    tint = if (s <= stars) palette.crownGold else palette.textMuted,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
