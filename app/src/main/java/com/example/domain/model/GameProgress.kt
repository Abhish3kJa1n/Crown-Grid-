package com.example.domain.model

import com.example.data.SimpleDate
import com.example.domain.engine.PuzzleGenerator
import com.example.domain.engine.SeededPuzzles
import kotlin.math.roundToInt

enum class ResolvedTheme {
    NIGHT,
    DAY,
}

enum class AppThemeMode(val label: String) {
    SYSTEM("Auto"),
    NIGHT("Night"),
    DAY("Day");

    fun resolve(isSystemDark: Boolean): ResolvedTheme = when (this) {
        SYSTEM -> if (isSystemDark) ResolvedTheme.NIGHT else ResolvedTheme.DAY
        NIGHT -> ResolvedTheme.NIGHT
        DAY -> ResolvedTheme.DAY
    }

    companion object {
        fun fromName(name: String): AppThemeMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SYSTEM
    }
}

data class GameSettings(
    val smartAssistEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
)

data class SavedSession(
    val board: PuzzleBoard,
    val manualMarks: List<CellMark>,
    val history: List<List<CellMark>>,
    val elapsedSeconds: Int,
    val movesCount: Int,
    val hintsUsedCount: Int = 0,
    val undoUsedCount: Int = 0,
    val bonusUndosGranted: Int = 0,
    val unlimitedUndoForBoard: Boolean = false,
    val resetUsedCount: Int = 0,
)

data class DifficultyStats(
    val wins: Int = 0,
    val abandoned: Int = 0,
    val totalSolveSeconds: Long = 0L,
    val bestTimeSeconds: Int? = null,
) {
    val gamesPlayed: Int
        get() = wins + abandoned

    val winRateRatio: Float?
        get() = if (gamesPlayed == 0) null else wins.toFloat() / gamesPlayed.toFloat()

    val winRatePercent: Int?
        get() = if (gamesPlayed == 0) null else ((wins * 100.0) / gamesPlayed).roundToInt()

    val averageSolveSeconds: Int?
        get() = if (wins == 0) null else (totalSolveSeconds.toDouble() / wins).roundToInt()
}

data class TierUnlockRequirementStatus(
    val prevTier: DifficultyTier,
    val prevWins: Int,
    val requiredWins: Int,
    val prevStars: Int,
    val requiredStars: Int,
) {
    val isSatisfied: Boolean
        get() = prevWins >= requiredWins && prevStars >= requiredStars
}

