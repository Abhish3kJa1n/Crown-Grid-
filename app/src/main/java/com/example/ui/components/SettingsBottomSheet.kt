package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.engine.UndoPolicy
import com.example.domain.model.AppThemeMode
import com.example.domain.model.GameSettings
import com.example.ui.theme.CrownGridTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: GameSettings,
    showResetBoard: Boolean = false,
    canResetBoard: Boolean = false,
    resetUsedCount: Int = 0,
    isTutorialBoard: Boolean = false,
    onRequestResetBoard: () -> Unit = {},
    onDismiss: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleSmartAssist: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onOpenShop: () -> Unit = {},
    onReplayTutorial: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = CrownGridTheme.palette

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
                    .padding(bottom = 28.dp),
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
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Preferences",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Appearance, logic assist & board controls",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                    TactileIconSquareButton(
                        onClick = onDismiss,
                        contentDescription = "Close preferences",
                        icon = Icons.Rounded.Close,
                        tint = palette.textPrimary,
                        modifier = Modifier.testTag("settings_close_button"),
                    )
                }

                ThemeSelectorCard(
                    selectedMode = settings.themeMode,
                    onSelectMode = onSelectThemeMode,
                )

                NeoCard(
                    backgroundColor = palette.card,
                    borderColor = palette.stroke,
                    shadowOffset = 3.dp,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingToggleRow(
                            icon = Icons.Rounded.GridOn,
                            title = "Auto-X Assist",
                            subtitle = "Automatically marks impossible cells around each Crown.",
                            checked = settings.smartAssistEnabled,
                            onCheckedChange = onToggleSmartAssist,
                            testTag = "toggle_smart_assist",
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.stroke)
                        SettingToggleRow(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            title = "Sound Effects",
                            subtitle = "Soft chimes for placements and solves.",
                            checked = settings.soundEnabled,
                            onCheckedChange = onToggleSound,
                            testTag = "toggle_sound",
                        )
                        HorizontalDivider(thickness = 1.dp, color = palette.stroke)
                        SettingToggleRow(
                            icon = Icons.Rounded.Vibration,
                            title = "Haptics",
                            subtitle = "Tactile feedback on Crowns, conflicts, and wins.",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            testTag = "toggle_haptics",
                        )
                    }
                }

                if (showResetBoard) {
                    val resetsLeft = (UndoPolicy.MAX_RESETS_PER_BOARD - resetUsedCount).coerceAtLeast(0)
                    val resetExhausted = !isTutorialBoard && resetsLeft <= 0
                    val buttonEnabled = canResetBoard && !resetExhausted
                    NeoButton(
                        onClick = onRequestResetBoard,
                        enabled = buttonEnabled,
                        containerColor = palette.conflictBannerBg,
                        contentColor = palette.conflictCoral,
                        borderColor = if (buttonEnabled) palette.conflictCoral else palette.stroke.copy(alpha = 0.5f),
                        minHeight = 48.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_board_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = when {
                                isTutorialBoard -> "Reset Board"
                                resetExhausted -> "Board Reset Used (${UndoPolicy.MAX_RESETS_PER_BOARD}/${UndoPolicy.MAX_RESETS_PER_BOARD})"
                                else -> "Reset Board ($resetsLeft left)"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }

                NeoButton(
                    onClick = {
                        onDismiss()
                        onOpenShop()
                    },
                    containerColor = palette.heroFill,
                    contentColor = palette.onHeroFill,
                    minHeight = 48.dp,
                    shadowOffset = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_shop_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Crown Grid Shop & Passes",
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                NeoButton(
                    onClick = {
                        onDismiss()
                        onReplayTutorial()
                    },
                    containerColor = palette.card,
                    contentColor = palette.textPrimary,
                    minHeight = 48.dp,
                    shadowOffset = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("replay_tutorial_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = palette.crownGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "How to Play",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeSelectorCard(
    selectedMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit,
) {
    val palette = CrownGridTheme.palette
    val description = when (selectedMode) {
        AppThemeMode.SYSTEM -> "Follows your device light or dark mode automatically."
        AppThemeMode.NIGHT -> "Obsidian slate — comfortable for low-light play."
        AppThemeMode.DAY -> "Warm archival paper — crisp contrast in daylight."
    }

    NeoCard(
        backgroundColor = palette.card,
        borderColor = palette.stroke,
        shadowOffset = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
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
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = palette.onHeroFill,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.textPrimary,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppThemeMode.entries.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val icon = when (mode) {
                        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                        AppThemeMode.NIGHT -> Icons.Rounded.DarkMode
                        AppThemeMode.DAY -> Icons.Rounded.LightMode
                    }
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = if (isSelected) palette.heroFill else palette.cardHigh,
                        border = if (isSelected) {
                            BorderStroke(1.dp, palette.onHeroFill.copy(alpha = 0.25f))
                        } else {
                            BorderStroke(1.dp, palette.stroke)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("theme_option_${mode.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.label,
                                tint = if (isSelected) palette.onHeroFill else palette.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) palette.onHeroFill else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResetBoardConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = CrownGridTheme.palette
    val shape = RoundedCornerShape(20.dp)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shape,
            color = palette.card,
            border = BorderStroke(1.dp, palette.stroke),
            shadowElevation = if (palette.isDark) 0.dp else 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Reset current board?",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                    Text(
                        text = "Clears your placed Crowns and X marks (1 reset per board). Timer keeps running and spent Undos do not refill.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("cancel_reset_board_button"),
                        ) {
                            Text(
                                text = "Cancel",
                                color = palette.textSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        NeoButton(
                            onClick = onConfirm,
                            containerColor = palette.conflictCoral,
                            contentColor = palette.onCrownGold,
                            minHeight = 48.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_reset_board_button"),
                        ) {
                            Text(
                                text = "Confirm",
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val palette = CrownGridTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.cardHigh,
            border = BorderStroke(1.dp, palette.stroke),
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.crownGold,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onHeroFill,
                checkedTrackColor = palette.heroFill,
                checkedBorderColor = palette.heroFill,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.cardHigh,
                uncheckedBorderColor = palette.stroke,
            ),
        )
    }
}
