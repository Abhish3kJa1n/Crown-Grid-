package com.example.ui.components

import com.example.domain.engine.SeededPuzzles
import com.example.domain.model.DifficultyStats
import com.example.domain.model.DifficultyTier
import com.example.domain.model.GameProgress
import com.example.domain.model.PuzzleBoard
import com.example.ui.VictorySummary

enum class ShareCardFormat(
    val label: String,
    val subtitle: String,
    val widthPx: Int,
    val heightPx: Int,
) {
    FEED_4_5(
        label = "4:5 Feed",
        subtitle = "X, Threads, Reddit, Messages",
        widthPx = 1080,
        heightPx = 1350,
    ),
    STORY_9_16(
        label = "9:16 Story",
        subtitle = "Instagram Stories, TikTok, Snapchat",
        widthPx = 1080,
        heightPx = 1920,
    ),
}

data class PlayedTierSummary(
    val tier: DifficultyTier,
    val stats: DifficultyStats,
)

object StatsShareFormatter {

    fun playedTiers(progress: GameProgress): List<PlayedTierSummary> =
        DifficultyTier.entries.mapNotNull { tier ->
            val stats = progress.statsForTier(tier)
            if (stats.gamesPlayed > 0) PlayedTierSummary(tier, stats) else null
        }

    fun buildChallengeHook(progress: GameProgress): String {
        val bestSolvedTier = playedTiers(progress).lastOrNull { it.stats.wins > 0 }
        val avg = bestSolvedTier?.stats?.averageSolveSeconds
        return when {
            bestSolvedTier != null && avg != null ->
                "Think you can beat my ${formatDuration(avg)} avg on ${bestSolvedTier.tier.gridLabel}?"
            progress.bestWinStreak >= 2 ->
                "${progress.bestWinStreak} wins in a row — can you top that streak?"
            else ->
                "One Crown per row, column & region. Your move."
        }
    }

    fun buildMiniBoardEmojiMosaic(): String {
        val board = SeededPuzzles.tutorialBoard
        val regionBlocks = listOf("🟩", "🟦", "🟪", "🟨")
        return buildString {
            for (row in 0 until board.size) {
                val crownCol = board.solution[row]
                for (col in 0 until board.size) {
                    if (col == crownCol) {
                        append("👑")
                    } else {
                        val region = board.regions[row * board.size + col]
                        append(regionBlocks[region % regionBlocks.size])
                    }
                }
                if (row < board.size - 1) append('\n')
            }
        }
    }

    /**
     * Spoiler-free region grid mosaic for sharing Daily / Campaign victories without leaking Crown positions.
     */
    fun buildBoardEmojiMosaic(board: PuzzleBoard): String {
        val regionBlocks = listOf("🟩", "🟦", "🟪", "🟨", "🟧", "🟥", "🟫", "⬜")
        return buildString {
            for (row in 0 until board.size) {
                for (col in 0 until board.size) {
                    val region = board.regions[row * board.size + col]
                    append(regionBlocks[region % regionBlocks.size])
                }
                if (row < board.size - 1) append('\n')
            }
        }
    }

    fun buildSolveShareText(summary: VictorySummary): String {
        val timeText = formatDuration(summary.elapsedSeconds)
        val starTag = if (summary.starsEarned > 0) {
            " • ${"★".repeat(summary.starsEarned)}"
        } else {
            ""
        }
        val hintTag = if (summary.hintsUsed == 0) {
            " • Solo (0 Hints)"
        } else {
            " • ${summary.hintsUsed} Hint${if (summary.hintsUsed == 1) "" else "s"}"
        }
        return buildString {
            appendLine("👑 Crown Grid • ${summary.board.title} (${summary.board.difficulty.gridLabel})")
            appendLine("⏱ $timeText$starTag$hintTag")
            if (summary.showDailyStreakBanner && summary.streakAfterSolve > 0) {
                appendLine("🔥 ${summary.streakAfterSolve}-Day Daily Streak")
            }
            appendLine()
            appendLine(buildBoardEmojiMosaic(summary.board))
            appendLine()
            appendLine("Can you solve this ${summary.board.difficulty.gridLabel} board faster than $timeText?")
            append("#CrownGrid")
        }
    }

    fun buildShareSummaryText(progress: GameProgress): String {
        val tiers = playedTiers(progress)
        val winRateText = progress.overallWinRatePercent?.let { "$it%" } ?: "--"

        return buildString {
            appendLine("👑 Crown Grid Scorecard")
            appendLine(buildMiniBoardEmojiMosaic())
            appendLine()
            appendLine("$winRateText Win Rate • ${progress.totalGamesPlayed} Played")
            appendLine("🏆 Best Streak: ${progress.bestWinStreak}  |  🔥 Daily: ${progress.longestStreak}d")

            if (tiers.isNotEmpty()) {
                appendLine()
                tiers.forEach { (tier, stats) ->
                    val avg = stats.averageSolveSeconds?.let(::formatDuration) ?: "--"
                    val best = stats.bestTimeSeconds?.let(::formatDuration) ?: "--"
                    appendLine("• ${tier.gridLabel} ${tier.title}: ${stats.wins}W · Avg $avg · Best $best")
                }
            }

            appendLine()
            appendLine(buildChallengeHook(progress))
            append("Search \"Crown Grid\" on Android • #CrownGrid")
        }
    }

    fun buildImageCaptionText(progress: GameProgress): String {
        val winRateText = progress.overallWinRatePercent?.let { "$it%" } ?: "--"
        val boardWord = if (progress.totalGamesPlayed == 1) "board" else "boards"
        return "$winRateText Win Rate across ${progress.totalGamesPlayed} $boardWord on Crown Grid! ${buildChallengeHook(progress)} #CrownGrid"
    }
}