data class GameProgress(
    val tutorialCompleted: Boolean = false,
    val settings: GameSettings = GameSettings(),
    val solvedCampaignIds: Set<String> = emptySet(),
    val cleanSolved56Ids: Set<String> = emptySet(),
    val cleanSolved7Ids: Set<String> = emptySet(),
    val curatedStarsByLevelId: Map<String, Int> = emptyMap(),
    val bestTimesByDifficulty: Map<DifficultyTier, Int> = emptyMap(),
    val bestTimesByLevelId: Map<String, Int> = emptyMap(),
    val completedCampaignCount: Int = 0,
    val dailyCompletions: Map<String, Int> = emptyMap(),
    val liveDailyDates: Set<String> = emptySet(),
    val unlockedArchiveDates: Set<String> = emptySet(),
    val repairedStreakDates: Set<String> = emptySet(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val difficultyStats: Map<DifficultyTier, DifficultyStats> = emptyMap(),
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val activeSession: SavedSession? = null,
) {
    val totalWins: Int
        get() = DifficultyTier.entries.sumOf { statsForTier(it).wins }

    val totalAbandoned: Int
        get() = DifficultyTier.entries.sumOf { statsForTier(it).abandoned }

    val totalGamesPlayed: Int
        get() = totalWins + totalAbandoned

    val overallWinRateRatio: Float?
        get() = if (totalGamesPlayed == 0) null else totalWins.toFloat() / totalGamesPlayed.toFloat()

    val overallWinRatePercent: Int?
        get() = if (totalGamesPlayed == 0) null else ((totalWins * 100.0) / totalGamesPlayed).roundToInt()

    val overallAverageSeconds: Int?
        get() {
            val wins = totalWins
            if (wins == 0) return null
            val totalSeconds = DifficultyTier.entries.sumOf { statsForTier(it).totalSolveSeconds }
            return (totalSeconds.toDouble() / wins).roundToInt()
        }

    fun statsForTier(tier: DifficultyTier): DifficultyStats = difficultyStats[tier] ?: DifficultyStats()

    fun starsForLevel(boardId: String): Int = curatedStarsByLevelId[boardId] ?: 0

    fun curatedSolvedCountForTier(tier: DifficultyTier): Int =
        SeededPuzzles.curatedByDifficulty(tier).count { solvedCampaignIds.contains(it.id) }

    fun curatedStarsForTier(tier: DifficultyTier): Int =
        SeededPuzzles.curatedByDifficulty(tier).sumOf { curatedStarsByLevelId[it.id] ?: 0 }

    fun maxStarsForTier(tier: DifficultyTier): Int =
        SeededPuzzles.curatedByDifficulty(tier).size * 3

    fun totalCuratedStarsEarned(): Int =
        DifficultyTier.entries.sumOf { curatedStarsForTier(it) }

    fun tierUnlockStatus(tier: DifficultyTier): TierUnlockRequirementStatus? {
        val prev = tier.previousTier() ?: return null
        val prevCurated = SeededPuzzles.curatedByDifficulty(prev)
        val solvedCount = prevCurated.count { solvedCampaignIds.contains(it.id) }
        val requiredWins = minOf(tier.requiredPrevWins, prevCurated.size)
        val starsEarned = curatedStarsForTier(prev)
        return TierUnlockRequirementStatus(
            prevTier = prev,
            prevWins = solvedCount,
            requiredWins = requiredWins,
            prevStars = starsEarned,
            requiredStars = tier.requiredPrevStars,
        )
    }

    fun isTierUnlocked(tier: DifficultyTier, isProUnlocked: Boolean = false): Boolean {
        if (isProUnlocked || tier == DifficultyTier.WARMUP) return true
        return tierUnlockStatus(tier)?.isSatisfied == true
    }

    fun isCuratedLevelUnlocked(
        boardId: String,
        tier: DifficultyTier,
        isProUnlocked: Boolean = false,
    ): Boolean {
        if (!isTierUnlocked(tier, isProUnlocked)) return false
        if (isProUnlocked || solvedCampaignIds.contains(boardId)) return true
        val curated = SeededPuzzles.curatedByDifficulty(tier)
        val idx = curated.indexOfFirst { it.id == boardId }
        if (idx < 0) return false
        var priorUnsolved = 0
        for (i in 0 until idx) {
            if (!solvedCampaignIds.contains(curated[i].id)) {
                priorUnsolved++
                if (priorUnsolved >= MAX_OPEN_UNSOLVED_CURATED_AHEAD) return false
            }
        }
        return true
    }

    fun requiredEndlessStarsForTier(tier: DifficultyTier): Int =
        minOf(tier.requiredStarsForEndless, maxStarsForTier(tier))

    fun isProceduralUnlocked(tier: DifficultyTier, isProUnlocked: Boolean = false): Boolean {
        if (!isTierUnlocked(tier, isProUnlocked)) return false
        if (isProUnlocked) return true
        val required = requiredEndlessStarsForTier(tier)
        return required > 0 && curatedStarsForTier(tier) >= required
    }

    fun recordSolve(tier: DifficultyTier, elapsedSeconds: Int): GameProgress {
        val safeElapsed = elapsedSeconds.coerceAtLeast(0)
        val prev = statsForTier(tier)
        val nextBest = prev.bestTimeSeconds?.let { minOf(it, safeElapsed) } ?: safeElapsed
        val updatedTier = prev.copy(
            wins = prev.wins + 1,
            totalSolveSeconds = prev.totalSolveSeconds + safeElapsed,
            bestTimeSeconds = nextBest,
        )
        val nextWinStreak = currentWinStreak + 1
        return copy(
            difficultyStats = difficultyStats + (tier to updatedTier),
            currentWinStreak = nextWinStreak,
            bestWinStreak = maxOf(bestWinStreak, nextWinStreak),
        )
    }

    fun canRepairYesterday(today: SimpleDate = SimpleDate.today()): Boolean {
        val yesterdayKey = today.plusDays(-1).toKey()
        if (liveDailyDates.contains(yesterdayKey) || repairedStreakDates.contains(yesterdayKey)) {
            return false
        }
        val dayBeforeKey = today.plusDays(-2).toKey()
        return liveDailyDates.contains(dayBeforeKey) || repairedStreakDates.contains(dayBeforeKey)
    }

    fun yesterdayPotentialStreak(today: SimpleDate = SimpleDate.today()): Int {
        if (!canRepairYesterday(today)) return 0
        val active = liveDailyDates + repairedStreakDates
        var cursor = today.plusDays(-2)
        var count = 0
        while (active.contains(cursor.toKey())) {
            count++
            cursor = cursor.plusDays(-1)
        }
        return count
    }

    /**
     * Returns chronological missed date keys between the user's most recent active streak day (< [today])
     * and yesterday when [availableShields] is sufficient to bridge the entire gap without waste.
     */
    fun findAutoShieldGapDates(
        today: SimpleDate = SimpleDate.today(),
        availableShields: Int,
        maxUnlimitedGapDays: Int = 30,
    ): List<String> {
        if (availableShields <= 0) return emptyList()
        val active = liveDailyDates + repairedStreakDates
        val lastActive = active
            .mapNotNull { SimpleDate.parse(it) }
            .filter { it < today }
            .maxOrNull() ?: return emptyList()

        val yesterday = today.plusDays(-1)
        if (lastActive >= yesterday) return emptyList()

        val gapDates = mutableListOf<String>()
        var cursor = lastActive.plusDays(1)
        val hardCap = if (availableShields == Int.MAX_VALUE) maxUnlimitedGapDays else availableShields
        while (cursor <= yesterday) {
            gapDates += cursor.toKey()
            if (gapDates.size > hardCap) return emptyList()
            cursor = cursor.plusDays(1)
        }
        return gapDates
    }

    fun recordAbandonment(tier: DifficultyTier): GameProgress {
        val prev = statsForTier(tier)
        val updatedTier = prev.copy(abandoned = prev.abandoned + 1)
        return copy(
            difficultyStats = difficultyStats + (tier to updatedTier),
            currentWinStreak = 0,
        )
    }

    companion object {
        const val MAX_OPEN_UNSOLVED_CURATED_AHEAD = 2

        fun evaluateCuratedStars(
            tier: DifficultyTier,
            elapsedSeconds: Int,
            hintsUsed: Int,
        ): Int = when {
            hintsUsed <= 0 && elapsedSeconds <= tier.parSeconds -> 3
            hintsUsed <= 0 || elapsedSeconds <= tier.parSeconds -> 2
            else -> 1
        }
    }
}
