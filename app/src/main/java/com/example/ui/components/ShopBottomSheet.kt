package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrownGridPalette
import com.example.ui.theme.CrownGridTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShopBottomSheet(
    isAdFree: Boolean,
    isProUnlocked: Boolean,
    isArchivePassUnlocked: Boolean,
    isVaultUnlocked: Boolean,
    isWelcomeStarterClaimed: Boolean,
    hasUnlimitedUndos: Boolean,
    unlimitedUndoRemainingHours: Int,
    availableStreakShields: Int,
    hintBalance: Int,
    formattedWelcomeStarterPrice: String,
    formattedArchivePassPrice: String,
    formattedRemoveAdsPrice: String,
    formattedProBundlePrice: String,
    formattedVaultBundlePrice: String,
    formattedPocketHintsPrice: String,
    formattedTacticalHintsPrice: String,
    formattedStrategistCratePrice: String,
    formattedMasterChestPrice: String,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onPurchaseWelcomeStarter: () -> Unit,
    onPurchaseArchivePass: () -> Unit,
    onPurchaseRemoveAds: () -> Unit,
    onPurchaseProBundle: () -> Unit,
    onPurchaseVaultBundle: () -> Unit,
    onPurchasePocketHints: () -> Unit,
    onPurchaseTacticalHints: () -> Unit,
    onPurchaseStrategistCrate: () -> Unit,
    onPurchaseMasterChest: () -> Unit,
    onEarnFreeHint: () -> Unit,
    onRestorePurchases: () -> Unit,
) {
    val palette = CrownGridTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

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
                    .testTag("shop_bottom_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Crown Grid Shop",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PerkStatusPill(
                            label = "$hintBalance Hints",
                            bg = palette.heroFill,
                            fg = palette.onHeroFill,
                            palette = palette,
                        )
                        if (isVaultUnlocked) {
                            PerkStatusPill("VAULT ACTIVE", palette.successEmerald, palette.onCrownGold, palette)
                        } else if (isProUnlocked) {
                            PerkStatusPill("PRO ACTIVE", palette.successEmerald, palette.onCrownGold, palette)
                        } else if (isAdFree) {
                            PerkStatusPill("AD-FREE", palette.successEmerald, palette.onCrownGold, palette)
                        }
                        if (isArchivePassUnlocked && !isVaultUnlocked) {
                            PerkStatusPill("ARCHIVE PASS", palette.hintAzure, palette.onCrownGold, palette)
                        }
                        if (hasUnlimitedUndos && !isProUnlocked && unlimitedUndoRemainingHours > 0) {
                            PerkStatusPill("${unlimitedUndoRemainingHours}h UNLIMITED UNDO", palette.hintAzure, palette.onCrownGold, palette)
                        }
                        if (isVaultUnlocked) {
                            PerkStatusPill("∞ SHIELDS", palette.card, palette.textPrimary, palette)
                        } else if (availableStreakShields > 0) {
                            PerkStatusPill(
                                "$availableStreakShields WEEKLY SHIELD${if (availableStreakShields == 1) "" else "S"}",
                                palette.card,
                                palette.textPrimary,
                                palette,
                            )
                        }
                    }
                }

                // Segmented 2-Tab Selector
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.stroke),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ShopTabPill(
                            title = "Passes & Bundles",
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shop_tab_passes"),
                        )
                        ShopTabPill(
                            title = "Hints & Undos",
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shop_tab_hints"),
                        )
                    }
                }

                if (selectedTab == 0) {
                    val highlightWelcome = !isWelcomeStarterClaimed && !isVaultUnlocked

                    if (highlightWelcome) {
                        ShopProductCard(
                            badge = "ONE-TIME WELCOME OFFER",
                            badgeBg = palette.successEmerald,
                            badgeFg = palette.onCrownGold,
                            icon = Icons.Rounded.Bolt,
                            iconBg = palette.heroFill,
                            iconTint = palette.onHeroFill,
                            title = "Welcome Starter Pack",
                            description = "+15 Smart Hints + 3 Days Ad-Free + 3 Days Unlimited Undos.",
                            priceText = formattedWelcomeStarterPrice,
                            isOwned = false,
                            ownedLabel = "CLAIMED",
                            highlightCard = false,
                            buttonBg = palette.heroFill,
                            buttonFg = palette.onHeroFill,
                            onClick = onPurchaseWelcomeStarter,
                            testTag = "buy_welcome_starter_button",
                            palette = palette,
                        )
                    }

                    ShopProductCard(
                        badge = if (isProUnlocked) "PRO ACTIVE" else "MOST POPULAR",
                        badgeBg = if (isProUnlocked) palette.successEmerald else palette.onHeroFill,
                        badgeFg = if (isProUnlocked) palette.onCrownGold else palette.heroFill,
                        icon = Icons.Rounded.CheckCircle,
                        useBrandCrownIcon = !isProUnlocked,
                        iconBg = if (isProUnlocked) palette.successEmerald else palette.onHeroFill,
                        iconTint = if (isProUnlocked) palette.onCrownGold else palette.heroFill,
                        title = "Crown Grid Pro",
                        description = "Ad-Free Forever + All Grid Tiers (5×5–8×8) & Endless + Always Unlimited Undos + 40 Hints + 1 Weekly Streak Shield.",
                        priceText = formattedProBundlePrice,
                        isOwned = isProUnlocked,
                        ownedLabel = "ACTIVE",
                        highlightCard = !isProUnlocked,
                        buttonBg = if (!isProUnlocked) palette.onHeroFill else palette.heroFill,
                        buttonFg = if (!isProUnlocked) palette.heroFill else palette.onHeroFill,
                        onClick = onPurchaseProBundle,
                        testTag = "buy_pro_bundle_button",
                        palette = palette,
                    )

                    ShopProductCard(
                        badge = if (isVaultUnlocked) "VAULT UNLOCKED" else "COMPLETE COLLECTION",
                        badgeBg = if (isVaultUnlocked) palette.successEmerald else palette.cardHigh,
                        badgeFg = if (isVaultUnlocked) palette.onCrownGold else palette.textPrimary,
                        icon = if (isVaultUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Diamond,
                        iconBg = if (isVaultUnlocked) palette.successEmerald else palette.heroFill,
                        iconTint = if (isVaultUnlocked) palette.onCrownGold else palette.onHeroFill,
                        title = "Grandmaster Complete Vault",
                        description = "Everything in Pro + Unlimited Past Daily Archive + Unlimited Streak Shields + 100 Smart Hints.",
                        priceText = formattedVaultBundlePrice,
                        isOwned = isVaultUnlocked,
                        ownedLabel = "ACTIVE",
                        highlightCard = false,
                        buttonBg = palette.heroFill,
                        buttonFg = palette.onHeroFill,
                        onClick = onPurchaseVaultBundle,
                        testTag = "buy_vault_bundle_button",
                        palette = palette,
                    )

                    ShopProductCard(
                        badge = if (isArchivePassUnlocked) "UNLOCKED" else "DAILY COLLECTOR",
                        badgeBg = if (isArchivePassUnlocked) palette.successEmerald else palette.hintAzure,
                        badgeFg = palette.onCrownGold,
                        icon = if (isArchivePassUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarMonth,
                        iconBg = if (isArchivePassUnlocked) palette.successEmerald else palette.hintAzure,
                        iconTint = palette.onCrownGold,
                        title = "Daily Archive & Streak Pass",
                        description = "Play every past Daily Challenge anytime + 2 Weekly Streak Shields.",
                        priceText = formattedArchivePassPrice,
                        isOwned = isArchivePassUnlocked,
                        ownedLabel = "ACTIVE",
                        highlightCard = false,
                        buttonBg = palette.hintAzure,
                        buttonFg = palette.onCrownGold,
                        onClick = onPurchaseArchivePass,
                        testTag = "buy_archive_pass_button",
                        palette = palette,
                    )

                    ShopProductCard(
                        badge = null,
                        badgeBg = palette.cardHigh,
                        badgeFg = palette.textSecondary,
                        icon = if (isAdFree) Icons.Rounded.CheckCircle else Icons.Rounded.Shield,
                        iconBg = if (isAdFree) palette.successEmerald else palette.cardHigh,
                        iconTint = if (isAdFree) palette.onCrownGold else palette.textPrimary,
                        title = if (isAdFree) "Ad-Free Forever Active" else "Remove Forced Ads",
                        description = "Removes the bottom banner and every-3rd-solve breaks permanently.",
                        priceText = formattedRemoveAdsPrice,
                        isOwned = isAdFree,
                        ownedLabel = "ACTIVE",
                        highlightCard = false,
                        buttonBg = palette.cardHigh,
                        buttonFg = palette.textPrimary,
                        onClick = onPurchaseRemoveAds,
                        testTag = "buy_remove_ads_button",
                        palette = palette,
                    )
                } else {
                    ShopProductCard(
                        badge = null,
                        badgeBg = palette.heroFill,
                        badgeFg = palette.onHeroFill,
                        icon = Icons.Rounded.Bolt,
                        iconBg = palette.heroFill,
                        iconTint = palette.onHeroFill,
                        title = "+15 Pocket Hints",
                        description = "Quick top-up for tricky eliminations & archive days.",
                        priceText = formattedPocketHintsPrice,
                        isOwned = false,
                        ownedLabel = "",
                        highlightCard = false,
                        buttonBg = palette.heroFill,
                        buttonFg = palette.onHeroFill,
                        onClick = onPurchasePocketHints,
                        testTag = "buy_pocket_hints_button",
                        palette = palette,
                    )

                    ShopProductCard(
                        badge = null,
                        badgeBg = palette.cardHigh,
                        badgeFg = palette.textSecondary,
                        icon = Icons.Rounded.Lightbulb,
                        iconBg = palette.hintAzure,
                        iconTint = palette.onCrownGold,
                        title = "+30 Tactical Hints",
                        description = "Steady reserve for 6×6–7×7 campaign runs.",
                        priceText = formattedTacticalHintsPrice,
                        isOwned = false,
                        ownedLabel = "",
                        highlightCard = false,
                        buttonBg = palette.hintAzure,
                        buttonFg = palette.onCrownGold,
                        onClick = onPurchaseTacticalHints,
                        testTag = "buy_tactical_hints_button",
                        palette = palette,
                    )

                    ShopProductCard(
                        badge = "BEST VALUE · +48h UNDO",
                        badgeBg = palette.hintAzure,
                        badgeFg = palette.onCrownGold,
                        icon = Icons.Rounded.AllInclusive,
                        iconBg = palette.hintAzure,
                        iconTint = palette.onCrownGold,
                        title = "Strategist Crate · +85 Hints",
                        description = "85 Smart Hints + 48 hours of Unlimited Undos across all grids.",
                        priceText = formattedStrategistCratePrice,
                        isOwned = false,
                        ownedLabel = "",
                        highlightCard = false,
                        buttonBg = palette.hintAzure,
                        buttonFg = palette.onCrownGold,
                        onClick = onPurchaseStrategistCrate,
                        testTag = "buy_strategist_crate_button",
                        palette = palette,
                        borderOverride = palette.hintAzure,
                    )

                    ShopProductCard(
                        badge = "2 WEEKS UNDO · MAX STOCK",
                        badgeBg = palette.onHeroFill,
                        badgeFg = palette.heroFill,
                        icon = Icons.Rounded.Diamond,
                        iconBg = palette.heroFill,
                        iconTint = palette.onHeroFill,
                        title = "Master Chest · +200 Hints",
                        description = "200 Smart Hints + 14 days of Unlimited Undos for marathon mastery.",
                        priceText = formattedMasterChestPrice,
                        isOwned = false,
                        ownedLabel = "",
                        highlightCard = false,
                        buttonBg = palette.heroFill,
                        buttonFg = palette.onHeroFill,
                        onClick = onPurchaseMasterChest,
                        testTag = "buy_master_chest_button",
                        palette = palette,
                    )

                    NeoButton(
                        onClick = onEarnFreeHint,
                        containerColor = palette.card,
                        contentColor = palette.textPrimary,
                        minHeight = 48.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("earn_free_hint_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleOutline,
                            contentDescription = null,
                            tint = palette.crownGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Watch Short Clip for +1 Free Hint",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                TextButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("restore_purchases_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Restore Purchases",
                        color = palette.textSecondary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PerkStatusPill(
    label: String,
    bg: Color,
    fg: Color,
    palette: CrownGridPalette,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = if (bg == palette.card) BorderStroke(1.dp, palette.stroke) else null,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun ShopTabPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    palette: CrownGridPalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) palette.heroFill else Color.Transparent,
        border = null,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                ),
                color = if (selected) palette.onHeroFill else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ShopProductCard(
    badge: String?,
    badgeBg: Color,
    badgeFg: Color,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    description: String,
    priceText: String,
    isOwned: Boolean,
    ownedLabel: String,
    highlightCard: Boolean,
    buttonBg: Color,
    buttonFg: Color,
    onClick: () -> Unit,
    testTag: String,
    palette: CrownGridPalette,
    useBrandCrownIcon: Boolean = false,
    borderOverride: Color? = null,
) {
    val cardBg = if (highlightCard) palette.heroFill else palette.card
    val titleColor = if (highlightCard) palette.onHeroFill else palette.textPrimary
    val descColor = if (highlightCard) palette.onHeroFill.copy(alpha = 0.82f) else palette.textSecondary

    NeoCard(
        backgroundColor = cardBg,
        borderColor = when {
            isOwned -> palette.successEmerald
            borderOverride != null -> borderOverride
            else -> palette.stroke
        },
        shadowOffset = if (highlightCard) 4.dp else 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = iconBg,
                    border = if (iconBg == palette.cardHigh) BorderStroke(1.dp, palette.stroke) else null,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (useBrandCrownIcon) {
                            CrownBrandIcon(
                                tint = iconTint,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = titleColor,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = descColor,
                    )
                }
                if (isOwned) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.successEmerald,
                    ) {
                        Text(
                            text = ownedLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.onCrownGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                } else {
                    NeoButton(
                        onClick = onClick,
                        containerColor = buttonBg,
                        contentColor = buttonFg,
                        fillWidth = false,
                        minHeight = 48.dp,
                        shadowOffset = 2.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.testTag(testTag),
                    ) {
                        Text(
                            text = priceText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }
        }
    }
}
