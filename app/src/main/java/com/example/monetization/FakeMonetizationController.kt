package com.example.monetization

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

/**
 * Local preview implementation of [MonetizationController] backed by [SharedPreferences].
 *
 * Swap this class with a production implementation backed by:
 * - Google Play Billing `BillingClient` for non-consumables (`remove_ads`, `archive_pass`,
 *   `pro_bundle`, `grandmaster_vault`) and consumables (`welcome_starter`, `hint_pocket_15`,
 *   `hint_tactical_30`, `hint_strategist_85`, `hint_master_200`).
 * - Google Mobile Ads SDK (`RewardedAd`, `InterstitialAd`, and adaptive `AdView` in `BannerAdSlot`).
 */
class FakeMonetizationController(
    private val prefs: SharedPreferences,
) : MonetizationController {

    private val _isVaultUnlocked = MutableStateFlow(prefs.getBoolean(KEY_IS_VAULT_UNLOCKED, false))
    override val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _isProUnlocked = MutableStateFlow(
        prefs.getBoolean(KEY_IS_PRO_UNLOCKED, false) || _isVaultUnlocked.value,
    )
    override val isProUnlocked: StateFlow<Boolean> = _isProUnlocked.asStateFlow()

    private val _isArchivePassUnlocked = MutableStateFlow(
        prefs.getBoolean(KEY_IS_ARCHIVE_PASS, false) || _isVaultUnlocked.value,
    )
    override val isArchivePassUnlocked: StateFlow<Boolean> = _isArchivePassUnlocked.asStateFlow()

    private val _isWelcomeStarterClaimed = MutableStateFlow(
        prefs.getBoolean(KEY_IS_WELCOME_CLAIMED, false),
    )
    override val isWelcomeStarterClaimed: StateFlow<Boolean> = _isWelcomeStarterClaimed.asStateFlow()

    private val _isAdFree = MutableStateFlow(computeIsAdFree())
    override val isAdFree: StateFlow<Boolean> = _isAdFree.asStateFlow()

    private val _hasUnlimitedUndos = MutableStateFlow(computeHasUnlimitedUndos())
    override val hasUnlimitedUndos: StateFlow<Boolean> = _hasUnlimitedUndos.asStateFlow()

    private val _unlimitedUndoRemainingHours = MutableStateFlow(computeUnlimitedUndoRemainingHours())
    override val unlimitedUndoRemainingHours: StateFlow<Int> = _unlimitedUndoRemainingHours.asStateFlow()

    private val _availableStreakShields = MutableStateFlow(computeAvailableStreakShields())
    override val availableStreakShields: StateFlow<Int> = _availableStreakShields.asStateFlow()

    private val _hintBalance = MutableStateFlow(
        if (prefs.contains(KEY_HINT_BALANCE)) prefs.getInt(KEY_HINT_BALANCE, INITIAL_FREE_HINTS)
        else {
            prefs.edit { putInt(KEY_HINT_BALANCE, INITIAL_FREE_HINTS) }
            INITIAL_FREE_HINTS
        },
    )
    override val hintBalance: StateFlow<Int> = _hintBalance.asStateFlow()

    // Tier-1 Calibrated Access & Bundle Prices (anchored ~40–60% below Queenzle)
    private val _formattedWelcomeStarterPrice = MutableStateFlow("$1.99")
    override val formattedWelcomeStarterPrice: StateFlow<String> = _formattedWelcomeStarterPrice.asStateFlow()

    private val _formattedArchivePassPrice = MutableStateFlow("$4.99")
    override val formattedArchivePassPrice: StateFlow<String> = _formattedArchivePassPrice.asStateFlow()

    private val _formattedRemoveAdsPrice = MutableStateFlow("$7.99")
    override val formattedRemoveAdsPrice: StateFlow<String> = _formattedRemoveAdsPrice.asStateFlow()

    private val _formattedProBundlePrice = MutableStateFlow("$11.99")
    override val formattedProBundlePrice: StateFlow<String> = _formattedProBundlePrice.asStateFlow()

    private val _formattedVaultBundlePrice = MutableStateFlow("$19.99")
    override val formattedVaultBundlePrice: StateFlow<String> = _formattedVaultBundlePrice.asStateFlow()

    // 4-Tier CRO Decoy Consumable Ladder
    private val _formattedPocketHintsPrice = MutableStateFlow("$1.99")
    override val formattedPocketHintsPrice: StateFlow<String> = _formattedPocketHintsPrice.asStateFlow()

    private val _formattedTacticalHintsPrice = MutableStateFlow("$3.99")
    override val formattedTacticalHintsPrice: StateFlow<String> = _formattedTacticalHintsPrice.asStateFlow()

    private val _formattedStrategistCratePrice = MutableStateFlow("$7.99")
    override val formattedStrategistCratePrice: StateFlow<String> = _formattedStrategistCratePrice.asStateFlow()

    private val _formattedMasterChestPrice = MutableStateFlow("$14.99")
    override val formattedMasterChestPrice: StateFlow<String> = _formattedMasterChestPrice.asStateFlow()

    private val _activeAdOverlay = MutableStateFlow<SimulatedAdOverlay?>(null)
    override val activeAdOverlay: StateFlow<SimulatedAdOverlay?> = _activeAdOverlay.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    override val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var pendingRewardEarned: (() -> Unit)? = null
    private var pendingAdDismissed: (() -> Unit)? = null

    override fun showRewardedAd(
        placement: RewardPlacement,
        onRewardEarned: () -> Unit,
        onDismissed: () -> Unit,
    ) {
        val (title, subtitle) = when (placement) {
            RewardPlacement.EARN_HINT ->
                "Sponsor Reward • +1 Smart Hint" to "Watch to earn +1 Smart Hint."
            RewardPlacement.EARN_UNDOS ->
                "Sponsor Reward • +5 Undos" to "Watch to add +5 Undos on this board."
            RewardPlacement.REPAIR_STREAK ->
                "Sponsor Reward • Repair Streak" to "Watch to protect yesterday's daily streak."
            RewardPlacement.UNLOCK_ARCHIVE_DAY ->
                "Sponsor Reward • Unlock Archive Puzzle" to "Watch to play this past Daily Challenge."
        }
        pendingRewardEarned = {
            if (placement == RewardPlacement.EARN_HINT) {
                addHints(1)
            }
            onRewardEarned()
        }
        pendingAdDismissed = onDismissed
        _activeAdOverlay.value = SimulatedAdOverlay(
            title = title,
            subtitle = subtitle,
            isRewarded = true,
            placement = placement,
        )
    }

    override fun showInterstitialIfEligible(
        completedLevelCount: Int,
        onFinished: () -> Unit,
    ) {
        refreshTimeLimitedPerks()
        val nowMs = System.currentTimeMillis()
        val lastShownMs = prefs.getLong(KEY_LAST_INTERSTITIAL_MS, 0L)
        val withinCooldown = lastShownMs > 0L && (nowMs - lastShownMs) < INTERSTITIAL_COOLDOWN_MS
        // Zero forced ads during Warmup / first 3 solves, then every 3rd solve with a 120s cooldown floor
        if (_isAdFree.value || completedLevelCount <= 3 || completedLevelCount % 3 != 0 || withinCooldown) {
            onFinished()
            return
        }
        prefs.edit { putLong(KEY_LAST_INTERSTITIAL_MS, nowMs) }
        pendingRewardEarned = null
        pendingAdDismissed = onFinished
        _activeAdOverlay.value = SimulatedAdOverlay(
            title = "Sponsored Break",
            subtitle = "Short break every 3 solves • Remove Ads ($7.99) or Crown Grid Pro anytime.",
            isRewarded = false,
        )
    }

    override fun launchWelcomeStarterPurchase() {
        if (_isWelcomeStarterClaimed.value) {
            _statusMessage.value = "Welcome Starter Pack already claimed on this device."
            return
        }
        val now = System.currentTimeMillis()
        val threeDaysUntil = now + TimeUnit.DAYS.toMillis(3)
        val nextUndoUntil = maxOf(prefs.getLong(KEY_TIMED_UNDO_UNTIL_MS, 0L), threeDaysUntil)
        val nextAdTrialUntil = maxOf(prefs.getLong(KEY_AD_FREE_TRIAL_UNTIL_MS, 0L), threeDaysUntil)
        _isWelcomeStarterClaimed.value = true
        prefs.edit {
            putBoolean(KEY_IS_WELCOME_CLAIMED, true)
            putLong(KEY_AD_FREE_TRIAL_UNTIL_MS, nextAdTrialUntil)
            putLong(KEY_TIMED_UNDO_UNTIL_MS, nextUndoUntil)
        }
        addHints(15)
        refreshTimeLimitedPerks()
        _statusMessage.value = "Welcome Pack active! +15 Hints, 3d Ad-Free & 3d Unlimited Undos."
    }

    override fun launchArchivePassPurchase() {
        if (_isArchivePassUnlocked.value) {
            _statusMessage.value = "Daily Archive & Streak Pass is already active."
            return
        }
        _isArchivePassUnlocked.value = true
        prefs.edit { putBoolean(KEY_IS_ARCHIVE_PASS, true) }
        refreshShieldState()
        _statusMessage.value = "Archive Pass unlocked! All past dailies + 2 Weekly Streak Shields."
    }

    override fun launchRemoveAdsPurchase() {
        _isAdFree.value = true
        prefs.edit { putBoolean(KEY_IS_AD_FREE, true) }
        _statusMessage.value = "Ad-Free unlocked! Banners & interstitial breaks removed."
    }

    override fun launchProBundlePurchase() {
        if (_isProUnlocked.value) {
            _statusMessage.value = "Crown Grid Pro is already active on this device."
            return
        }
        _isProUnlocked.value = true
        _isAdFree.value = true
        _hasUnlimitedUndos.value = true
        prefs.edit {
            putBoolean(KEY_IS_PRO_UNLOCKED, true)
            putBoolean(KEY_IS_AD_FREE, true)
        }
        addHints(40)
        refreshShieldState()
        _statusMessage.value = "Crown Grid Pro active! Ad-Free, All Tiers & Endless, Unlimited Undos + 40 Hints."
    }

    override fun launchVaultBundlePurchase() {
        if (_isVaultUnlocked.value) {
            _statusMessage.value = "Grandmaster Complete Vault is already active."
            return
        }
        _isVaultUnlocked.value = true
        _isProUnlocked.value = true
        _isArchivePassUnlocked.value = true
        _isAdFree.value = true
        _hasUnlimitedUndos.value = true
        prefs.edit {
            putBoolean(KEY_IS_VAULT_UNLOCKED, true)
            putBoolean(KEY_IS_PRO_UNLOCKED, true)
            putBoolean(KEY_IS_ARCHIVE_PASS, true)
            putBoolean(KEY_IS_AD_FREE, true)
        }
        addHints(100)
        refreshShieldState()
        _statusMessage.value = "Grandmaster Vault unlocked! Full Archive, All Tiers, Unlimited Undos & Shields + 100 Hints."
    }

    override fun launchPocketHintsPurchase() {
        addHints(15)
        _statusMessage.value = "+15 Smart Hints added to your balance."
    }

    override fun launchTacticalHintsPurchase() {
        addHints(30)
        _statusMessage.value = "+30 Smart Hints added to your balance."
    }

    override fun launchStrategistCratePurchase() {
        val now = System.currentTimeMillis()
        val nextUndoUntil = maxOf(prefs.getLong(KEY_TIMED_UNDO_UNTIL_MS, 0L), now) + TimeUnit.HOURS.toMillis(48)
        prefs.edit { putLong(KEY_TIMED_UNDO_UNTIL_MS, nextUndoUntil) }
        addHints(85)
        refreshTimeLimitedPerks()
        _statusMessage.value = "+85 Hints & 48h Unlimited Undos activated!"
    }

    override fun launchMasterChestPurchase() {
        val now = System.currentTimeMillis()
        val nextUndoUntil = maxOf(prefs.getLong(KEY_TIMED_UNDO_UNTIL_MS, 0L), now) + TimeUnit.DAYS.toMillis(14)
        prefs.edit { putLong(KEY_TIMED_UNDO_UNTIL_MS, nextUndoUntil) }
        addHints(200)
        refreshTimeLimitedPerks()
        _statusMessage.value = "+200 Hints & 14-Day Unlimited Undos activated!"
    }

    override fun restorePurchases() {
        val restoredVault = prefs.getBoolean(KEY_IS_VAULT_UNLOCKED, false)
        val restoredPro = prefs.getBoolean(KEY_IS_PRO_UNLOCKED, false) || restoredVault
        val restoredArchive = prefs.getBoolean(KEY_IS_ARCHIVE_PASS, false) || restoredVault
        val restoredPermanentAdFree = prefs.getBoolean(KEY_IS_AD_FREE, false) || restoredPro
        _isVaultUnlocked.value = restoredVault
        _isProUnlocked.value = restoredPro
        _isArchivePassUnlocked.value = restoredArchive
        _isWelcomeStarterClaimed.value = prefs.getBoolean(KEY_IS_WELCOME_CLAIMED, false)
        refreshTimeLimitedPerks()
        refreshShieldState()
        _statusMessage.value = when {
            restoredVault -> "Purchases restored: Grandmaster Complete Vault active."
            restoredPro -> "Purchases restored: Crown Grid Pro active."
            restoredArchive && restoredPermanentAdFree -> "Purchases restored: Archive Pass & Ad-Free active."
            restoredArchive -> "Purchases restored: Daily Archive Pass active."
            restoredPermanentAdFree -> "Purchases restored: Ad-Free active."
            else -> "No previous purchases found on this device."
        }
    }

    override fun consumeHint(): Boolean {
        val current = _hintBalance.value
        if (current <= 0) return false
        val updated = current - 1
        _hintBalance.value = updated
        prefs.edit { putInt(KEY_HINT_BALANCE, updated) }
        return true
    }

    override fun consumeStreakShieldIfAvailable(): Boolean {
        if (_isVaultUnlocked.value) return true
        refreshShieldState()
        val available = _availableStreakShields.value
        if (available <= 0) return false
        val currentWeek = currentWeekBucket()
        val used = prefs.getInt(KEY_SHIELDS_USED_COUNT, 0)
        prefs.edit {
            putLong(KEY_SHIELDS_USED_WEEK, currentWeek)
            putInt(KEY_SHIELDS_USED_COUNT, used + 1)
        }
        refreshShieldState()
        return true
    }

    override fun refreshTimeLimitedPerks() {
        _isAdFree.value = computeIsAdFree()
        _hasUnlimitedUndos.value = computeHasUnlimitedUndos()
        _unlimitedUndoRemainingHours.value = computeUnlimitedUndoRemainingHours()
        refreshShieldState()
    }

    override fun completeActiveAd(earned: Boolean) {
        val current = _activeAdOverlay.value ?: return
        _activeAdOverlay.value = null
        val onEarned = pendingRewardEarned
        val onDismissed = pendingAdDismissed
        pendingRewardEarned = null
        pendingAdDismissed = null
        if (current.isRewarded && earned) {
            onEarned?.invoke()
        } else {
            onDismissed?.invoke()
        }
    }

    override fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun addHints(amount: Int) {
        val updated = _hintBalance.value + amount
        _hintBalance.value = updated
        prefs.edit { putInt(KEY_HINT_BALANCE, updated) }
    }

    private fun computeIsAdFree(): Boolean {
        if (_isVaultUnlocked.value || _isProUnlocked.value || prefs.getBoolean(KEY_IS_AD_FREE, false)) {
            return true
        }
        return prefs.getLong(KEY_AD_FREE_TRIAL_UNTIL_MS, 0L) > System.currentTimeMillis()
    }

    private fun computeHasUnlimitedUndos(): Boolean {
        if (_isVaultUnlocked.value || _isProUnlocked.value) return true
        return prefs.getLong(KEY_TIMED_UNDO_UNTIL_MS, 0L) > System.currentTimeMillis()
    }

    private fun computeUnlimitedUndoRemainingHours(): Int {
        if (_isVaultUnlocked.value || _isProUnlocked.value) return Int.MAX_VALUE
        val remainingMs = prefs.getLong(KEY_TIMED_UNDO_UNTIL_MS, 0L) - System.currentTimeMillis()
        if (remainingMs <= 0L) return 0
        return ((remainingMs + TimeUnit.HOURS.toMillis(1) - 1) / TimeUnit.HOURS.toMillis(1)).toInt()
    }

    private fun currentWeekBucket(): Long = System.currentTimeMillis() / TimeUnit.DAYS.toMillis(7)

    private fun weeklyShieldQuota(): Int {
        if (_isVaultUnlocked.value) return Int.MAX_VALUE
        var quota = 0
        if (_isArchivePassUnlocked.value) quota += 2
        if (_isProUnlocked.value) quota += 1
        return quota
    }

    private fun computeAvailableStreakShields(): Int {
        val quota = weeklyShieldQuota()
        if (quota == Int.MAX_VALUE) return Int.MAX_VALUE
        if (quota == 0) return 0
        val currentWeek = currentWeekBucket()
        val storedWeek = prefs.getLong(KEY_SHIELDS_USED_WEEK, -1L)
        val used = if (storedWeek == currentWeek) prefs.getInt(KEY_SHIELDS_USED_COUNT, 0) else 0
        return (quota - used).coerceAtLeast(0)
    }

    private fun refreshShieldState() {
        val currentWeek = currentWeekBucket()
        val storedWeek = prefs.getLong(KEY_SHIELDS_USED_WEEK, -1L)
        if (storedWeek != currentWeek) {
            prefs.edit {
                putLong(KEY_SHIELDS_USED_WEEK, currentWeek)
                putInt(KEY_SHIELDS_USED_COUNT, 0)
            }
        }
        _availableStreakShields.value = computeAvailableStreakShields()
    }

    companion object {
        private const val KEY_IS_AD_FREE = "monetization_is_ad_free"
        private const val KEY_IS_PRO_UNLOCKED = "monetization_is_pro_unlocked"
        private const val KEY_IS_ARCHIVE_PASS = "monetization_is_archive_pass"
        private const val KEY_IS_VAULT_UNLOCKED = "monetization_is_vault_unlocked"
        private const val KEY_IS_WELCOME_CLAIMED = "monetization_is_welcome_claimed"
        private const val KEY_AD_FREE_TRIAL_UNTIL_MS = "monetization_ad_free_trial_until_ms"
        private const val KEY_TIMED_UNDO_UNTIL_MS = "monetization_timed_undo_until_ms"
        private const val KEY_SHIELDS_USED_WEEK = "monetization_shields_used_week"
        private const val KEY_SHIELDS_USED_COUNT = "monetization_shields_used_count"
        private const val KEY_LAST_INTERSTITIAL_MS = "monetization_last_interstitial_ms"
        private const val KEY_HINT_BALANCE = "monetization_hint_balance"
        const val INITIAL_FREE_HINTS = 3
        const val INTERSTITIAL_COOLDOWN_MS = 120_000L
    }
}
