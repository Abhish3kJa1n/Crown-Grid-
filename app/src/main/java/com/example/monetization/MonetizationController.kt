package com.example.monetization

import kotlinx.coroutines.flow.StateFlow

enum class RewardPlacement {
    EARN_HINT,
    EARN_UNDOS,
    REPAIR_STREAK,
    UNLOCK_ARCHIVE_DAY,
}

data class SimulatedAdOverlay(
    val title: String,
    val subtitle: String,
    val isRewarded: Boolean,
    val placement: RewardPlacement? = null,
)

/**
 * Clean monetization boundary designed for effortless replacement with
 * Google AdMob (RewardedAd / InterstitialAd / AdView) and Google Play Billing (BillingClient).
 */
interface MonetizationController {
    val isAdFree: StateFlow<Boolean>
    val isProUnlocked: StateFlow<Boolean>
    val isArchivePassUnlocked: StateFlow<Boolean>
    val isVaultUnlocked: StateFlow<Boolean>
    val isWelcomeStarterClaimed: StateFlow<Boolean>
    val hasUnlimitedUndos: StateFlow<Boolean>
    val unlimitedUndoRemainingHours: StateFlow<Int>
    val availableStreakShields: StateFlow<Int>
    val hintBalance: StateFlow<Int>

    // Access & Bundle SKU Prices
    val formattedWelcomeStarterPrice: StateFlow<String>
    val formattedArchivePassPrice: StateFlow<String>
    val formattedRemoveAdsPrice: StateFlow<String>
    val formattedProBundlePrice: StateFlow<String>
    val formattedVaultBundlePrice: StateFlow<String>

    // Consumable Hint & Undo Ladder Prices
    val formattedPocketHintsPrice: StateFlow<String>
    val formattedTacticalHintsPrice: StateFlow<String>
    val formattedStrategistCratePrice: StateFlow<String>
    val formattedMasterChestPrice: StateFlow<String>

    val activeAdOverlay: StateFlow<SimulatedAdOverlay?>
    val statusMessage: StateFlow<String?>

    fun showRewardedAd(
        placement: RewardPlacement,
        onRewardEarned: () -> Unit,
        onDismissed: () -> Unit,
    )

    fun showInterstitialIfEligible(
        completedLevelCount: Int,
        onFinished: () -> Unit,
    )

    fun launchWelcomeStarterPurchase()
    fun launchArchivePassPurchase()
    fun launchRemoveAdsPurchase()
    fun launchProBundlePurchase()
    fun launchVaultBundlePurchase()

    fun launchPocketHintsPurchase()
    fun launchTacticalHintsPurchase()
    fun launchStrategistCratePurchase()
    fun launchMasterChestPurchase()

    fun restorePurchases()
    fun consumeHint(): Boolean
    fun consumeStreakShieldIfAvailable(): Boolean
    fun refreshTimeLimitedPerks()

    // Simulation controls for FakeMonetizationController preview modal
    fun completeActiveAd(earned: Boolean)
    fun clearStatusMessage()
}
