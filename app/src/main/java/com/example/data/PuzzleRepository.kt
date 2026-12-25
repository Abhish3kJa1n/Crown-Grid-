package com.example.data

import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.domain.engine.PuzzleGenerator
import com.example.domain.model.AppThemeMode
import com.example.domain.model.CellMark
import com.example.domain.model.DifficultyStats
import com.example.domain.model.DifficultyTier
import com.example.domain.model.GameProgress
import com.example.domain.model.GameSettings
import com.example.domain.model.PuzzleBoard
import com.example.domain.model.SavedSession
import org.json.JSONArray
import org.json.JSONObject

class PuzzleRepository(
    private val prefs: SharedPreferences,
) {
    fun loadProgress(): GameProgress {
        val raw = prefs.getString(KEY_PROGRESS_JSON, null) ?: return GameProgress()
        return runCatching {
            val json = JSONObject(raw)

            val settingsObj = json.optJSONObject("settings")
            val settings = if (settingsObj != null) {
                GameSettings(
                    smartAssistEnabled = settingsObj.optBoolean("smartAssistEnabled", true),
                    soundEnabled = settingsObj.optBoolean("soundEnabled", true),
                    hapticsEnabled = settingsObj.optBoolean("hapticsEnabled", true),
                    themeMode = AppThemeMode.fromName(
                        settingsObj.optString("themeMode", AppThemeMode.SYSTEM.name),
                    ),
                )
            } else {
                GameSettings()
            }

            val solvedIds = jsonArrayToStringSet(json.optJSONArray("solvedCampaignIds"))
            val clean56Ids = jsonArrayToStringSet(json.optJSONArray("cleanSolved56Ids"))
            val clean7Ids = jsonArrayToStringSet(json.optJSONArray("cleanSolved7Ids"))
            val unlockedArchives = jsonArrayToStringSet(json.optJSONArray("unlockedArchiveDates"))
            val repairedDates = jsonArrayToStringSet(json.optJSONArray("repairedStreakDates"))

            val bestByDiff = mutableMapOf<DifficultyTier, Int>()
            json.optJSONObject("bestTimesByDifficulty")?.let { obj ->
                for (key in obj.keys()) {
                    bestByDiff[DifficultyTier.fromName(key)] = obj.optInt(key)
                }
            }

            val bestByLevel = mutableMapOf<String, Int>()
            json.optJSONObject("bestTimesByLevelId")?.let { obj ->
                for (key in obj.keys()) {
                    bestByLevel[key] = obj.optInt(key)
                }
            }

            val curatedStars = mutableMapOf<String, Int>()
            if (json.has("curatedStarsByLevelId")) {
                json.optJSONObject("curatedStarsByLevelId")?.let { obj ->
                    for (key in obj.keys()) {
                        val stars = obj.optInt(key, 0).coerceIn(1, 3)
                        if (stars > 0) curatedStars[key] = stars
                    }
                }
            } else {
                // Grandfather legacy curated solves so loyal players retain honest star standing
                curatedStars.putAll(
                    backfillLegacyCuratedStars(
                        solvedCampaignIds = solvedIds,
                        bestTimesByLevelId = bestByLevel,
                    ),
                )
            }

            val dailyCompletions = mutableMapOf<String, Int>()
            json.optJSONObject("dailyCompletions")?.let { obj ->
                for (key in obj.keys()) {
                    dailyCompletions[key] = obj.optInt(key)
                }
            }
            val liveDailyDates = if (json.has("liveDailyDates")) {
                jsonArrayToStringSet(json.optJSONArray("liveDailyDates"))
            } else {
                // Grandfather legacy installs that stored only dailyCompletions
                dailyCompletions.keys.toSet()
            }

            val hasExplicitStats = json.has("difficultyStats")
            val parsedDifficultyStats = mutableMapOf<DifficultyTier, DifficultyStats>()
            json.optJSONObject("difficultyStats")?.let { obj ->
                for (key in obj.keys()) {
                    val tier = DifficultyTier.fromName(key)
                    val sObj = obj.optJSONObject(key) ?: continue
                    parsedDifficultyStats[tier] = DifficultyStats(
                        wins = sObj.optInt("wins", 0).coerceAtLeast(0),
                        abandoned = sObj.optInt("abandoned", 0).coerceAtLeast(0),
                        totalSolveSeconds = sObj.optLong("totalSolveSeconds", 0L).coerceAtLeast(0L),
                        bestTimeSeconds = if (sObj.has("bestTimeSeconds")) sObj.optInt("bestTimeSeconds") else null,
                    )
                }
            }

            val resolvedDifficultyStats = if (hasExplicitStats) {
                parsedDifficultyStats
            } else {
                backfillLegacyDifficultyStats(
                    bestTimesByLevelId = bestByLevel,
                    dailyCompletions = dailyCompletions,
                    bestTimesByDifficulty = bestByDiff,
                )
            }
            val legacyMigratedWins = resolvedDifficultyStats.values.sumOf { it.wins }
            val currentWinStreak = if (json.has("currentWinStreak")) {
                json.optInt("currentWinStreak", 0).coerceAtLeast(0)
            } else {
                legacyMigratedWins
            }
            val bestWinStreak = if (json.has("bestWinStreak")) {
                maxOf(json.optInt("bestWinStreak", 0).coerceAtLeast(0), currentWinStreak)
            } else {
                legacyMigratedWins
            }

            val activeSession = json.optJSONObject("activeSession")?.let { parseSession(it) }
            val streaks = computeStreaks(liveDailyDates, repairedDates, SimpleDate.today())

            GameProgress(
                tutorialCompleted = json.optBoolean("tutorialCompleted", false),
                settings = settings,
                solvedCampaignIds = solvedIds,
                cleanSolved56Ids = clean56Ids,
                cleanSolved7Ids = clean7Ids,
                curatedStarsByLevelId = curatedStars,
                bestTimesByDifficulty = bestByDiff,
                bestTimesByLevelId = bestByLevel,
                completedCampaignCount = json.optInt("completedCampaignCount", 0),
                dailyCompletions = dailyCompletions,
                liveDailyDates = liveDailyDates,
                unlockedArchiveDates = unlockedArchives,
                repairedStreakDates = repairedDates,
                currentStreak = streaks.first,
                longestStreak = maxOf(json.optInt("longestStreak", 0), streaks.second),
                difficultyStats = resolvedDifficultyStats,
                currentWinStreak = currentWinStreak,
                bestWinStreak = bestWinStreak,
                activeSession = activeSession,
            )
        }.getOrElse { GameProgress() }
    }

    fun saveProgress(progress: GameProgress) {
        val streaks = computeStreaks(
            liveDailyDates = progress.liveDailyDates,
            repairedDates = progress.repairedStreakDates,
            today = SimpleDate.today(),
        )
        val json = JSONObject().apply {
            put("tutorialCompleted", progress.tutorialCompleted)
            put("completedCampaignCount", progress.completedCampaignCount)
            put("longestStreak", maxOf(progress.longestStreak, streaks.second))
            put("currentWinStreak", progress.currentWinStreak)
            put("bestWinStreak", maxOf(progress.bestWinStreak, progress.currentWinStreak))

            put("settings", JSONObject().apply {
                put("smartAssistEnabled", progress.settings.smartAssistEnabled)
                put("soundEnabled", progress.settings.soundEnabled)
                put("hapticsEnabled", progress.settings.hapticsEnabled)
                put("themeMode", progress.settings.themeMode.name)
            })

            put("solvedCampaignIds", JSONArray(progress.solvedCampaignIds.toList()))
            put("cleanSolved56Ids", JSONArray(progress.cleanSolved56Ids.toList()))
            put("cleanSolved7Ids", JSONArray(progress.cleanSolved7Ids.toList()))
            put("liveDailyDates", JSONArray(progress.liveDailyDates.toList()))
            put("unlockedArchiveDates", JSONArray(progress.unlockedArchiveDates.toList()))
            put("repairedStreakDates", JSONArray(progress.repairedStreakDates.toList()))

            put("curatedStarsByLevelId", JSONObject().apply {
                progress.curatedStarsByLevelId.forEach { (id, stars) -> put(id, stars.coerceIn(1, 3)) }
            })
            put("bestTimesByDifficulty", JSONObject().apply {
                progress.bestTimesByDifficulty.forEach { (tier, sec) -> put(tier.name, sec) }
            })
            put("bestTimesByLevelId", JSONObject().apply {
                progress.bestTimesByLevelId.forEach { (id, sec) -> put(id, sec) }
            })
            put("dailyCompletions", JSONObject().apply {
                progress.dailyCompletions.forEach { (date, sec) -> put(date, sec) }
            })
            put("difficultyStats", JSONObject().apply {
                progress.difficultyStats.forEach { (tier, stats) ->
                    put(tier.name, JSONObject().apply {
                        put("wins", stats.wins)
                        put("abandoned", stats.abandoned)
                        put("totalSolveSeconds", stats.totalSolveSeconds)
                        if (stats.bestTimeSeconds != null) {
                            put("bestTimeSeconds", stats.bestTimeSeconds)
                        }
                    })
                }
            })

            if (progress.activeSession != null) {
                put("activeSession", serializeSession(progress.activeSession))
            }
        }
        prefs.edit { putString(KEY_PROGRESS_JSON, json.toString()) }
    }

    fun computeStreaks(
        liveDailyDates: Set<String>,
        repairedDates: Set<String>,
        today: SimpleDate,
    ): Pair<Int, Int> {
        val activeKeys = liveDailyDates + repairedDates
        if (activeKeys.isEmpty()) return 0 to 0

        // Current streak: count backwards from today (or yesterday if today isn't done yet)
        val todayKey = today.toKey()
        val yesterday = today.plusDays(-1)
        var cursor = when {
            activeKeys.contains(todayKey) -> today
            activeKeys.contains(yesterday.toKey()) -> yesterday
            else -> null
        }
        var currentStreak = 0
        while (cursor != null && activeKeys.contains(cursor.toKey())) {
            currentStreak++
            cursor = cursor.plusDays(-1)
        }

        // Longest streak across all recorded dates
        val parsed = activeKeys.mapNotNull { SimpleDate.parse(it) }.sorted()
        var longest = 0
        var run = 0
        var prev: SimpleDate? = null
        for (d in parsed) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > longest) longest = run
            prev = d
        }
        return currentStreak to maxOf(longest, currentStreak)
    }

    private fun serializeSession(session: SavedSession): JSONObject {
        val boardObj = JSONObject().apply {
            put("id", session.board.id)
            put("size", session.board.size)
            put("difficulty", session.board.difficulty.name)
            put("regions", JSONArray(session.board.regions))
            put("solution", JSONArray(session.board.solution))
            put("title", session.board.title)
            put("isDaily", session.board.isDaily)
            if (session.board.dailyDateKey != null) {
                put("dailyDateKey", session.board.dailyDateKey)
            }
            put("isCurated", session.board.isCurated)
        }

        val marksArr = JSONArray(session.manualMarks.map { it.ordinal })
        val historyArr = JSONArray().apply {
            session.history.forEach { snapshot ->
                put(JSONArray(snapshot.map { it.ordinal }))
            }
        }

        return JSONObject().apply {
            put("board", boardObj)
            put("manualMarks", marksArr)
            put("history", historyArr)
            put("elapsedSeconds", session.elapsedSeconds)
            put("movesCount", session.movesCount)
            put("hintsUsedCount", session.hintsUsedCount)
            put("undoUsedCount", session.undoUsedCount)
            put("bonusUndosGranted", session.bonusUndosGranted)
            put("unlimitedUndoForBoard", session.unlimitedUndoForBoard)
            put("resetUsedCount", session.resetUsedCount)
        }
    }

    private fun parseSession(obj: JSONObject): SavedSession? {
        val b = obj.optJSONObject("board") ?: return null
        val size = b.optInt("size", 0)
        if (size !in 4..8) return null
        val regArr = b.optJSONArray("regions") ?: return null
        val solArr = b.optJSONArray("solution") ?: return null
        if (regArr.length() != size * size || solArr.length() != size) return null

        val regions = List(regArr.length()) { regArr.optInt(it) }
        val solution = List(solArr.length()) { solArr.optInt(it) }
        val board = PuzzleBoard(
            id = b.optString("id"),
            size = size,
            difficulty = DifficultyTier.fromName(b.optString("difficulty")),
            regions = regions,
            solution = solution,
            title = b.optString("title"),
            isDaily = b.optBoolean("isDaily", false),
            dailyDateKey = if (b.has("dailyDateKey") && !b.isNull("dailyDateKey")) {
                b.optString("dailyDateKey").takeIf { it.isNotEmpty() }
            } else {
                null
            },
            isCurated = b.optBoolean("isCurated", false),
        )

        val marksArr = obj.optJSONArray("manualMarks") ?: return null
        if (marksArr.length() != size * size) return null
        val marks = List(marksArr.length()) {
            CellMark.entries.getOrElse(marksArr.optInt(it, 0)) { CellMark.EMPTY }
        }

        val histArr = obj.optJSONArray("history")
        val history = mutableListOf<List<CellMark>>()
        if (histArr != null) {
            for (i in 0 until histArr.length()) {
                val snapArr = histArr.optJSONArray(i) ?: continue
                if (snapArr.length() == size * size) {
                    history.add(
                        List(snapArr.length()) {
                            CellMark.entries.getOrElse(snapArr.optInt(it, 0)) { CellMark.EMPTY }
                        }
                    )
                }
            }
        }

        return SavedSession(
            board = board,
            manualMarks = marks,
            history = history,
            elapsedSeconds = obj.optInt("elapsedSeconds", 0),
            movesCount = obj.optInt("movesCount", 0),
            hintsUsedCount = obj.optInt("hintsUsedCount", 0).coerceAtLeast(0),
            undoUsedCount = obj.optInt("undoUsedCount", 0).coerceAtLeast(0),
            bonusUndosGranted = obj.optInt("bonusUndosGranted", 0).coerceAtLeast(0),
            unlimitedUndoForBoard = obj.optBoolean("unlimitedUndoForBoard", false),
            resetUsedCount = obj.optInt("resetUsedCount", 0).coerceAtLeast(0),
        )
    }

    private fun jsonArrayToStringSet(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        val set = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            arr.optString(i)?.takeIf { it.isNotEmpty() }?.let { set.add(it) }
        }
        return set
    }

    companion object {
        private const val KEY_PROGRESS_JSON = "crown_grid_progress_v1"

        fun inferDifficultyFromBoardId(boardId: String): DifficultyTier? = when {
            boardId.startsWith("curated_5_") || boardId.startsWith("proc_warmup_") -> DifficultyTier.WARMUP
            boardId.startsWith("curated_6_") || boardId.startsWith("proc_standard_") -> DifficultyTier.STANDARD
            boardId.startsWith("curated_7_") || boardId.startsWith("proc_master_") -> DifficultyTier.MASTER
            boardId.startsWith("curated_8_") ||
                boardId.startsWith("template_8_") ||
                boardId.startsWith("proc_grandmaster_") -> DifficultyTier.GRANDMASTER
            boardId.startsWith("daily_") -> PuzzleGenerator.difficultyForDate(boardId.removePrefix("daily_"))
            else -> null
        }

        fun backfillLegacyDifficultyStats(
            bestTimesByLevelId: Map<String, Int>,
            dailyCompletions: Map<String, Int>,
            bestTimesByDifficulty: Map<DifficultyTier, Int>,
        ): Map<DifficultyTier, DifficultyStats> {
            val acc = mutableMapOf<DifficultyTier, DifficultyStats>()

            fun addSolve(tier: DifficultyTier, seconds: Int) {
                val safe = seconds.coerceAtLeast(0)
                val prev = acc[tier] ?: DifficultyStats()
                acc[tier] = prev.copy(
                    wins = prev.wins + 1,
                    totalSolveSeconds = prev.totalSolveSeconds + safe,
                    bestTimeSeconds = prev.bestTimeSeconds?.let { minOf(it, safe) } ?: safe,
                )
            }

            for ((id, seconds) in bestTimesByLevelId) {
                val tier = inferDifficultyFromBoardId(id) ?: continue
                addSolve(tier, seconds)
            }

            for ((dateKey, seconds) in dailyCompletions) {
                if (!bestTimesByLevelId.containsKey("daily_$dateKey")) {
                    addSolve(PuzzleGenerator.difficultyForDate(dateKey), seconds)
                }
            }

            for ((tier, bestSec) in bestTimesByDifficulty) {
                val existing = acc[tier]
                if (existing == null) {
                    addSolve(tier, bestSec)
                } else {
                    val currentBest = existing.bestTimeSeconds
                    if (currentBest == null || bestSec < currentBest) {
                        acc[tier] = existing.copy(bestTimeSeconds = bestSec)
                    }
                }
            }

            return acc
        }

        fun backfillLegacyCuratedStars(
            solvedCampaignIds: Set<String>,
            bestTimesByLevelId: Map<String, Int>,
        ): Map<String, Int> {
            val stars = mutableMapOf<String, Int>()
            for (id in solvedCampaignIds) {
                if (!id.startsWith("curated_")) continue
                val tier = inferDifficultyFromBoardId(id) ?: continue
                val bestSec = bestTimesByLevelId[id]
                stars[id] = if (bestSec != null && bestSec <= tier.parSeconds) 3 else 2
            }
            return stars
        }
    }
}
