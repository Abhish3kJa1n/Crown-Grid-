package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.core.graphics.drawable.toDrawable
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.engine.SeededPuzzles
import com.example.domain.model.CellMark
import com.example.ui.AppScreen
import com.example.ui.CrownGridViewModel
import com.example.ui.HapticEvent
import com.example.ui.components.AnimatedSplashOverlay
import com.example.ui.components.ArchiveUnlockDialog
import com.example.ui.components.CrownBrandIcon
import com.example.ui.components.HintRefillBottomSheet
import com.example.ui.components.ResetBoardConfirmDialog
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.ShareStatsPreviewSheet
import com.example.ui.components.ShopBottomSheet
import com.example.ui.components.SimulatedAdDialog
import com.example.ui.components.StatsBottomSheet
import com.example.ui.components.StatsCardShareExporter
import com.example.ui.components.StatsShareFormatter
import com.example.ui.components.UndoRefillBottomSheet
import com.example.ui.components.VictoryDialog
import com.example.ui.screens.CampaignScreen
import com.example.ui.screens.DailyCalendarScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.CrownGridTheme
import com.example.ui.theme.resolveCrownGridPalette
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            val viewModel: CrownGridViewModel = viewModel()
            val progress by viewModel.progress.collectAsStateWithLifecycle()
            val isSystemDark = isSystemInDarkTheme()
            val resolvedTheme = progress.settings.themeMode.resolve(isSystemDark)
            val palette = resolveCrownGridPalette(resolvedTheme)
            val isDarkPalette = palette.isDark
            val paletteBgArgb = palette.bg.toArgb()

            LaunchedEffect(isDarkPalette) {
                val barStyle = if (isDarkPalette) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            LaunchedEffect(paletteBgArgb) {
                window.setBackgroundDrawable(paletteBgArgb.toDrawable())
            }

            CrownGridTheme(themeMode = progress.settings.themeMode) {
                CrownGridApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun CrownGridApp(
    viewModel: CrownGridViewModel = viewModel(),
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val tutorialStep by viewModel.tutorialStep.collectAsStateWithLifecycle()
    val victorySummary by viewModel.victorySummary.collectAsStateWithLifecycle()
    val showShopSheet by viewModel.showShopSheet.collectAsStateWithLifecycle()
    val shopInitialTab by viewModel.shopInitialTab.collectAsStateWithLifecycle()
    val showStatsSheet by viewModel.showStatsSheet.collectAsStateWithLifecycle()
    val showShareStatsSheet by viewModel.showShareStatsSheet.collectAsStateWithLifecycle()
    val showSettingsSheet by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val showResetConfirmation by viewModel.showResetConfirmation.collectAsStateWithLifecycle()
    val showHintRefillSheet by viewModel.showHintRefillSheet.collectAsStateWithLifecycle()
    val showUndoRefillSheet by viewModel.showUndoRefillSheet.collectAsStateWithLifecycle()
    val pendingArchiveUnlockDate by viewModel.pendingArchiveUnlockDate.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val isAdFree by viewModel.monetization.isAdFree.collectAsStateWithLifecycle()
    val isProUnlocked by viewModel.monetization.isProUnlocked.collectAsStateWithLifecycle()
    val isArchivePassUnlocked by viewModel.monetization.isArchivePassUnlocked.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.monetization.isVaultUnlocked.collectAsStateWithLifecycle()
    val isWelcomeStarterClaimed by viewModel.monetization.isWelcomeStarterClaimed.collectAsStateWithLifecycle()
    val hasUnlimitedUndos by viewModel.monetization.hasUnlimitedUndos.collectAsStateWithLifecycle()
    val unlimitedUndoRemainingHours by viewModel.monetization.unlimitedUndoRemainingHours.collectAsStateWithLifecycle()
    val availableStreakShields by viewModel.monetization.availableStreakShields.collectAsStateWithLifecycle()
    val hintBalance by viewModel.monetization.hintBalance.collectAsStateWithLifecycle()

    val welcomeStarterPrice by viewModel.monetization.formattedWelcomeStarterPrice.collectAsStateWithLifecycle()
    val archivePassPrice by viewModel.monetization.formattedArchivePassPrice.collectAsStateWithLifecycle()
    val removeAdsPrice by viewModel.monetization.formattedRemoveAdsPrice.collectAsStateWithLifecycle()
    val proBundlePrice by viewModel.monetization.formattedProBundlePrice.collectAsStateWithLifecycle()
    val vaultBundlePrice by viewModel.monetization.formattedVaultBundlePrice.collectAsStateWithLifecycle()
    val pocketHintsPrice by viewModel.monetization.formattedPocketHintsPrice.collectAsStateWithLifecycle()
    val tacticalHintsPrice by viewModel.monetization.formattedTacticalHintsPrice.collectAsStateWithLifecycle()
    val strategistCratePrice by viewModel.monetization.formattedStrategistCratePrice.collectAsStateWithLifecycle()
    val masterChestPrice by viewModel.monetization.formattedMasterChestPrice.collectAsStateWithLifecycle()

    val activeAdOverlay by viewModel.monetization.activeAdOverlay.collectAsStateWithLifecycle()
    val monetizationMessage by viewModel.monetization.statusMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(viewModel) {
        viewModel.hapticEvents.collect { event ->
            when (event) {
                HapticEvent.CrownPlaced, HapticEvent.Victory -> {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                HapticEvent.ConflictAlert, HapticEvent.SoftTick -> {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        }
    }

    val activeBannerText = toastMessage ?: monetizationMessage
    LaunchedEffect(activeBannerText) {
        if (activeBannerText != null) {
            delay(2600L)
            viewModel.clearToast()
            viewModel.monetization.clearStatusMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                val initialDepth = screenDepth(initialState)
                val targetDepth = screenDepth(targetState)
                when {
                    targetDepth > initialDepth -> {
                        (slideInHorizontally(
                            animationSpec = tween(280, easing = FastOutSlowInEasing),
                        ) { fullWidth -> fullWidth / 5 } + fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                            ) { fullWidth -> -fullWidth / 8 } + fadeOut(tween(180)))
                    }
                    targetDepth < initialDepth -> {
                        (slideInHorizontally(
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                        ) { fullWidth -> -fullWidth / 8 } + fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                            ) { fullWidth -> fullWidth / 5 } + fadeOut(tween(180)))
                    }
                    else -> {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    }
                }
            },
            label = "screen_transition",
        ) { targetScreen ->
            when (targetScreen) {
                AppScreen.Home -> {
                    HomeScreen(
                        progress = progress,
                        isAdFree = isAdFree,
                        isProUnlocked = isProUnlocked,
                        isVaultUnlocked = isVaultUnlocked,
                        hintBalance = hintBalance,
                        formattedRemoveAdsPrice = removeAdsPrice,
                        onPlayTodayDaily = { viewModel.startDailyPuzzle() },
                        onRepairYesterdayStreak = { dateKey -> viewModel.repairStreakForDate(dateKey) },
                        onOpenDailyCalendar = { viewModel.navigateTo(AppScreen.DailyCalendar) },
                        onResumeActive = { viewModel.resumeActiveSession() },
                        onSelectTier = { tier -> viewModel.openCampaignTier(tier) },
                        onOpenStats = { viewModel.openStats(true) },
                        onOpenShop = { viewModel.openShop(true) },
                        onOpenSettings = { viewModel.openSettings(true) },
                        onReplayTutorial = { viewModel.startInteractiveTutorial() },
                    )
                }

                is AppScreen.Campaign -> {
                    CampaignScreen(
                        tier = targetScreen.tier,
                        progress = progress,
                        isAdFree = isAdFree,
                        isProUnlocked = isProUnlocked,
                        formattedRemoveAdsPrice = removeAdsPrice,
                        formattedProBundlePrice = proBundlePrice,
                        onBack = { viewModel.navigateBackFromSecondary() },
                        onPlayCurated = { board -> viewModel.startCuratedPuzzle(board) },
                        onPlayProcedural = { tier -> viewModel.startProceduralPuzzle(tier) },
                        onUnlockPro = { viewModel.monetization.launchProBundlePurchase() },
                        onOpenShop = { viewModel.openShop(true) },
                    )
                }

                AppScreen.DailyCalendar -> {
                    DailyCalendarScreen(
                        progress = progress,
                        isAdFree = isAdFree,
                        isArchivePassUnlocked = isArchivePassUnlocked,
                        isVaultUnlocked = isVaultUnlocked,
                        availableStreakShields = availableStreakShields,
                        formattedRemoveAdsPrice = removeAdsPrice,
                        formattedArchivePassPrice = archivePassPrice,
                        onBack = { viewModel.navigateBackFromSecondary() },
                        onSelectDate = { dateKey -> viewModel.startDailyPuzzle(dateKey) },
                        onRepairStreak = { dateKey -> viewModel.repairStreakForDate(dateKey) },
                        onPurchaseArchivePass = { viewModel.monetization.launchArchivePassPurchase() },
                        onOpenShop = { viewModel.openShop(true) },
                    )
                }

                AppScreen.Game -> {
                    GameScreen(
                        gameState = gameState,
                        tutorialStep = tutorialStep,
                        isAdFree = isAdFree,
                        hasUnlimitedUndos = hasUnlimitedUndos,
                        hintBalance = hintBalance,
                        formattedRemoveAdsPrice = removeAdsPrice,
                        onBack = { viewModel.navigateBackFromSecondary() },
                        onSkipTutorial = { viewModel.skipTutorial() },
                        onCellTap = { idx -> viewModel.onCellTap(idx) },
                        onDragMarkCell = { idx, markAsX, startUndo ->
                            viewModel.onDragMarkCell(idx, markAsX, startUndo)
                        },
                        onUndo = { viewModel.undo() },
                        onSmartHint = { viewModel.requestSmartHint() },
                        onDismissHint = { viewModel.dismissHintBanner() },
                        onOpenShop = { viewModel.openShop(true) },
                        onOpenSettings = { viewModel.openSettings(true) },
                    )
                }
            }
        }

        if (showShopSheet) {
            ShopBottomSheet(
                isAdFree = isAdFree,
                isProUnlocked = isProUnlocked,
                isArchivePassUnlocked = isArchivePassUnlocked,
                isVaultUnlocked = isVaultUnlocked,
                isWelcomeStarterClaimed = isWelcomeStarterClaimed,
                hasUnlimitedUndos = hasUnlimitedUndos,
                unlimitedUndoRemainingHours = unlimitedUndoRemainingHours,
                availableStreakShields = availableStreakShields,
                hintBalance = hintBalance,
                formattedWelcomeStarterPrice = welcomeStarterPrice,
                formattedArchivePassPrice = archivePassPrice,
                formattedRemoveAdsPrice = removeAdsPrice,
                formattedProBundlePrice = proBundlePrice,
                formattedVaultBundlePrice = vaultBundlePrice,
                formattedPocketHintsPrice = pocketHintsPrice,
                formattedTacticalHintsPrice = tacticalHintsPrice,
                formattedStrategistCratePrice = strategistCratePrice,
                formattedMasterChestPrice = masterChestPrice,
                initialTab = shopInitialTab,
                onDismiss = { viewModel.openShop(false) },
                onPurchaseWelcomeStarter = { viewModel.monetization.launchWelcomeStarterPurchase() },
                onPurchaseArchivePass = { viewModel.monetization.launchArchivePassPurchase() },
                onPurchaseRemoveAds = { viewModel.monetization.launchRemoveAdsPurchase() },
                onPurchaseProBundle = { viewModel.monetization.launchProBundlePurchase() },
                onPurchaseVaultBundle = { viewModel.monetization.launchVaultBundlePurchase() },
                onPurchasePocketHints = { viewModel.monetization.launchPocketHintsPurchase() },
                onPurchaseTacticalHints = { viewModel.monetization.launchTacticalHintsPurchase() },
                onPurchaseStrategistCrate = { viewModel.monetization.launchStrategistCratePurchase() },
                onPurchaseMasterChest = { viewModel.monetization.launchMasterChestPurchase() },
                onEarnFreeHint = {
                    viewModel.openShop(false)
                    viewModel.earnFreeHintFromShop()
                },
                onRestorePurchases = { viewModel.monetization.restorePurchases() },
            )
        }

        if (showHintRefillSheet) {
            HintRefillBottomSheet(
                isProUnlocked = isProUnlocked,
                isWelcomeStarterClaimed = isWelcomeStarterClaimed,
                formattedWelcomeStarterPrice = welcomeStarterPrice,
                formattedPocketHintsPrice = pocketHintsPrice,
                formattedStrategistCratePrice = strategistCratePrice,
                formattedProBundlePrice = proBundlePrice,
                onPurchaseWelcomeStarter = { viewModel.purchaseWelcomeStarterFromRefill() },
                onPurchasePocketHints = { viewModel.purchasePocketHintsFromRefill() },
                onPurchaseStrategistCrate = { viewModel.purchaseStrategistCrateFromRefill() },
                onPurchaseProBundle = { viewModel.purchaseProFromRefill() },
                onEarnFreeHint = { viewModel.earnFreeHintFromRefill() },
                onOpenShop = { viewModel.openShopFromHintRefill() },
                onDismiss = { viewModel.dismissHintRefillSheet() },
            )
        }

        if (showUndoRefillSheet) {
            UndoRefillBottomSheet(
                isProUnlocked = isProUnlocked,
                hintBalance = hintBalance,
                formattedStrategistCratePrice = strategistCratePrice,
                formattedProBundlePrice = proBundlePrice,
                onEarnFreeUndos = { viewModel.earnFreeUndosFromRefill() },
                onUnlockUnlimitedWithHint = { viewModel.unlockUnlimitedUndosWithHint() },
                onPurchaseStrategistCrate = { viewModel.purchaseStrategistCrateFromUndoRefill() },
                onPurchaseProBundle = { viewModel.purchaseProFromUndoRefill() },
                onOpenShop = { viewModel.openShopFromUndoRefill() },
                onDismiss = { viewModel.dismissUndoRefillSheet() },
            )
        }

        pendingArchiveUnlockDate?.let { archiveDateKey ->
            ArchiveUnlockDialog(
                dateKey = archiveDateKey,
                hintBalance = hintBalance,
                formattedArchivePassPrice = archivePassPrice,
                onUnlockWithHint = { viewModel.unlockArchiveWithHint() },
                onUnlockWithAd = { viewModel.unlockArchiveWithAd() },
                onPurchaseArchivePass = { viewModel.purchaseArchivePassFromDialog() },
                onDismiss = { viewModel.dismissArchiveUnlockDialog() },
            )
        }

        if (showStatsSheet) {
            StatsBottomSheet(
                progress = progress,
                isProUnlocked = isProUnlocked,
                onShareClick = { viewModel.requestShareStats() },
                onDismiss = { viewModel.openStats(false) },
            )
        }

        if (showShareStatsSheet) {
            ShareStatsPreviewSheet(
                progress = progress,
                onDismiss = { viewModel.dismissShareStats() },
                onShowMessage = { msg -> viewModel.showToast(msg) },
            )
        }

        if (showSettingsSheet) {
            SettingsBottomSheet(
                settings = progress.settings,
                showResetBoard = screen == AppScreen.Game && !gameState.isLoading && !gameState.isSolved,
                canResetBoard = gameState.manualMarks.any { it != CellMark.EMPTY },
                resetUsedCount = gameState.resetUsedCount,
                isTutorialBoard = tutorialStep != null || gameState.board.id == SeededPuzzles.tutorialBoard.id,
                onRequestResetBoard = { viewModel.requestResetBoardConfirmation() },
                onDismiss = { viewModel.openSettings(false) },
                onSelectThemeMode = { viewModel.updateThemeMode(it) },
                onToggleSmartAssist = { viewModel.updateSmartAssist(it) },
                onToggleSound = { viewModel.updateSoundEnabled(it) },
                onToggleHaptics = { viewModel.updateHapticsEnabled(it) },
                onOpenShop = { viewModel.openShop(true) },
                onReplayTutorial = { viewModel.startInteractiveTutorial() },
            )
        }

        if (showResetConfirmation) {
            ResetBoardConfirmDialog(
                onConfirm = { viewModel.confirmResetBoard() },
                onDismiss = { viewModel.dismissResetBoardConfirmation() },
            )
        }

        victorySummary?.let { summary ->
            VictoryDialog(
                summary = summary,
                onContinueNext = { viewModel.onVictoryContinue(playNext = true) },
                onBackToHub = { viewModel.onVictoryContinue(playNext = false) },
                onShareResult = {
                    val shareText = StatsShareFormatter.buildSolveShareText(summary)
                    StatsCardShareExporter.launchTextShareChooser(context, shareText)
                },
            )
        }

        activeAdOverlay?.let { overlay ->
            SimulatedAdDialog(
                overlay = overlay,
                onComplete = { earned -> viewModel.monetization.completeActiveAd(earned) },
            )
        }

        if (activeBannerText != null) {
            val palette = CrownGridTheme.palette
            com.example.ui.components.NeoCard(
                backgroundColor = palette.cardHigh,
                borderColor = palette.stroke,
                cornerRadius = 14.dp,
                shadowOffset = 3.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 68.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.heroFill,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CrownBrandIcon(
                                tint = palette.onHeroFill,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    Text(
                        text = activeBannerText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                        color = palette.textPrimary,
                    )
                }
            }
        }

        BackHandler(enabled = showSplash) {
            viewModel.completeSplash()
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = EnterTransition.None,
            exit = fadeOut(
                animationSpec = tween(
                    durationMillis = 500,
                    easing = FastOutSlowInEasing,
                ),
            ),
        ) {
            AnimatedSplashOverlay(
                onFinished = { viewModel.completeSplash() },
            )
        }
    }
}

private fun screenDepth(screen: AppScreen): Int = when (screen) {
    AppScreen.Home -> 0
    is AppScreen.Campaign, AppScreen.DailyCalendar -> 1
    AppScreen.Game -> 2
}
