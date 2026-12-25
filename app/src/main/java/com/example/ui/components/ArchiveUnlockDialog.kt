package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.SimpleDate
import com.example.ui.theme.CrownGridTheme

@Composable
fun ArchiveUnlockDialog(
    dateKey: String,
    hintBalance: Int,
    formattedArchivePassPrice: String,
    onUnlockWithHint: () -> Unit,
    onUnlockWithAd: () -> Unit,
    onPurchaseArchivePass: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = CrownGridTheme.palette
    val displayLabel = SimpleDate.parse(dateKey)?.shortDisplayLabel() ?: dateKey
    val shape = RoundedCornerShape(22.dp)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = palette.card,
            border = BorderStroke(1.dp, palette.stroke),
            shadowElevation = if (palette.isDark) 0.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("archive_unlock_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.heroFill,
                    modifier = Modifier.size(52.dp),
                ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = palette.onHeroFill,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    Text(
                        text = "Unlock $displayLabel",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Play this past Daily Challenge using 1 Smart Hint, watch a clip, or unlock every past daily forever.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )

                    NeoButton(
                        onClick = onUnlockWithHint,
                        containerColor = palette.heroFill,
                        contentColor = palette.onHeroFill,
                        minHeight = 48.dp,
                        shadowOffset = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("archive_unlock_hint_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (hintBalance > 0) {
                                "Use 1 Hint (Balance: $hintBalance)"
                            } else {
                                "Get Hints & Unlock"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }

                    NeoButton(
                        onClick = onUnlockWithAd,
                        containerColor = palette.cardHigh,
                        contentColor = palette.textPrimary,
                        minHeight = 48.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("archive_unlock_ad_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleOutline,
                            contentDescription = null,
                            tint = palette.crownGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Watch Short Clip (Free)",
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    NeoButton(
                        onClick = onPurchaseArchivePass,
                        containerColor = palette.hintAzure,
                        contentColor = palette.onCrownGold,
                        minHeight = 48.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("archive_unlock_pass_button"),
                    ) {
                        CrownBrandIcon(
                            tint = palette.onCrownGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "All Past Dailies ($formattedArchivePassPrice)",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("archive_unlock_cancel_button"),
                    ) {
                        Text(
                            text = "Cancel",
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
