package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsPlayer
import com.example.data.PuzzleRepository
import com.example.data.SimpleDate
import com.example.domain.engine.ConflictDetector
import com.example.domain.engine.PuzzleGenerator
import com.example.domain.engine.SeededPuzzles
import com.example.domain.engine.SmartHintEngine
import com.example.domain.engine.UndoPolicy
import com.example.domain.model.AppThemeMode
import com.example.domain.model.CellMark
import com.example.domain.model.DifficultyTier
import com.example.domain.model.GameProgress
import com.example.domain.model.HintResult
import com.example.domain.model.PuzzleBoard
import com.example.domain.model.SavedSession
import com.example.monetization.FakeMonetizationController
import com.example.monetization.MonetizationController
import com.example.monetization.RewardPlacement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AppScreen {
    data object Home : AppScreen
    data class Campaign(val tier: DifficultyTier) : AppScreen
    data object DailyCalendar : AppScreen
    data object Game : AppScreen
}

sealed interface HapticEvent {
    data object CrownPlaced : HapticEvent
    data object ConflictAlert : HapticEvent
    data object Victory : HapticEvent
    data object SoftTick : HapticEvent
}

data class VictorySummary(
    val board: PuzzleBoard,
    val elapsedSeconds: Int,
    val movesCount: Int,
    val isNewPersonalBest: Boolean,
    val personalBestSeconds: Int,
    val streakAfterSolve: Int,
    val showDailyStreakBanner: Boolean = false,
    val starsEarned: Int = 0,
    val starHeadline: String = "",
    val hintsUsed: Int = 0,
    val parSeconds: Int = 0,
    val unlockMilestoneText: String? = null,
)

data class GameUiState(
    val board: PuzzleBoard = SeededPuzzles.tutorialBoard,
    val manualMarks: List<CellMark> = List(16) { CellMark.EMPTY },
    val autoXIndices: Set<Int> = emptySet(),
    val visibleConflicts: Set<Int> = emptySet(),
    val undoStack: List<List<CellMark>> = emptyList(),
    val elapsedSeconds: Int = 0,
    val movesCount: Int = 0,
    val hintsUsedCount: Int = 0,
    val undoUsedCount: Int = 0,
    val bonusUndosGranted: Int = 0,
    val unlimitedUndoForBoard: Boolean = false,
    val resetUsedCount: Int = 0,
    val isLoading: Boolean = false,
    val activeHint: HintResult? = null,
    val isSolved: Boolean = false,
) {
    val canResetBoard: Boolean
        get() = resetUsedCount < UndoPolicy.MAX_RESETS_PER_BOARD

    fun remainingUndos(hasUnlimitedUndoPerk: Boolean): Int? {
        if (hasUnlimitedUndoPerk || unlimitedUndoForBoard) return null
        val quota = UndoPolicy.freeUndoQuotaForBoard(board.size) ?: return null
        return (quota + bonusUndosGranted - undoUsedCount).coerceAtLeast(0)
    }
}

class CrownGridViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("crown_grid_prefs", Context.MODE_PRIVATE)
    private val repository = PuzzleRepository(prefs)
    val monetization: MonetizationController = FakeMonetizationController(prefs)
    private val soundPlayer = SoundEffectsPlayer()

    private val _progress = MutableStateFlow(repository.loadProgress())
    val progress: StateFlow<GameProgress> = _progress.asStateFlow()

    private val _screen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _gameState = MutableStateFlow(GameUiState())
    val gameState: StateFlow<GameUiState> = _gameState.asStateFlow()

    private val _tutorialStep = MutableStateFlow<Int?>(null)
    val tutorialStep: StateFlow<Int?> = _tutorialStep.asStateFlow()

    private val _victorySummary = MutableStateFlow<VictorySummary?>(null)
    val victorySummary: StateFlow<VictorySummary?> = _victorySummary.asStateFlow()

    private val _showShopSheet = MutableStateFlow(false)
    val showShopSheet: StateFlow<Boolean> = _showShopSheet.asStateFlow()

    private val _shopInitialTab = MutableStateFlow(0)
    val shopInitialTab: StateFlow<Int> = _shopInitialTab.asStateFlow()

    private val _showStatsSheet = MutableStateFlow(false)
    val showStatsSheet: StateFlow<Boolean> = _showStatsSheet.asStateFlow()

    private val _showShareStatsSheet = MutableStateFlow(false)
    val showShareStatsSheet: StateFlow<Boolean> = _showShareStatsSheet.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _showResetConfirmation = MutableStateFlow(false)
    val showResetConfirmation: StateFlow<Boolean> = _showResetConfirmation.asStateFlow()

    private val _showHintRefillSheet = MutableStateFlow(false)
    val showHintRefillSheet: StateFlow<Boolean> = _showHintRefillSheet.asStateFlow()

    private val _showUndoRefillSheet = MutableStateFlow(false)
    val showUndoRefillSheet: StateFlow<Boolean> = _showUndoRefillSheet.asStateFlow()

    private val _pendingArchiveUnlockDate = MutableStateFlow<String?>(null)
    val pendingArchiveUnlockDate: StateFlow<String?> = _pendingArchiveUnlockDate.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _hapticEvents = MutableSharedFlow<HapticEvent>(extraBufferCapacity = 8)
    val hapticEvents: SharedFlow<HapticEvent> = _hapticEvents.asSharedFlow()

    private var timerJob: Job? = null
    private var conflictJob: Job? = null
    private var saveJob: Job? = null
    private var lastProceduralIndex = 0
    private var pendingRefillArchiveDate: String? = null
    private var pendingUndoUnlockFromHint: Boolean = false
    private var isApplyingAutoShields: Boolean = false

    init {
        soundPlayer.enabled = _progress.value.settings.soundEnabled
        monetization.refreshTimeLimitedPerks()
        viewModelScope.launch {
            monetization.availableStreakShields.collect { shields ->
                if (shields > 0) {
                    applyAutoStreakShieldsIfNeeded()
                }
            }
        }
        if (!_progress.value.tutorialCompleted) {
            startInteractiveTutorial()
        }
    }

    fun openCampaignTier(tier: DifficultyTier) {
        navigateTo(AppScreen.Campaign(tier))
    }

    private fun lockedTierMessage(tier: DifficultyTier, prog: GameProgress): String {
        val status = prog.tierUnlockStatus(tier) ?: return ""
        val remainingWins = (status.requiredWins - status.prevWins).coerceAtLeast(0)
        val remainingStars = (status.requiredStars - status.prevStars).coerceAtLeast(0)
        return when {
            remainingWins > 0 && remainingStars > 0 ->
                "${tier.gridLabel} ${tier.title} locked: clear $remainingWins more ${status.prevTier.title} board${if (remainingWins == 1) "" else "s"} & earn $remainingStars ★ (or Pro)."
            remainingWins > 0 ->
                "${tier.gridLabel} ${tier.title} locked: complete all ${status.requiredWins} ${status.prevTier.title} puzzles ($remainingWins left)."
            else ->
                "${tier.gridLabel} ${tier.title} locked: earn $remainingStars more ★ in ${status.prevTier.title} for mastery (or unlock Pro)."
        }
    }

    fun navigateTo(target: AppScreen) {
        if (target != AppScreen.Game) {
            pauseTimer()
        } else if (!_gameState.value.isSolved && !_gameState.value.isLoading) {
            startTimer()
        }
        _screen.value = target
    }

    fun navigateBackFromSecondary() {
        when (_screen.value) {
            AppScreen.Game -> {
                if (_tutorialStep.value != null) {
                    skipTutorial()
                } else {
                    val state = _gameState.value
                    val hasTouchedBoard = state.movesCount > 0 ||
                        state.undoUsedCount > 0 ||
                        state.resetUsedCount > 0 ||
                        state.manualMarks.any { it != CellMark.EMPTY }
                    if (hasTouchedBoard) {
                        persistActiveSession(immediate = true)
                    } else if (_progress.value.activeSession != null) {
                        val cleared = _progress.value.copy(activeSession = null)
                        _progress.value = cleared
                        saveProgressImmediate(cleared)
                    }
                    pauseTimer()
                    _screen.value = AppScreen.Home
                }
            }
            is AppScreen.Campaign, AppScreen.DailyCalendar -> {
                _screen.value = AppScreen.Home
            }
            AppScreen.Home -> Unit
        }
    }

    fun completeSplash() {
        if (!_showSplash.value) return
        _showSplash.value = false
        if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
            startTimer()
        }
    }

    fun openShop(open: Boolean, initialTab: Int = 0) {
        if (open) {
            monetization.refreshTimeLimitedPerks()
            _shopInitialTab.value = initialTab.coerceIn(0, 1)
            if (_screen.value == AppScreen.Game) {
                pauseTimer()
            }
        } else if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
            startTimer()
        }
        _showShopSheet.value = open
    }

    fun openShopFromHintRefill() {
        _showHintRefillSheet.value = false
        pendingRefillArchiveDate = null
        pendingUndoUnlockFromHint = false
        openShop(open = true, initialTab = 1)
    }

    fun openShopFromUndoRefill() {
        _showUndoRefillSheet.value = false
        openShop(open = true, initialTab = 1)
    }

    fun openStats(open: Boolean) {
        _showStatsSheet.value = open
    }

    fun requestShareStats() {
        if (_progress.value.totalGamesPlayed == 0) {
            _toastMessage.value = "Finish at least 1 board to share your scorecard."
            return
        }
        _showStatsSheet.value = false
        _showShareStatsSheet.value = true
    }

    fun dismissShareStats() {
        _showShareStatsSheet.value = false
        _showStatsSheet.value = true
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun openSettings(open: Boolean) {
        _showSettingsSheet.value = open
    }

    fun requestResetBoardConfirmation() {
        val state = _gameState.value
        if (state.isLoading || state.isSolved || state.manualMarks.all { it == CellMark.EMPTY }) return
        if (_tutorialStep.value == null && !state.canResetBoard) {
            _toastMessage.value = "Board reset already used (1/1) — tap tiles to clear."
            return
        }
        _showResetConfirmation.value = true
    }

    fun dismissResetBoardConfirmation() {
        _showResetConfirmation.value = false
    }

    fun confirmResetBoard() {
        _showResetConfirmation.value = false
        _showSettingsSheet.value = false
        resetBoard()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun startInteractiveTutorial() {
        val board = SeededPuzzles.tutorialBoard
        _tutorialStep.value = 0
        _victorySummary.value = null
        loadBoardIntoState(
            board = board,
            marks = List(board.size * board.size) { CellMark.EMPTY },
            history = emptyList(),
            elapsedSeconds = 0,
            movesCount = 0,
        )
        _screen.value = AppScreen.Game
    }

    fun skipTutorial() {
        _tutorialStep.value = null
        val updated = _progress.value.copy(tutorialCompleted = true)
        _progress.value = updated
        saveProgressImmediate(updated)
        pauseTimer()
        _screen.value = AppScreen.Home
    }

    fun resumeActiveSession() {
        val session = _progress.value.activeSession ?: return
        _tutorialStep.value = null
        _victorySummary.value = null
        loadBoardIntoState(
            board = session.board,
            marks = session.manualMarks,
            history = session.history,
            elapsedSeconds = session.elapsedSeconds,
            movesCount = session.movesCount,
            hintsUsedCount = session.hintsUsedCount,
            undoUsedCount = session.undoUsedCount,
            bonusUndosGranted = session.bonusUndosGranted,
            unlimitedUndoForBoard = session.unlimitedUndoForBoard,
            resetUsedCount = session.resetUsedCount,
        )
        _screen.value = AppScreen.Game
    }

    fun startCuratedPuzzle(board: PuzzleBoard) {
        val prog = _progress.value
        val isPro = monetization.isProUnlocked.value
        if (!prog.isTierUnlocked(board.difficulty, isPro)) {
            _toastMessage.value = lockedTierMessage(board.difficulty, prog)
            return
        }
        if (!prog.isCuratedLevelUnlocked(board.id, board.difficulty, isPro)) {
            _toastMessage.value = "Locked: solve an earlier ${board.difficulty.title} puzzle first (or unlock all with Pro)."
            return
        }
        abandonActiveSessionIfAny()
        _tutorialStep.value = null
        _victorySummary.value = null
        loadBoardIntoState(
            board = board,
            marks = List(board.size * board.size) { CellMark.EMPTY },
            history = emptyList(),
            elapsedSeconds = 0,
            movesCount = 0,
            hintsUsedCount = 0,
        )
        _screen.value = AppScreen.Game
    }

    fun startProceduralPuzzle(tier: DifficultyTier) {
        val prog = _progress.value
        val isPro = monetization.isProUnlocked.value
        if (!prog.isTierUnlocked(tier, isPro)) {
            _toastMessage.value = lockedTierMessage(tier, prog)
            return
        }
        if (!prog.isProceduralUnlocked(tier, isPro)) {
            val required = prog.requiredEndlessStarsForTier(tier)
            val remaining = (required - prog.curatedStarsForTier(tier)).coerceAtLeast(1)
            _toastMessage.value = "Endless ${tier.gridLabel} locked: earn $remaining more ${tier.title} star${if (remaining == 1) "" else "s"} (or unlock Pro)."
            return
        }
        abandonActiveSessionIfAny()
        _tutorialStep.value = null
        _victorySummary.value = null
        _screen.value = AppScreen.Game
        pauseTimer()
        _gameState.update { it.copy(isLoading = true, activeHint = null, visibleConflicts = emptySet(), isSolved = false) }

        val seed = System.currentTimeMillis() xor (++lastProceduralIndex * 2654435761L)
        val boardId = "proc_${tier.name.lowercase()}_$seed"
        val title = "${tier.title} • Endless"

        viewModelScope.launch {
            val generated = withContext(Dispatchers.Default) {
                PuzzleGenerator.generatePuzzle(
                    difficulty = tier,
                    seed = seed,
                    id = boardId,
                    title = title,
                )
            }
            loadBoardIntoState(
                board = generated,
                marks = List(generated.size * generated.size) { CellMark.EMPTY },
                history = emptyList(),
                elapsedSeconds = 0,
                movesCount = 0,
                hintsUsedCount = 0,
            )
        }
    }

    fun startDailyPuzzle(dateKey: String = SimpleDate.today().toKey()) {
        val todayKey = SimpleDate.today().toKey()
        val prog = _progress.value
        val isToday = dateKey == todayKey
        val hasArchivePass = monetization.isArchivePassUnlocked.value || monetization.isVaultUnlocked.value
        val isUnlocked = isToday ||
            hasArchivePass ||
            prog.dailyCompletions.containsKey(dateKey) ||
            prog.unlockedArchiveDates.contains(dateKey)

        if (!isUnlocked) {
            _pendingArchiveUnlockDate.value = dateKey
            return
        }

        launchDailyBoard(dateKey)
    }

    fun dismissArchiveUnlockDialog() {
        _pendingArchiveUnlockDate.value = null
    }

    fun purchaseArchivePassFromDialog() {
        val dateKey = _pendingArchiveUnlockDate.value
        monetization.launchArchivePassPurchase()
        if (monetization.isArchivePassUnlocked.value && dateKey != null) {
            _pendingArchiveUnlockDate.value = null
            launchDailyBoard(dateKey)
        }
    }

    fun unlockArchiveWithHint() {
        val dateKey = _pendingArchiveUnlockDate.value ?: return
        if (monetization.consumeHint()) {
            _pendingArchiveUnlockDate.value = null
            val updated = _progress.value.copy(
                unlockedArchiveDates = _progress.value.unlockedArchiveDates + dateKey,
            )
            _progress.value = updated
            saveProgressImmediate(updated)
            launchDailyBoard(dateKey)
        } else {
            pendingUndoUnlockFromHint = false
            pendingRefillArchiveDate = dateKey
            _pendingArchiveUnlockDate.value = null
            _showHintRefillSheet.value = true
        }
    }

    fun unlockArchiveWithAd() {
        val dateKey = _pendingArchiveUnlockDate.value ?: return
        _pendingArchiveUnlockDate.value = null
        monetization.showRewardedAd(
            placement = RewardPlacement.UNLOCK_ARCHIVE_DAY,
            onRewardEarned = {
                val updated = _progress.value.copy(
                    unlockedArchiveDates = _progress.value.unlockedArchiveDates + dateKey,
                )
                _progress.value = updated
                saveProgressImmediate(updated)
                launchDailyBoard(dateKey)
            },
            onDismissed = {
                _toastMessage.value = "Watch the full reward to unlock $dateKey."
            },
        )
    }

    private fun launchDailyBoard(dateKey: String) {
        abandonActiveSessionIfAny()
        _tutorialStep.value = null
        _victorySummary.value = null
        _screen.value = AppScreen.Game
        pauseTimer()
        _gameState.update { it.copy(isLoading = true, activeHint = null, visibleConflicts = emptySet(), isSolved = false) }

        viewModelScope.launch {
            val board = withContext(Dispatchers.Default) {
                val seed = PuzzleGenerator.dailySeedForDate(dateKey)
                val tier = PuzzleGenerator.difficultyForDate(dateKey)
                val parsed = SimpleDate.parse(dateKey)
                val label = parsed?.shortDisplayLabel() ?: dateKey
                PuzzleGenerator.generatePuzzle(
                    difficulty = tier,
                    seed = seed,
                    id = "daily_$dateKey",
                    title = "Daily • $label",
                    isDaily = true,
                    dailyDateKey = dateKey,
                )
            }
            loadBoardIntoState(
                board = board,
                marks = List(board.size * board.size) { CellMark.EMPTY },
                history = emptyList(),
                elapsedSeconds = 0,
                movesCount = 0,
            )
        }
    }

    private fun applyAutoStreakShieldsIfNeeded() {
        if (isApplyingAutoShields) return
        val available = monetization.availableStreakShields.value
        if (available <= 0) return
        val today = SimpleDate.today()
        val current = _progress.value
        val gapDates = current.findAutoShieldGapDates(
            today = today,
            availableShields = available,
        )
        if (gapDates.isEmpty()) return

        isApplyingAutoShields = true
        try {
            val appliedDates = mutableListOf<String>()
            for (dateKey in gapDates) {
                if (monetization.consumeStreakShieldIfAvailable()) {
                    appliedDates += dateKey
                } else {
                    break
                }
            }
            if (appliedDates.isEmpty()) return

            val newRepaired = current.repairedStreakDates + appliedDates
            val streaks = repository.computeStreaks(
                liveDailyDates = current.liveDailyDates,
                repairedDates = newRepaired,
                today = today,
            )
            val updated = current.copy(
                repairedStreakDates = newRepaired,
                currentStreak = streaks.first,
                longestStreak = maxOf(current.longestStreak, streaks.second),
            )
            _progress.value = updated
            saveProgressImmediate(updated)
            val count = appliedDates.size
            _toastMessage.value = if (count == 1) {
                "Streak Shield protected your ${streaks.first}-day streak!"
            } else {
                "$count Streak Shields protected your ${streaks.first}-day streak!"
            }
        } finally {
            isApplyingAutoShields = false
        }
    }

    fun repairStreakForDate(dateKey: String) {
        if (monetization.consumeStreakShieldIfAvailable()) {
            applyStreakRepair(dateKey, usedShield = true)
            return
        }
        monetization.showRewardedAd(
            placement = RewardPlacement.REPAIR_STREAK,
            onRewardEarned = { applyStreakRepair(dateKey, usedShield = false) },
            onDismissed = {
                _toastMessage.value = "Complete the reward to repair your streak."
            },
        )
    }

    private fun applyStreakRepair(dateKey: String, usedShield: Boolean) {
        val current = _progress.value
        val newRepaired = current.repairedStreakDates + dateKey
        val streaks = repository.computeStreaks(
            liveDailyDates = current.liveDailyDates,
            repairedDates = newRepaired,
            today = SimpleDate.today(),
        )
        val updated = current.copy(
            repairedStreakDates = newRepaired,
            currentStreak = streaks.first,
            longestStreak = maxOf(current.longestStreak, streaks.second),
        )
        _progress.value = updated
        saveProgressImmediate(updated)
        _toastMessage.value = if (usedShield) {
            "Streak Shield used! Current streak: ${streaks.first} days."
        } else {
            "Streak repaired! Current streak: ${streaks.first} days."
        }
    }

    fun onCellTap(index: Int) {
        val state = _gameState.value
        if (state.isLoading || state.isSolved || index !in state.manualMarks.indices) return

        // Tutorial guardrails so steps 1 & 2 guide the player cleanly
        val step = _tutorialStep.value
        if (step == 0 && index != 1) {
            _toastMessage.value = "Tap the highlighted tile in the top row twice to place a Crown."
            return
        }
        if (step == 1 && index != 7) {
            _toastMessage.value = "Tap the highlighted forced tile in Region 2 twice."
            return
        }

        val currentMark = state.manualMarks[index]
        val nextMark = when (currentMark) {
            CellMark.EMPTY -> CellMark.USER_X
            CellMark.USER_X -> CellMark.CROWN
            CellMark.CROWN -> CellMark.EMPTY
        }

        val nextMarks = state.manualMarks.toMutableList().apply { set(index, nextMark) }
        val nextHistory = state.undoStack + listOf(state.manualMarks)

        when (nextMark) {
            CellMark.USER_X -> {
                soundPlayer.playMarkX()
                emitHaptic(HapticEvent.SoftTick)
            }
            CellMark.CROWN -> {
                soundPlayer.playPlaceCrown()
                emitHaptic(HapticEvent.CrownPlaced)
            }
            CellMark.EMPTY -> {
                soundPlayer.playClear()
            }
        }

        applyBoardMutation(nextMarks, nextHistory, incrementMoves = true)
    }

    fun onDragMarkCell(index: Int, markAsX: Boolean, startNewUndoEntry: Boolean) {
        val state = _gameState.value
        if (state.isLoading || state.isSolved || _tutorialStep.value != null) return
        if (index !in state.manualMarks.indices) return

        val currentMark = state.manualMarks[index]
        val targetMark = if (markAsX) CellMark.USER_X else CellMark.EMPTY
        // Never modify a placed Crown during a drag-X stroke
        if (currentMark == CellMark.CROWN || currentMark == targetMark) return

        val nextMarks = state.manualMarks.toMutableList().apply { set(index, targetMark) }
        val nextHistory = if (startNewUndoEntry) {
            state.undoStack + listOf(state.manualMarks)
        } else {
            state.undoStack
        }

        if (markAsX) {
            soundPlayer.playMarkX()
            emitHaptic(HapticEvent.SoftTick)
        } else {
            soundPlayer.playClear()
        }

        applyBoardMutation(nextMarks, nextHistory, incrementMoves = startNewUndoEntry)
    }

    fun undo() {
        val state = _gameState.value
        if (state.isLoading || state.isSolved || state.undoStack.isEmpty()) return

        monetization.refreshTimeLimitedPerks()
        val isTutorial = _tutorialStep.value != null
        val remainingUndos = if (isTutorial) {
            null
        } else {
            state.remainingUndos(monetization.hasUnlimitedUndos.value)
        }

        if (remainingUndos != null && remainingUndos <= 0) {
            pauseTimer()
            _showUndoRefillSheet.value = true
            return
        }

        val prev = state.undoStack.last()
        val remaining = state.undoStack.dropLast(1)
        val nextUndoUsed = if (remainingUndos != null) state.undoUsedCount + 1 else state.undoUsedCount

        soundPlayer.playClear()
        applyBoardMutation(
            nextMarks = prev,
            nextHistory = remaining,
            incrementMoves = false,
            nextUndoUsedCount = nextUndoUsed,
        )
    }

    fun dismissUndoRefillSheet() {
        _showUndoRefillSheet.value = false
        if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
            startTimer()
        }
    }

    fun earnFreeUndosFromRefill() {
        _showUndoRefillSheet.value = false
        monetization.showRewardedAd(
            placement = RewardPlacement.EARN_UNDOS,
            onRewardEarned = {
                _gameState.update {
                    it.copy(bonusUndosGranted = it.bonusUndosGranted + UndoPolicy.REWARDED_UNDO_REFILL_AMOUNT)
                }
                persistActiveSession(immediate = false)
                _toastMessage.value = "+${UndoPolicy.REWARDED_UNDO_REFILL_AMOUNT} Undos added for this board!"
                if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
                    startTimer()
                }
            },
            onDismissed = {
                if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
                    startTimer()
                }
                _toastMessage.value = "Watch the full clip for +${UndoPolicy.REWARDED_UNDO_REFILL_AMOUNT} Undos, or tap any tile to cycle."
            },
        )
    }

    fun unlockUnlimitedUndosWithHint() {
        if (monetization.consumeHint()) {
            _showUndoRefillSheet.value = false
            _gameState.update { it.copy(unlimitedUndoForBoard = true) }
            persistActiveSession(immediate = false)
            _toastMessage.value = "Unlimited Undos unlocked for this board!"
            if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
                startTimer()
            }
        } else {
            _showUndoRefillSheet.value = false
            pendingRefillArchiveDate = null
            pendingUndoUnlockFromHint = true
            _showHintRefillSheet.value = true
        }
    }

    fun purchaseStrategistCrateFromUndoRefill() {
        monetization.launchStrategistCratePurchase()
        _showUndoRefillSheet.value = false
        if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
            startTimer()
        }
    }

    fun purchaseProFromUndoRefill() {
        monetization.launchProBundlePurchase()
        _showUndoRefillSheet.value = false
        if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
            startTimer()
        }
    }

    fun resetBoard() {
        val state = _gameState.value
        if (state.isLoading || state.isSolved) return
        if (state.manualMarks.all { it == CellMark.EMPTY }) return
        if (_tutorialStep.value == null && !state.canResetBoard) {
            _toastMessage.value = "Board reset already used (1/1) — tap tiles to clear."
            return
        }
        val emptyMarks = List(state.board.size * state.board.size) { CellMark.EMPTY }
        val nextHistory = state.undoStack + listOf(state.manualMarks)
        val nextResetUsed = if (_tutorialStep.value == null) state.resetUsedCount + 1 else state.resetUsedCount
        soundPlayer.playClear()
        applyBoardMutation(
            nextMarks = emptyMarks,
            nextHistory = nextHistory,
            incrementMoves = false,
            nextResetUsedCount = nextResetUsed,
        )
    }

    fun requestSmartHint() {
        val state = _gameState.value
        if (state.isLoading || state.isSolved || _tutorialStep.value != null) return

        // Block hint activation whenever any placed Crown currently violates rules
        val conflicts = ConflictDetector.findConflictingCells(
            state.board.size,
            state.board.regions,
            state.manualMarks,
        )
        if (conflicts.isNotEmpty()) {
            conflictJob?.cancel()
            _gameState.update { it.copy(visibleConflicts = conflicts, activeHint = null) }
            soundPlayer.playConflict()
            emitHaptic(HapticEvent.ConflictAlert)
            _toastMessage.value = "Resolve highlighted Crown conflicts before using a Hint."
            return
        }

        if (monetization.hintBalance.value <= 0) {
            pauseTimer()
            pendingRefillArchiveDate = null
            pendingUndoUnlockFromHint = false
            _showHintRefillSheet.value = true
            return
        }

        executeSmartHint()
    }

    fun dismissHintRefillSheet() {
        _showHintRefillSheet.value = false
        pendingRefillArchiveDate = null
        pendingUndoUnlockFromHint = false
        if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
            startTimer()
        }
    }

    fun purchaseWelcomeStarterFromRefill() {
        monetization.launchWelcomeStarterPurchase()
        completePostRefillAction()
    }

    fun purchasePocketHintsFromRefill() {
        monetization.launchPocketHintsPurchase()
        completePostRefillAction()
    }

    fun purchaseStrategistCrateFromRefill() {
        monetization.launchStrategistCratePurchase()
        completePostRefillAction()
    }

    fun purchaseProFromRefill() {
        monetization.launchProBundlePurchase()
        completePostRefillAction()
    }

    fun earnFreeHintFromRefill() {
        _showHintRefillSheet.value = false
        val targetArchiveDate = pendingRefillArchiveDate
        val targetUndoUnlock = pendingUndoUnlockFromHint
        pendingRefillArchiveDate = null
        pendingUndoUnlockFromHint = false
        monetization.showRewardedAd(
            placement = RewardPlacement.EARN_HINT,
            onRewardEarned = {
                pendingRefillArchiveDate = targetArchiveDate
                pendingUndoUnlockFromHint = targetUndoUnlock
                completePostRefillAction()
            },
            onDismissed = {
                if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
                    startTimer()
                }
                _toastMessage.value = "Out of hints. Watch the full clip or grab a refill pack anytime."
            },
        )
    }

    private fun completePostRefillAction() {
        _showHintRefillSheet.value = false
        val archiveDate = pendingRefillArchiveDate
        val unlockUndo = pendingUndoUnlockFromHint
        pendingRefillArchiveDate = null
        pendingUndoUnlockFromHint = false

        if (archiveDate != null) {
            if (monetization.isArchivePassUnlocked.value || monetization.consumeHint()) {
                val updated = _progress.value.copy(
                    unlockedArchiveDates = _progress.value.unlockedArchiveDates + archiveDate,
                )
                _progress.value = updated
                saveProgressImmediate(updated)
                launchDailyBoard(archiveDate)
            }
            return
        }

        if (unlockUndo) {
            if (monetization.hasUnlimitedUndos.value) {
                _toastMessage.value = "Unlimited Undos are active!"
            } else if (monetization.consumeHint()) {
                _gameState.update { it.copy(unlimitedUndoForBoard = true) }
                persistActiveSession(immediate = false)
                _toastMessage.value = "Unlimited Undos unlocked for this board!"
            }
            if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
                startTimer()
            }
            return
        }

        if (_screen.value == AppScreen.Game && !_gameState.value.isSolved && !_gameState.value.isLoading) {
            startTimer()
            executeSmartHint()
        }
    }

    private fun executeSmartHint() {
        val state = _gameState.value
        val hint = SmartHintEngine.computeNextHint(state.board, state.manualMarks) ?: return
        val targetIdx = hint.row * state.board.size + hint.col

        if (state.activeHint == hint && hint.clearCellIndices.isEmpty() && hint.batchEliminateIndices.isEmpty()) {
            _toastMessage.value = "Tap the highlighted square to continue."
            return
        }
        if (hint.applyTargetMark &&
            state.manualMarks[targetIdx] == hint.targetMark &&
            hint.clearCellIndices.isEmpty() &&
            hint.batchEliminateIndices.isEmpty()
        ) {
            return
        }
        if (!monetization.consumeHint()) return

        val nextMarks = state.manualMarks.toMutableList().apply {
            for (clearIdx in hint.clearCellIndices) {
                if (clearIdx in indices) set(clearIdx, CellMark.EMPTY)
            }
            for (elimIdx in hint.batchEliminateIndices) {
                if (elimIdx in indices) set(elimIdx, CellMark.USER_X)
            }
            if (hint.applyTargetMark && targetIdx in indices) {
                set(targetIdx, hint.targetMark)
            }
        }
        val nextHistory = state.undoStack + listOf(state.manualMarks)

        soundPlayer.playHint()
        emitHaptic(HapticEvent.CrownPlaced)
        applyBoardMutation(
            nextMarks = nextMarks,
            nextHistory = nextHistory,
            incrementMoves = true,
            activeHint = hint,
            nextHintsUsedCount = state.hintsUsedCount + 1,
        )
    }

    fun dismissHintBanner() {
        _gameState.update { it.copy(activeHint = null) }
    }

    fun updateSmartAssist(enabled: Boolean) {
        val updatedSettings = _progress.value.settings.copy(smartAssistEnabled = enabled)
        val updated = _progress.value.copy(settings = updatedSettings)
        _progress.value = updated
        saveProgressImmediate(updated)

        val state = _gameState.value
        val autoX = if (enabled) {
            ConflictDetector.computeAutoXIndices(state.board.size, state.board.regions, state.manualMarks)
        } else {
            emptySet()
        }
        _gameState.update { it.copy(autoXIndices = autoX) }
    }

    fun updateSoundEnabled(enabled: Boolean) {
        soundPlayer.enabled = enabled
        val updatedSettings = _progress.value.settings.copy(soundEnabled = enabled)
        val updated = _progress.value.copy(settings = updatedSettings)
        _progress.value = updated
        saveProgressImmediate(updated)
    }

    fun updateHapticsEnabled(enabled: Boolean) {
        val updatedSettings = _progress.value.settings.copy(hapticsEnabled = enabled)
        val updated = _progress.value.copy(settings = updatedSettings)
        _progress.value = updated
        saveProgressImmediate(updated)
    }

    fun updateThemeMode(mode: AppThemeMode) {
        val updatedSettings = _progress.value.settings.copy(themeMode = mode)
        val updated = _progress.value.copy(settings = updatedSettings)
        _progress.value = updated
        saveProgressImmediate(updated)
    }

    fun earnFreeHintFromShop() {
        monetization.showRewardedAd(
            placement = RewardPlacement.EARN_HINT,
            onRewardEarned = {
                _toastMessage.value = "+1 Smart Hint added to your balance!"
            },
            onDismissed = {},
        )
    }

    fun onVictoryContinue(playNext: Boolean) {
        val summary = _victorySummary.value ?: return
        _victorySummary.value = null

        if (_tutorialStep.value != null || summary.board.id == SeededPuzzles.tutorialBoard.id) {
            _tutorialStep.value = null
            val firstWarmup = SeededPuzzles.curatedByDifficulty(DifficultyTier.WARMUP).firstOrNull()
            if (playNext && firstWarmup != null) {
                startCuratedPuzzle(firstWarmup)
            } else {
                _screen.value = AppScreen.Home
            }
            return
        }

        val proceed = {
            if (!playNext) {
                _screen.value = AppScreen.Home
            } else if (summary.board.isDaily) {
                _screen.value = AppScreen.DailyCalendar
            } else {
                val tier = summary.board.difficulty
                val prog = _progress.value
                val isPro = monetization.isProUnlocked.value
                val curated = SeededPuzzles.curatedByDifficulty(tier)
                val currentIdx = curated.indexOfFirst { it.id == summary.board.id }
                val nextCurated = if (currentIdx >= 0 && currentIdx + 1 < curated.size) curated[currentIdx + 1] else null
                when {
                    nextCurated != null && prog.isCuratedLevelUnlocked(nextCurated.id, tier, isPro) ->
                        startCuratedPuzzle(nextCurated)
                    prog.isProceduralUnlocked(tier, isPro) ->
                        startProceduralPuzzle(tier)
                    else ->
                        _screen.value = AppScreen.Campaign(tier)
                }
            }
        }

        if (!summary.board.isDaily) {
            monetization.showInterstitialIfEligible(
                completedLevelCount = _progress.value.completedCampaignCount,
                onFinished = proceed,
            )
        } else {
            proceed()
        }
    }

    private fun loadBoardIntoState(
        board: PuzzleBoard,
        marks: List<CellMark>,
        history: List<List<CellMark>>,
        elapsedSeconds: Int,
        movesCount: Int,
        hintsUsedCount: Int = 0,
        undoUsedCount: Int = 0,
        bonusUndosGranted: Int = 0,
        unlimitedUndoForBoard: Boolean = false,
        resetUsedCount: Int = 0,
    ) {
        conflictJob?.cancel()
        monetization.refreshTimeLimitedPerks()
        val autoX = if (_progress.value.settings.smartAssistEnabled) {
            ConflictDetector.computeAutoXIndices(board.size, board.regions, marks)
        } else {
            emptySet()
        }
        val conflicts = ConflictDetector.findConflictingCells(board.size, board.regions, marks)

        _gameState.value = GameUiState(
            board = board,
            manualMarks = marks,
            autoXIndices = autoX,
            visibleConflicts = conflicts,
            undoStack = history,
            elapsedSeconds = elapsedSeconds,
            movesCount = movesCount,
            hintsUsedCount = hintsUsedCount,
            undoUsedCount = undoUsedCount,
            bonusUndosGranted = bonusUndosGranted,
            unlimitedUndoForBoard = unlimitedUndoForBoard,
            resetUsedCount = resetUsedCount,
            isLoading = false,
            activeHint = null,
            isSolved = false,
        )
        startTimer()
        val hasProgress = movesCount > 0 || undoUsedCount > 0 || resetUsedCount > 0 || marks.any { it != CellMark.EMPTY }
        if (_tutorialStep.value == null && hasProgress) {
            persistActiveSession(immediate = false)
        }
    }

    private fun applyBoardMutation(
        nextMarks: List<CellMark>,
        nextHistory: List<List<CellMark>>,
        incrementMoves: Boolean,
        activeHint: HintResult? = null,
        nextHintsUsedCount: Int = _gameState.value.hintsUsedCount,
        nextUndoUsedCount: Int = _gameState.value.undoUsedCount,
        nextResetUsedCount: Int = _gameState.value.resetUsedCount,
    ) {
        val current = _gameState.value
        val board = current.board

        val autoX = if (_progress.value.settings.smartAssistEnabled) {
            ConflictDetector.computeAutoXIndices(board.size, board.regions, nextMarks)
        } else {
            emptySet()
        }
        val rawConflicts = ConflictDetector.findConflictingCells(board.size, board.regions, nextMarks)
        val solved = ConflictDetector.isBoardSolved(board, nextMarks)
        val nextMoves = if (incrementMoves) current.movesCount + 1 else current.movesCount
        val hadVisibleConflicts = current.visibleConflicts.isNotEmpty()
        val immediateConflicts = when {
            rawConflicts.isEmpty() || solved -> emptySet()
            hadVisibleConflicts -> rawConflicts
            else -> emptySet()
        }

        _gameState.value = current.copy(
            manualMarks = nextMarks,
            autoXIndices = autoX,
            visibleConflicts = immediateConflicts,
            undoStack = nextHistory,
            movesCount = nextMoves,
            hintsUsedCount = nextHintsUsedCount,
            undoUsedCount = nextUndoUsedCount,
            resetUsedCount = nextResetUsedCount,
            activeHint = activeHint,
            isSolved = solved,
        )

        // 600ms grace delay when transitioning from clean board -> conflict; immediate updates when already active or resolved
        conflictJob?.cancel()
        if (rawConflicts.isNotEmpty() && !solved && !hadVisibleConflicts) {
            conflictJob = viewModelScope.launch {
                delay(600L)
                val latest = _gameState.value
                val verified = ConflictDetector.findConflictingCells(
                    latest.board.size,
                    latest.board.regions,
                    latest.manualMarks,
                )
                if (verified.isNotEmpty()) {
                    _gameState.update { it.copy(visibleConflicts = verified) }
                    soundPlayer.playConflict()
                    emitHaptic(HapticEvent.ConflictAlert)
                }
            }
        }

        if (_tutorialStep.value != null && !solved) {
            _tutorialStep.value = when {
                nextMarks.getOrNull(1) != CellMark.CROWN -> 0
                nextMarks.getOrNull(7) != CellMark.CROWN -> 1
                else -> 2
            }
        }

        if (solved) {
            handlePuzzleSolved(board, current.elapsedSeconds, nextMoves)
        } else if (_tutorialStep.value == null) {
            persistActiveSession(immediate = false)
        }
    }

    private fun handlePuzzleSolved(
        board: PuzzleBoard,
        elapsedSeconds: Int,
        movesCount: Int,
    ) {
        pauseTimer()
        conflictJob?.cancel()
        soundPlayer.playVictory()
        emitHaptic(HapticEvent.Victory)

        val current = _progress.value
        if (_tutorialStep.value != null || board.id == SeededPuzzles.tutorialBoard.id) {
            val updated = current.copy(tutorialCompleted = true)
            _progress.value = updated
            repository.saveProgress(updated)
            _victorySummary.value = VictorySummary(
                board = board,
                elapsedSeconds = elapsedSeconds,
                movesCount = movesCount,
                isNewPersonalBest = true,
                personalBestSeconds = elapsedSeconds,
                streakAfterSolve = updated.currentStreak,
            )
            return
        }

        val prevDiffBest = current.bestTimesByDifficulty[board.difficulty]
        val isNewDiffBest = prevDiffBest == null || elapsedSeconds < prevDiffBest
        val newDiffBest = if (prevDiffBest == null || elapsedSeconds < prevDiffBest) elapsedSeconds else prevDiffBest

        val updatedBestByDiff = current.bestTimesByDifficulty + (board.difficulty to newDiffBest)
        val prevLevelBest = current.bestTimesByLevelId[board.id]
        val newLevelBest = if (prevLevelBest == null || elapsedSeconds < prevLevelBest) elapsedSeconds else prevLevelBest
        val updatedBestByLevel = current.bestTimesByLevelId + (board.id to newLevelBest)

        val nextClean56 = if (board.size == 5 || board.size == 6) {
            current.cleanSolved56Ids + board.id
        } else {
            current.cleanSolved56Ids
        }
        val nextClean7 = if (board.size == 7) {
            current.cleanSolved7Ids + board.id
        } else {
            current.cleanSolved7Ids
        }

        val hintsUsed = _gameState.value.hintsUsedCount
        val parSeconds = board.difficulty.parSeconds
        val isCuratedCampaign = board.isCurated && !board.isDaily
        val starsEarned = if (isCuratedCampaign) {
            GameProgress.evaluateCuratedStars(
                tier = board.difficulty,
                elapsedSeconds = elapsedSeconds,
                hintsUsed = hintsUsed,
            )
        } else {
            0
        }
        val updatedStarsMap = if (isCuratedCampaign) {
            val prevStars = current.curatedStarsByLevelId[board.id] ?: 0
            current.curatedStarsByLevelId + (board.id to maxOf(prevStars, starsEarned))
        } else {
            current.curatedStarsByLevelId
        }

        val today = SimpleDate.today()
        val todayKey = today.toKey()
        val baseUpdated = if (board.isDaily && board.dailyDateKey != null) {
            val existingDaily = current.dailyCompletions[board.dailyDateKey]
            val bestDaily = if (existingDaily == null || elapsedSeconds < existingDaily) elapsedSeconds else existingDaily
            val nextDailyMap = current.dailyCompletions + (board.dailyDateKey to bestDaily)
            val nextLiveDailyDates = if (board.dailyDateKey == todayKey) {
                current.liveDailyDates + board.dailyDateKey
            } else {
                current.liveDailyDates
            }
            val streaks = repository.computeStreaks(
                liveDailyDates = nextLiveDailyDates,
                repairedDates = current.repairedStreakDates,
                today = today,
            )
            current.copy(
                dailyCompletions = nextDailyMap,
                liveDailyDates = nextLiveDailyDates,
                cleanSolved56Ids = nextClean56,
                cleanSolved7Ids = nextClean7,
                curatedStarsByLevelId = updatedStarsMap,
                bestTimesByDifficulty = updatedBestByDiff,
                bestTimesByLevelId = updatedBestByLevel,
                currentStreak = streaks.first,
                longestStreak = maxOf(current.longestStreak, streaks.second),
                activeSession = null,
            )
        } else {
            current.copy(
                solvedCampaignIds = current.solvedCampaignIds + board.id,
                cleanSolved56Ids = nextClean56,
                cleanSolved7Ids = nextClean7,
                curatedStarsByLevelId = updatedStarsMap,
                bestTimesByDifficulty = updatedBestByDiff,
                bestTimesByLevelId = updatedBestByLevel,
                completedCampaignCount = current.completedCampaignCount + 1,
                activeSession = null,
            )
        }
        val updated = baseUpdated.recordSolve(board.difficulty, elapsedSeconds)

        val isPro = monetization.isProUnlocked.value
        val nextTier = DifficultyTier.entries.firstOrNull { it.previousTier() == board.difficulty }
        val newlyUnlockedNextTier = nextTier != null &&
            !current.isTierUnlocked(nextTier, isPro) &&
            updated.isTierUnlocked(nextTier, isPro)
        val newlyUnlockedProcedural = !current.isProceduralUnlocked(board.difficulty, isPro) &&
            updated.isProceduralUnlocked(board.difficulty, isPro)

        val milestoneText = when {
            newlyUnlockedNextTier && newlyUnlockedProcedural ->
                "${nextTier.gridLabel} ${nextTier.title} & Endless ${board.difficulty.gridLabel} Unlocked!"
            newlyUnlockedNextTier ->
                "${nextTier.gridLabel} ${nextTier.title} Tier Unlocked!"
            newlyUnlockedProcedural ->
                "Endless ${board.difficulty.gridLabel} Unlocked!"
            isCuratedCampaign && !isPro && nextTier != null && !updated.isTierUnlocked(nextTier, false) -> {
                val req = updated.tierUnlockStatus(nextTier)
                if (req != null) {
                    "Unlock ${nextTier.title}: ${req.prevWins}/${req.requiredWins} boards • ${req.prevStars}/${req.requiredStars} ★"
                } else {
                    null
                }
            }
            else -> null
        }

        if (newlyUnlockedNextTier) {
            _toastMessage.value = "${nextTier.gridLabel} ${nextTier.title} tier unlocked!"
        } else if (newlyUnlockedProcedural) {
            _toastMessage.value = "Endless ${board.difficulty.gridLabel} unlocked!"
        }

        _progress.value = updated
        saveProgressImmediate(updated)

        val isLiveDailySolve = board.isDaily && board.dailyDateKey == todayKey
        val starHeadline = when {
            !isCuratedCampaign -> ""
            starsEarned == 3 -> "Solo Par Master • 0 Hints & Under Par"
            starsEarned == 2 && hintsUsed == 0 -> "Clean Solo Solve • Beat Par for ★★★"
            starsEarned == 2 -> "Par Pace Cleared • Replay solo for ★★★"
            else -> "Cleared • Beat Par or finish solo for ★★+"
        }
        _victorySummary.value = VictorySummary(
            board = board,
            elapsedSeconds = elapsedSeconds,
            movesCount = movesCount,
            isNewPersonalBest = isNewDiffBest,
            personalBestSeconds = newDiffBest,
            streakAfterSolve = updated.currentStreak,
            showDailyStreakBanner = isLiveDailySolve && updated.currentStreak > 0,
            starsEarned = starsEarned,
            starHeadline = starHeadline,
            hintsUsed = hintsUsed,
            parSeconds = parSeconds,
            unlockMilestoneText = milestoneText,
        )
    }

    private fun abandonActiveSessionIfAny() {
        val current = _progress.value
        val existing = current.activeSession ?: return
        if (existing.board.id == SeededPuzzles.tutorialBoard.id) return
        val hasPlayed = existing.movesCount > 0 || existing.manualMarks.any { it != CellMark.EMPTY }
        val updated = if (hasPlayed) {
            current.recordAbandonment(existing.board.difficulty).copy(activeSession = null)
        } else {
            current.copy(activeSession = null)
        }
        _progress.value = updated
        saveProgressImmediate(updated)
    }

    private fun persistActiveSession(immediate: Boolean = false) {
        val state = _gameState.value
        if (state.isLoading || state.isSolved || state.board.id == SeededPuzzles.tutorialBoard.id) return
        val hasPlayed = state.movesCount > 0 ||
            state.undoUsedCount > 0 ||
            state.resetUsedCount > 0 ||
            state.manualMarks.any { it != CellMark.EMPTY }
        if (!hasPlayed && _progress.value.activeSession == null) return
        val session = if (hasPlayed) {
            SavedSession(
                board = state.board,
                manualMarks = state.manualMarks,
                history = state.undoStack,
                elapsedSeconds = state.elapsedSeconds,
                movesCount = state.movesCount,
                hintsUsedCount = state.hintsUsedCount,
                undoUsedCount = state.undoUsedCount,
                bonusUndosGranted = state.bonusUndosGranted,
                unlimitedUndoForBoard = state.unlimitedUndoForBoard,
                resetUsedCount = state.resetUsedCount,
            )
        } else {
            null
        }
        val updated = _progress.value.copy(activeSession = session)
        _progress.value = updated
        if (immediate) {
            saveProgressImmediate(updated)
        } else {
            saveJob?.cancel()
            saveJob = viewModelScope.launch(Dispatchers.IO) {
                delay(250L)
                repository.saveProgress(updated)
            }
        }
    }

    private fun saveProgressImmediate(progress: GameProgress) {
        saveJob?.cancel()
        saveJob = null
        repository.saveProgress(progress)
    }

    private fun startTimer() {
        if (_showSplash.value) return
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _gameState.value
                if (!_showSplash.value && !state.isLoading && !state.isSolved && _screen.value == AppScreen.Game) {
                    _gameState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun emitHaptic(event: HapticEvent) {
        if (_progress.value.settings.hapticsEnabled) {
            _hapticEvents.tryEmit(event)
        }
    }

    override fun onCleared() {
        persistActiveSession(immediate = true)
        super.onCleared()
    }
}
