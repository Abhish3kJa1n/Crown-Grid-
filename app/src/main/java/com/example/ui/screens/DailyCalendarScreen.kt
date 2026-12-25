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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SimpleDate
import com.example.domain.model.GameProgress
import com.example.ui.components.BannerAdSlot
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.formatDuration
import com.example.ui.theme.CrownGridTheme

@Composable
fun DailyCalendarScreen(
    progress: GameProgress,
    isAdFree: Boolean,
    isArchivePassUnlocked: Boolean,
    isVaultUnlocked: Boolean,
    availableStreakShields: Int,
    formattedRemoveAdsPrice: String,
    formattedArchivePassPrice: String,
    onBack: () -> Unit,
    onSelectDate: (String) -> Unit,
    onRepairStreak: (String) -> Unit,
    onPurchaseArchivePass: () -> Unit,
    onOpenShop: () -> Unit,
) {
    BackHandler { onBack() }

    val palette = CrownGridTheme.palette
    val animatedBg by animateColorAsState(palette.bg, tween(280), label = "calendar_bg")
    val today = SimpleDate.today()
    var displayedMonth by remember { mutableStateOf(SimpleDate(today.year, today.month, 1)) }
    val yesterday = today.plusDays(-1)
    val yesterdayKey = yesterday.toKey()
    val canRepairYesterday = progress.canRepairYesterday(today)
    val potentialStreak = progress.yesterdayPotentialStreak(today)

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
                verticalArrangement = Arrangement.spacedBy(14.dp),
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
                                .testTag("calendar_back_button"),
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
                            Text(
                                text = "Daily Archive",
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Keep your streak alive · Tap any date",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenShop)
                                .testTag("calendar_shop_button"),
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

                // Bold Neo-Brutalist Streak Blocks
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NeoCard(
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.heroFill,
                            cornerRadius = 16.dp,
                            shadowOffset = 3.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = palette.onHeroFill,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "STREAK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onHeroFill,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${progress.currentStreak}d",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 30.sp,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = palette.onHeroFill,
                                    )
                                    if (isVaultUnlocked || availableStreakShields > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.onHeroFill,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Shield,
                                                    contentDescription = null,
                                                    tint = palette.heroFill,
                                                    modifier = Modifier.size(11.dp),
                                                )
                                                Text(
                                                    text = if (isVaultUnlocked) "∞" else "$availableStreakShields",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.heroFill,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        NeoCard(
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.card,
                            cornerRadius = 16.dp,
                            shadowOffset = 3.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "LONGEST",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                                Text(
                                    text = "${progress.longestStreak}d",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 30.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }
                }

                if (canRepairYesterday) {
                    item {
                        NeoCard(
                            backgroundColor = palette.cardHigh,
                            cornerRadius = 16.dp,
                            shadowOffset = 3.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Save Your $potentialStreak-Day Streak",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "Shield ${yesterday.shortDisplayLabel()} to keep it alive.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                    )
                                }
                                NeoButton(
                                    onClick = { onRepairStreak(yesterdayKey) },
                                    containerColor = palette.heroFill,
                                    contentColor = palette.onHeroFill,
                                    shadowOffset = 2.dp,
                                    modifier = Modifier.testTag("repair_streak_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isVaultUnlocked || availableStreakShields > 0) "Shield" else "Repair",
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isArchivePassUnlocked && !isVaultUnlocked) {
                    item {
                        NeoCard(
                            backgroundColor = palette.card,
                            cornerRadius = 16.dp,
                            shadowOffset = 3.dp,
                            onClick = onOpenShop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calendar_archive_pass_card"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.hintAzure,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = palette.onCrownGold,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Archive & Streak Pass",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "All past puzzles + 2 Weekly Shields.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                    )
                                }
                                NeoButton(
                                    onClick = onPurchaseArchivePass,
                                    containerColor = palette.hintAzure,
                                    contentColor = palette.onCrownGold,
                                    shadowOffset = 2.dp,
                                    modifier = Modifier.testTag("calendar_buy_archive_pass_button"),
                                ) {
                                    Text(
                                        text = formattedArchivePassPrice,
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }
                    }
                }

                // Crisp Ink-Framed Monthly Calendar
                item {
                    NeoCard(
                        backgroundColor = palette.card,
                        cornerRadius = 20.dp,
                        shadowOffset = 4.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                IconButton(
                                    onClick = { displayedMonth = displayedMonth.plusMonths(-1) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Previous month",
                                        tint = palette.textPrimary,
                                    )
                                }
                                Text(
                                    text = displayedMonth.monthYearLabel(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary,
                                )
                                IconButton(
                                    onClick = {
                                        val next = displayedMonth.plusMonths(1)
                                        if (next.year < today.year || (next.year == today.year && next.month <= today.month)) {
                                            displayedMonth = next
                                        }
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Next month",
                                        tint = palette.textPrimary,
                                    )
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("S", "M", "T", "W", "T", "F", "S").forEach { dayLabel ->
                                    Text(
                                        text = dayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            val offset = displayedMonth.firstDayOfWeekOffset()
                            val daysInMonth = displayedMonth.daysInMonth()
                            val totalSlots = offset + daysInMonth
                            val rows = (totalSlots + 6) / 7

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (row in 0 until rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        for (col in 0 until 7) {
                                            val slot = row * 7 + col
                                            val dayNum = slot - offset + 1
                                            if (dayNum !in 1..daysInMonth) {
                                                Spacer(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp),
                                                )
                                            } else {
                                                val date = SimpleDate(displayedMonth.year, displayedMonth.month, dayNum)
                                                val key = date.toKey()
                                                val isFuture = date > today
                                                val isToday = date == today
                                                val solveSec = progress.dailyCompletions[key]
                                                val isSolved = solveSec != null
                                                val isShielded = progress.repairedStreakDates.contains(key) && !isSolved
                                                val isUnlocked = isToday || isArchivePassUnlocked || isVaultUnlocked || isSolved || progress.unlockedArchiveDates.contains(key)

                                                val bgColor = when {
                                                    isToday -> palette.heroFill
                                                    isSolved -> palette.successEmerald
                                                    isShielded -> palette.crownGold.copy(alpha = 0.22f)
                                                    isFuture -> palette.bg.copy(alpha = 0.45f)
                                                    else -> palette.cardHigh
                                                }
                                                val borderColor = when {
                                                    isFuture -> palette.stroke.copy(alpha = 0.35f)
                                                    isToday -> palette.onHeroFill.copy(alpha = 0.22f)
                                                    isSolved -> palette.successEmerald
                                                    isShielded -> palette.crownGold
                                                    else -> palette.stroke
                                                }
                                                val dayTextColor = when {
                                                    isToday -> palette.onHeroFill
                                                    isSolved -> palette.onCrownGold
                                                    isFuture -> palette.textMuted
                                                    isShielded -> palette.crownGoldBright
                                                    else -> palette.textPrimary
                                                }

                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .clickable(enabled = !isFuture) { onSelectDate(key) }
                                                        .testTag("calendar_day_$key"),
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = bgColor,
                                                    border = if (isToday || isSolved) null else BorderStroke(1.dp, borderColor),
                                                ) {
                                                    Box(
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text(
                                                                text = "$dayNum",
                                                                style = MaterialTheme.typography.labelLarge.copy(
                                                                    fontFeatureSettings = "tnum",
                                                                    fontWeight = if (isToday || isSolved) FontWeight.Bold else FontWeight.SemiBold,
                                                                ),
                                                                color = dayTextColor,
                                                            )
                                                            if (solveSec != null) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = "Solved in ${formatDuration(solveSec)}",
                                                                    tint = if (isToday) palette.onHeroFill else palette.onCrownGold,
                                                                    modifier = Modifier.size(12.dp),
                                                                )
                                                            } else if (isShielded) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Shield,
                                                                    contentDescription = "Streak protected by Shield",
                                                                    tint = palette.crownGold,
                                                                    modifier = Modifier.size(12.dp),
                                                                )
                                                            } else if (!isFuture && !isUnlocked) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Lock,
                                                                    contentDescription = "Unlock archive day",
                                                                    tint = palette.textMuted,
                                                                    modifier = Modifier.size(11.dp),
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
            }
        }
    }
}
