package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrownGridTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UndoRefillBottomSheet(
    isProUnlocked: Boolean,
    hintBalance: Int,
    formattedStrategistCratePrice: String,
    formattedProBundlePrice: String,
    onEarnFreeUndos: () -> Unit,
    onUnlockUnlimitedWithHint: () -> Unit,
    onPurchaseStrategistCrate: () -> Unit,
    onPurchaseProBundle: () -> Unit,
    onOpenShop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = CrownGridTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                    .testTag("undo_refill_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Out of Free Undos",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Refill your Undo stack on this puzzle or unlock Unlimited Undos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                    TactileIconSquareButton(
                        onClick = onDismiss,
                        contentDescription = "Close undo refill",
                        icon = Icons.Rounded.Close,
                        tint = palette.textPrimary,
                        modifier = Modifier.testTag("undo_refill_close_button"),
                    )
                }

                // Free-tap reminder chip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.stroke),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = palette.crownGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Tip: Tapping any tile cycles X → Crown → Clear for free anytime.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textSecondary,
                        )
                    }
                }

                // Primary free option
                NeoButton(
                    onClick = onEarnFreeUndos,
                    containerColor = palette.heroFill,
                    contentColor = palette.onHeroFill,
                    minHeight = 50.dp,
                    shadowOffset = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("undo_refill_watch_ad_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Watch Short Clip for +5 Undos",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }

                // Spend 1 Hint
                NeoButton(
                    onClick = onUnlockUnlimitedWithHint,
                    containerColor = palette.card,
                    contentColor = palette.textPrimary,
                    minHeight = 48.dp,
                    shadowOffset = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("undo_refill_hint_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AllInclusive,
                        contentDescription = null,
                        tint = palette.hintAzure,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (hintBalance > 0) {
                            "Unlimited Undos This Board (1 Hint · $hintBalance left)"
                        } else {
                            "Unlimited Undos This Board (Get 1 Hint)"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }

                // Strategist Crate
                NeoCard(
                    backgroundColor = palette.card,
                    borderColor = palette.stroke,
                    shadowOffset = 3.dp,
                    onClick = onPurchaseStrategistCrate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("undo_refill_strategist_button"),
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
                            color = palette.hintAzure,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = palette.onCrownGold,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Strategist Crate · $formattedStrategistCratePrice",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "48h Unlimited Undos + 85 Smart Hints",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }

                if (!isProUnlocked) {
                    NeoCard(
                        backgroundColor = palette.cardHigh,
                        borderColor = palette.crownGold,
                        shadowOffset = 2.dp,
                        onClick = onPurchaseProBundle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("undo_refill_pro_button"),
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
                                    CrownBrandIcon(
                                        tint = palette.onHeroFill,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Crown Grid Pro · $formattedProBundlePrice",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.crownGoldBright,
                                )
                                Text(
                                    text = "Always Unlimited Undos + Ad-Free + All Tiers & Endless + 40 Hints",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onOpenShop,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("undo_refill_open_shop_button"),
                ) {
                    Text(
                        text = "View all 9 packs & passes in Shop",
                        color = palette.crownGoldBright,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
