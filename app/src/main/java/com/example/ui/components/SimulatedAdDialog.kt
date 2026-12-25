package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.monetization.SimulatedAdOverlay
import com.example.ui.theme.CrownGridTheme
import kotlinx.coroutines.delay

@Composable
fun SimulatedAdDialog(
    overlay: SimulatedAdOverlay,
    onComplete: (earned: Boolean) -> Unit,
) {
    val palette = CrownGridTheme.palette
    var remainingSeconds by remember(overlay) { mutableIntStateOf(2) }
    val shape = RoundedCornerShape(22.dp)

    LaunchedEffect(overlay) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
    }

    Dialog(onDismissRequest = { if (remainingSeconds == 0) onComplete(false) }) {
        Surface(
            shape = shape,
            color = palette.card,
            border = BorderStroke(1.dp, palette.stroke),
            shadowElevation = if (palette.isDark) 0.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("simulated_ad_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.heroFill,
                    modifier = Modifier.size(52.dp),
                ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleFilled,
                                contentDescription = null,
                                tint = palette.onHeroFill,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Text(
                        text = overlay.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = overlay.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    // Refined editorial progress bar
                    val progressFraction = ((2 - remainingSeconds) / 2f).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.cardHigh,
                        border = BorderStroke(1.dp, palette.stroke),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction)
                                    .fillMaxHeight()
                                    .background(palette.heroFill),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (overlay.isRewarded) {
                            NeoButton(
                                onClick = { onComplete(false) },
                                containerColor = palette.cardHigh,
                                contentColor = palette.textSecondary,
                                minHeight = 48.dp,
                                shadowOffset = 2.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Cancel", fontWeight = FontWeight.Bold)
                            }
                        }
                        NeoButton(
                            onClick = { onComplete(true) },
                            enabled = remainingSeconds == 0,
                            containerColor = palette.heroFill,
                            contentColor = palette.onHeroFill,
                            minHeight = 48.dp,
                            shadowOffset = 3.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ad_claim_continue_button"),
                        ) {
                            Text(
                                text = if (remainingSeconds > 0) {
                                    "Wait ${remainingSeconds}s"
                                } else if (overlay.isRewarded) {
                                    "Claim Reward"
                                } else {
                                    "Continue"
                                },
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
