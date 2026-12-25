package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayCircleOutline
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
fun HintRefillBottomSheet(
    isProUnlocked: Boolean,
    isWelcomeStarterClaimed: Boolean,
    formattedWelcomeStarterPrice: String,
    formattedPocketHintsPrice: String,
    formattedStrategistCratePrice: String,
    formattedProBundlePrice: String,
    onPurchaseWelcomeStarter: () -> Unit,
    onPurchasePocketHints: () -> Unit,
    onPurchaseStrategistCrate: () -> Unit,
    onPurchaseProBundle: () -> Unit,
    onEarnFreeHint: () -> Unit,
    onOpenShop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = CrownGridTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val highlightWelcome = !isWelcomeStarterClaimed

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
                    .testTag("hint_refill_sheet"),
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
                            text = "Need a Logic Nudge?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Reveal logical eliminations and keep your streak moving, or earn +1 free.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                    TactileIconSquareButton(
                        onClick = onDismiss,
                        contentDescription = "Close hint refill",
                        icon = Icons.Rounded.Close,
                        tint = palette.textPrimary,
                        modifier = Modifier.testTag("hint_refill_close_button"),
                    )
                }

                // $1.99 Entry Offer
                NeoCard(
                    backgroundColor = if (highlightWelcome) palette.heroFill else palette.card,
                    borderColor = palette.stroke,
                    shadowOffset = 3.dp,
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
                            color = if (highlightWelcome) palette.onHeroFill else palette.heroFill,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = if (highlightWelcome) palette.heroFill else palette.onHeroFill,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (highlightWelcome) "Welcome Starter Pack" else "+15 Pocket Hints",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (highlightWelcome) palette.onHeroFill else palette.textPrimary,
                            )
                            Text(
                                text = if (highlightWelcome) {
                                    "+15 Hints + 3d Ad-Free + 3d Unlimited Undos (1-time)"
                                } else {
                                    "Quick top-up for tight finishes & Archive days."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (highlightWelcome) palette.onHeroFill.copy(alpha = 0.82f) else palette.textSecondary,
                            )
                        }
                        NeoButton(
                            onClick = if (highlightWelcome) onPurchaseWelcomeStarter else onPurchasePocketHints,
                            containerColor = if (highlightWelcome) palette.onHeroFill else palette.heroFill,
                            contentColor = if (highlightWelcome) palette.heroFill else palette.onHeroFill,
                            fillWidth = false,
                            minHeight = 48.dp,
                            shadowOffset = 2.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.testTag(
                                if (highlightWelcome) "refill_buy_welcome_button" else "refill_buy_pocket_button",
                            ),
                        ) {
                            Text(
                                text = if (highlightWelcome) formattedWelcomeStarterPrice else formattedPocketHintsPrice,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                }

                // Strategist Crate ($7.99 Best Value)
                NeoCard(
                    backgroundColor = palette.card,
                    borderColor = if (!highlightWelcome) palette.hintAzure else palette.stroke,
                    shadowOffset = 3.dp,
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
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = palette.onCrownGold,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Strategist Crate · +85 Hints",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "Best Value · Includes 48h Unlimited Undos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                        }
                        NeoButton(
                            onClick = onPurchaseStrategistCrate,
                            containerColor = palette.hintAzure,
                            contentColor = palette.onCrownGold,
                            fillWidth = false,
                            minHeight = 48.dp,
                            shadowOffset = 2.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.testTag("refill_buy_strategist_button"),
                        ) {
                            Text(
                                text = formattedStrategistCratePrice,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum",
                                ),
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
                            .testTag("refill_pro_upsell_button"),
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
                                    text = "Ad-Free + Always Unlimited Undos + All Tiers & Endless + 40 Hints",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }

                NeoButton(
                    onClick = onEarnFreeHint,
                    containerColor = palette.card,
                    contentColor = palette.textPrimary,
                    minHeight = 48.dp,
                    shadowOffset = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("refill_free_hint_button"),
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

                TextButton(
                    onClick = onOpenShop,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("hint_refill_open_shop_button"),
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
