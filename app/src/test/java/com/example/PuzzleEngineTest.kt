package com.example

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.data.PuzzleRepository
import com.example.data.SimpleDate
import com.example.domain.engine.ConflictDetector
import com.example.domain.engine.PuzzleGenerator
import com.example.domain.engine.PuzzleSolver
import com.example.domain.engine.SeededPuzzles
import com.example.domain.engine.SmartHintEngine
import com.example.domain.engine.UndoPolicy
import com.example.domain.model.AppThemeMode
import com.example.domain.model.CellMark
import com.example.domain.model.DifficultyTier
import com.example.domain.model.GameProgress
import com.example.domain.model.ResolvedTheme
import com.example.monetization.FakeMonetizationController
import com.example.ui.VictorySummary
import com.example.ui.components.StatsShareFormatter
import com.example.ui.theme.DayPalette
import com.example.ui.theme.NightPalette
import com.example.ui.theme.resolveCrownGridPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleEngineTest {

    private fun canonicalBoardKey(size: Int, regions: List<Int>): String {
        var best: String? = null
        for (rot in 0 until 4) {
            for (flip in listOf(false, true)) {
                val map = HashMap<Int, Int>(size)
                var nextId = 0
                val sb = StringBuilder(size * size)
                for (r in 0 until size) {
                    for (c in 0 until size) {
                        var rr = r
                        var cc = if (flip) size - 1 - c else c
                        repeat(rot) {
                            val nr = cc
                            val nc = size - 1 - rr
                            rr = nr
                            cc = nc
                        }
                        val v = regions[rr * size + cc]
                        val mapped = map.getOrPut(v) { nextId++ }
                        sb.append(mapped)
                    }
                }
                val candidate = sb.toString()
                if (best == null || candidate < best) {
                    best = candidate
                }
            }
        }
        return best!!
    }

    @Test
    fun all200CuratedPlusTutorialAndTemplatesAreUniqueContiguousAndNonIsomorphic() {
        assertEquals(200, SeededPuzzles.curatedPuzzles.size)
        val expectedCounts = mapOf(
            DifficultyTier.WARMUP to 20,
            DifficultyTier.STANDARD to 45,
            DifficultyTier.MASTER to 60,
            DifficultyTier.GRANDMASTER to 75,
        )
        for ((tier, expected) in expectedCounts) {
            val boards = SeededPuzzles.curatedByDifficulty(tier)
            assertEquals("Unexpected count for $tier", expected, boards.size)
            val seenKeys = mutableSetOf<String>()
            for (board in boards) {
                val key = canonicalBoardKey(board.size, board.regions)
                assertTrue("Duplicate D4-symmetric board detected: ${board.id}", seenKeys.add(key))
            }
        }
        for (board in SeededPuzzles.allTemplatesForVerification) {
            assertTrue(
                "Regions not contiguous for ${board.id}",
                PuzzleSolver.areRegionsContiguous(board.size, board.regions),
            )
            val solutions = PuzzleSolver.solveAll(board.size, board.regions, limit = 2)
            assertEquals(
                "Expected unique solution for ${board.id}",
                1,
                solutions.size,
            )
            assertEquals(board.solution, solutions[0])
        }
    }

    @Test
    fun proceduralGeneratorProducesValidUniqueBoardsWithinBudget() {
        for (tier in DifficultyTier.entries) {
            val board = PuzzleGenerator.generatePuzzle(
                difficulty = tier,
                seed = 424242L + tier.size,
                id = "test_${tier.name}",
                title = "Test ${tier.title}",
            )
            assertEquals(tier.size, board.size)
            assertTrue(PuzzleSolver.areRegionsContiguous(board.size, board.regions))
            assertTrue(PuzzleSolver.hasUniqueSolution(board.size, board.regions))
        }
    }

    @Test
    fun diagonalOnlyRegionIsRejectedByContiguityCheck() {
        // Region 0 at (0,0) and (1,1) only touches diagonally -> must fail strict orthogonal contiguity
        val diagonalRegions = listOf(
            0, 1, 1, 1,
            2, 0, 1, 1,
            2, 2, 3, 3,
            2, 3, 3, 3,
        )
        assertFalse(PuzzleSolver.areRegionsContiguous(4, diagonalRegions))
    }

    @Test
    fun conflictDetectorHighlightsAllConflictingCrownsAndClearsWhenResolved() {
        val board = SeededPuzzles.tutorialBoard
        val marks = MutableList(16) { CellMark.EMPTY }
        marks[1] = CellMark.CROWN // (0, 1)

        val autoX = ConflictDetector.computeAutoXIndices(4, board.regions, marks)
        assertTrue(0 in autoX)
        assertTrue(2 in autoX)
        assertTrue(5 in autoX)
        assertTrue(6 in autoX)
        assertFalse(7 in autoX)

        // Place multiple conflicting Crowns at once:
        // (0, 1)=1, (1, 2)=6 (diagonal to 1), (2, 1)=9 (same col as 1, adjacent to 6), (2, 0)=8 (same row as 9, same region 2)
        marks[6] = CellMark.CROWN
        marks[8] = CellMark.CROWN
        marks[9] = CellMark.CROWN
        val allConflicts = ConflictDetector.findConflictingCells(4, board.regions, marks)
        assertEquals(setOf(1, 6, 8, 9), allConflicts)

        // Cannot win while any conflict exists even if crownCount == N
        assertFalse(ConflictDetector.isBoardSolved(board, marks))

        // Resolve to valid solution [1, 7, 8, 14]
        marks[6] = CellMark.EMPTY
        marks[9] = CellMark.EMPTY
        marks[7] = CellMark.CROWN
        marks[14] = CellMark.CROWN
        assertTrue(ConflictDetector.findConflictingCells(4, board.regions, marks).isEmpty())
        assertTrue(ConflictDetector.isBoardSolved(board, marks))
    }

    @Test
    fun smartHintExplainsAndNeverAutoPlacesCrownOnEasyBoards() {
        val board = SeededPuzzles.tutorialBoard
        val marks = MutableList(16) { CellMark.EMPTY }
        val hint = SmartHintEngine.computeNextHint(board, marks)
        assertNotNull(hint)
        // On 4x4–6x6 boards, hints never place a Crown directly on the player's behalf.
        assertFalse(hint!!.applyTargetMark && hint.targetMark == CellMark.CROWN)

        // Applying the automated part of a 4x4 hint either batch-eliminates X cells or only spotlights a Crown.
        hint.clearCellIndices.forEach { marks[it] = CellMark.EMPTY }
        hint.batchEliminateIndices.forEach { marks[it] = CellMark.USER_X }
        if (hint.applyTargetMark) {
            marks[hint.row * board.size + hint.col] = hint.targetMark
        }
        assertEquals(0, marks.count { it == CellMark.CROWN })
    }

    @Test
    fun smartHintFollowsTwoTierRulesAcrossAllCuratedBoardsAndRecoversFromWrongMarks() {
        // 1. Across ALL 200 curated boards:
        // - Easy/Medium (<=6) NEVER auto-places a Crown (only Batch-X / clearing / Crown spotlight).
        // - Master/Grandmaster (>=7) runs Batch-X first and places Crowns on forced/deep steps.
        // - Obeying each hint + tapping spotlighted Crown solves every board with zero conflicts.
        for (board in SeededPuzzles.curatedPuzzles) {
            val marks = MutableList(board.size * board.size) { CellMark.EMPTY }
            var steps = 0
            val maxSteps = board.size * board.size
            while (!ConflictDetector.isBoardSolved(board, marks) && steps < maxSteps) {
                val hint = SmartHintEngine.computeNextHint(board, marks)
                assertNotNull("Expected hint at step $steps for ${board.id}", hint)
                if (board.size <= 6) {
                    assertFalse(
                        "Easy/Medium board ${board.id} must never auto-place a Crown",
                        hint!!.applyTargetMark && hint.targetMark == CellMark.CROWN,
                    )
                }
                hint!!.clearCellIndices.forEach { marks[it] = CellMark.EMPTY }
                hint.batchEliminateIndices.forEach { marks[it] = CellMark.USER_X }
                if (hint.applyTargetMark) {
                    marks[hint.row * board.size + hint.col] = hint.targetMark
                } else if (hint.targetMark == CellMark.CROWN) {
                    // Simulate player tapping the spotlighted cell twice to place the Crown
                    marks[hint.row * board.size + hint.col] = CellMark.CROWN
                }
                assertTrue(
                    "Hint introduced a rule conflict on ${board.id}",
                    ConflictDetector.findConflictingCells(board.size, board.regions, marks).isEmpty(),
                )
                steps++
            }
            assertTrue("Expected ${board.id} to be solved via SmartHintEngine", ConflictDetector.isBoardSolved(board, marks))
            assertNull("Solved board ${board.id} must return null hint", SmartHintEngine.computeNextHint(board, marks))
        }

        // 2a. Wrong Crown on 4x4 converts misplaced Crown into USER_X without giving away the answer
        val tutorial = SeededPuzzles.tutorialBoard
        val wrongEasy = MutableList(16) { CellMark.EMPTY }
        wrongEasy[0] = CellMark.CROWN // Row 0 wrong col (true col is 1)
        val easyRecovery = SmartHintEngine.computeNextHint(tutorial, wrongEasy)
        assertNotNull(easyRecovery)
        assertEquals(CellMark.USER_X, easyRecovery!!.targetMark)
        assertTrue(easyRecovery.applyTargetMark)
        assertEquals(0, easyRecovery.row)
        assertEquals(0, easyRecovery.col)

        // 2b. Wrong Crown on 7x7 moves Row 0's Crown to its valid solution column
        val hardBoard = SeededPuzzles.curatedPuzzles.first { it.size == 7 }
        val wrongHard = MutableList(49) { CellMark.EMPTY }
        val wrongCol7 = (hardBoard.solution[0] + 1) % 7
        wrongHard[wrongCol7] = CellMark.CROWN
        val hardRecovery = SmartHintEngine.computeNextHint(hardBoard, wrongHard)
        assertNotNull(hardRecovery)
        assertEquals(CellMark.CROWN, hardRecovery!!.targetMark)
        assertTrue(hardRecovery.applyTargetMark)
        assertEquals(0, hardRecovery.row)
        assertEquals(hardBoard.solution[0], hardRecovery.col)
        assertTrue(wrongCol7 in hardRecovery.clearCellIndices)

        // 3. Blocked USER_X on 4x4 clears the blocking X back to EMPTY without handing over the Crown
        val blockedMarks = MutableList(16) { CellMark.EMPTY }
        blockedMarks[1] = CellMark.USER_X
        val unblockedHint = SmartHintEngine.computeNextHint(tutorial, blockedMarks)
        assertNotNull(unblockedHint)
        assertEquals(0, unblockedHint!!.row)
        assertEquals(1, unblockedHint.col)
        assertEquals(CellMark.EMPTY, unblockedHint.targetMark)
        assertFalse(unblockedHint.applyTargetMark)
        assertTrue(1 in unblockedHint.clearCellIndices)
    }

    @Test
    fun strictSequentialLadderAndDualStarGatesBehaveAccurately() {
        val initial = GameProgress()
        // Only Warmup #1 starts unlocked; higher tiers and #2+ curated & Procedural start locked
        assertTrue(initial.isTierUnlocked(DifficultyTier.WARMUP))
        assertFalse(initial.isTierUnlocked(DifficultyTier.STANDARD))
        assertFalse(initial.isTierUnlocked(DifficultyTier.MASTER))
        assertFalse(initial.isTierUnlocked(DifficultyTier.GRANDMASTER))

        val warmupBoards = SeededPuzzles.curatedByDifficulty(DifficultyTier.WARMUP)
        assertEquals(20, warmupBoards.size)
        // 2-board rolling window: #1 and #2 start unlocked, #3 stays locked, Endless starts locked
        assertTrue(initial.isCuratedLevelUnlocked(warmupBoards[0].id, DifficultyTier.WARMUP))
        assertTrue(initial.isCuratedLevelUnlocked(warmupBoards[1].id, DifficultyTier.WARMUP))
        assertFalse(initial.isCuratedLevelUnlocked(warmupBoards[2].id, DifficultyTier.WARMUP))
        assertFalse(initial.isProceduralUnlocked(DifficultyTier.WARMUP))

        // Solving #1 unlocks #3, keeps #4 locked and Endless locked
        val afterFirst = initial.copy(
            solvedCampaignIds = setOf(warmupBoards[0].id),
            curatedStarsByLevelId = mapOf(warmupBoards[0].id to 3),
        )
        assertTrue(afterFirst.isCuratedLevelUnlocked(warmupBoards[1].id, DifficultyTier.WARMUP))
        assertTrue(afterFirst.isCuratedLevelUnlocked(warmupBoards[2].id, DifficultyTier.WARMUP))
        assertFalse(afterFirst.isCuratedLevelUnlocked(warmupBoards[3].id, DifficultyTier.WARMUP))
        assertFalse(afterFirst.isProceduralUnlocked(DifficultyTier.WARMUP))

        // Skipping #1 and solving #2 also unlocks #3 while keeping #4 locked (2 unsolved: #1 and #3)
        val afterSkippingFirst = initial.copy(
            solvedCampaignIds = setOf(warmupBoards[1].id),
            curatedStarsByLevelId = mapOf(warmupBoards[1].id to 2),
        )
        assertTrue(afterSkippingFirst.isCuratedLevelUnlocked(warmupBoards[0].id, DifficultyTier.WARMUP))
        assertTrue(afterSkippingFirst.isCuratedLevelUnlocked(warmupBoards[2].id, DifficultyTier.WARMUP))
        assertFalse(afterSkippingFirst.isCuratedLevelUnlocked(warmupBoards[3].id, DifficultyTier.WARMUP))

        // Clearing the first 10 Warmup boards with only 15 stars unlocks neither 6x6 Standard (needs >= 20 stars)
        // nor Warmup Endless (needs >= 20 Warmup stars)
        val firstTenWarmup = warmupBoards.take(10)
        val lowStarWarmup = initial.copy(
            solvedCampaignIds = firstTenWarmup.map { it.id }.toSet(),
            curatedStarsByLevelId = firstTenWarmup.associate { it.id to 1 }.toMutableMap().apply {
                for (i in 0 until 5) put(firstTenWarmup[i].id, 2)
            },
        )
        assertEquals(15, lowStarWarmup.curatedStarsForTier(DifficultyTier.WARMUP))
        assertFalse(lowStarWarmup.isProceduralUnlocked(DifficultyTier.WARMUP))
        assertFalse(lowStarWarmup.isTierUnlocked(DifficultyTier.STANDARD))

        // Reaching >= 20 stars across the first 10 Warmup boards unlocks BOTH 6x6 Standard and Warmup Endless
        val masteredWarmup = lowStarWarmup.copy(
            curatedStarsByLevelId = firstTenWarmup.associate { it.id to 2 },
        )
        assertEquals(20, masteredWarmup.curatedStarsForTier(DifficultyTier.WARMUP))
        assertTrue(masteredWarmup.isTierUnlocked(DifficultyTier.STANDARD))
        assertTrue(masteredWarmup.isProceduralUnlocked(DifficultyTier.WARMUP))
        assertFalse(masteredWarmup.isTierUnlocked(DifficultyTier.MASTER))

        // Tier board counts match asymmetric 20/45/60/75 campaign design
        val standardBoards = SeededPuzzles.curatedByDifficulty(DifficultyTier.STANDARD)
        assertEquals(45, standardBoards.size)
        val masterBoards = SeededPuzzles.curatedByDifficulty(DifficultyTier.MASTER)
        assertEquals(60, masterBoards.size)
        val grandmasterBoards = SeededPuzzles.curatedByDifficulty(DifficultyTier.GRANDMASTER)
        assertEquals(75, grandmasterBoards.size)

        // Endless star thresholds scale cleanly: 20 / 30 / 40 / 50 stars
        assertEquals(20, masteredWarmup.requiredEndlessStarsForTier(DifficultyTier.WARMUP))
        assertEquals(30, masteredWarmup.requiredEndlessStarsForTier(DifficultyTier.STANDARD))
        assertEquals(40, masteredWarmup.requiredEndlessStarsForTier(DifficultyTier.MASTER))
        assertEquals(50, masteredWarmup.requiredEndlessStarsForTier(DifficultyTier.GRANDMASTER))

        // Clearing the first 8 Standard boards (>= 17 stars) unlocks Master, NOT Standard Endless (needs 30 stars)
        val firstEightStandard = standardBoards.take(8)
        val masteredStandard = masteredWarmup.copy(
            solvedCampaignIds = masteredWarmup.solvedCampaignIds + firstEightStandard.map { it.id },
            curatedStarsByLevelId = masteredWarmup.curatedStarsByLevelId +
                firstEightStandard.mapIndexed { idx, b -> b.id to if (idx == 0) 3 else 2 },
        )
        assertEquals(17, masteredStandard.curatedStarsForTier(DifficultyTier.STANDARD))
        assertTrue(masteredStandard.isTierUnlocked(DifficultyTier.MASTER))
        assertFalse(masteredStandard.isProceduralUnlocked(DifficultyTier.STANDARD))
        assertFalse(masteredStandard.isTierUnlocked(DifficultyTier.GRANDMASTER))

        // Reaching 30 stars in Standard unlocks Standard Endless without requiring all 45 boards
        val tenThreeStarStandard = standardBoards.take(10)
        val endlessStandardUnlocked = masteredStandard.copy(
            solvedCampaignIds = masteredStandard.solvedCampaignIds + tenThreeStarStandard.map { it.id },
            curatedStarsByLevelId = masteredStandard.curatedStarsByLevelId +
                tenThreeStarStandard.associate { it.id to 3 },
        )
        assertEquals(30, endlessStandardUnlocked.curatedStarsForTier(DifficultyTier.STANDARD))
        assertTrue(endlessStandardUnlocked.isProceduralUnlocked(DifficultyTier.STANDARD))

        val firstSevenMaster = masterBoards.take(7)
        val masteredMaster = masteredStandard.copy(
            solvedCampaignIds = masteredStandard.solvedCampaignIds + firstSevenMaster.map { it.id },
            curatedStarsByLevelId = masteredStandard.curatedStarsByLevelId +
                firstSevenMaster.mapIndexed { idx, b -> b.id to if (idx == 0) 3 else 2 },
        )
        assertEquals(15, masteredMaster.curatedStarsForTier(DifficultyTier.MASTER))
        assertTrue(masteredMaster.isTierUnlocked(DifficultyTier.GRANDMASTER))
        assertFalse(masteredMaster.isProceduralUnlocked(DifficultyTier.MASTER))
    }

    @Test
    fun curatedStarRubricAndProBypassAndLegacyBackfillWorkProperly() {
        // 3★: 0 hints AND <= Par; 2★: hints>0 & <= Par OR 0 hints & > Par; 1★: hints>0 & > Par
        assertEquals(3, GameProgress.evaluateCuratedStars(DifficultyTier.WARMUP, elapsedSeconds = 45, hintsUsed = 0))
        assertEquals(2, GameProgress.evaluateCuratedStars(DifficultyTier.WARMUP, elapsedSeconds = 40, hintsUsed = 1))
        assertEquals(2, GameProgress.evaluateCuratedStars(DifficultyTier.WARMUP, elapsedSeconds = 46, hintsUsed = 0))
        assertEquals(1, GameProgress.evaluateCuratedStars(DifficultyTier.WARMUP, elapsedSeconds = 60, hintsUsed = 2))

        // Pro bundle unlocks all tiers, curated levels, and Endless Procedural immediately
        val fresh = GameProgress()
        for (tier in DifficultyTier.entries) {
            assertTrue(fresh.isTierUnlocked(tier, isProUnlocked = true))
            assertTrue(fresh.isProceduralUnlocked(tier, isProUnlocked = true))
            for (board in SeededPuzzles.curatedByDifficulty(tier)) {
                assertTrue(fresh.isCuratedLevelUnlocked(board.id, tier, isProUnlocked = true))
            }
        }

        // Legacy backfill awards 3★ if bestTime <= par, else 2★ for previously cleared curated levels
        val backfilled = PuzzleRepository.backfillLegacyCuratedStars(
            solvedCampaignIds = setOf("curated_5_1", "curated_5_2", "proc_warmup_77"),
            bestTimesByLevelId = mapOf("curated_5_1" to 30, "curated_5_2" to 90),
        )
        assertEquals(3, backfilled["curated_5_1"])
        assertEquals(2, backfilled["curated_5_2"])
        assertNull(backfilled["proc_warmup_77"])
    }

    @Test
    fun undoPolicyQuotasAndResetLimitMatchTiers() {
        assertNull(UndoPolicy.freeUndoQuotaForBoard(4))
        assertEquals(5, UndoPolicy.freeUndoQuotaForBoard(5))
        assertEquals(5, UndoPolicy.freeUndoQuotaForBoard(6))
        assertEquals(10, UndoPolicy.freeUndoQuotaForBoard(7))
        assertEquals(10, UndoPolicy.freeUndoQuotaForBoard(8))
        assertEquals(1, UndoPolicy.MAX_RESETS_PER_BOARD)
    }

    @Test
    fun conflictDetectorSuppressesAutoXOnConflictingCrownsAndRestoresOnFix() {
        val board = SeededPuzzles.tutorialBoard
        val marks = MutableList(16) { CellMark.EMPTY }
        marks[1] = CellMark.CROWN // (0, 1)
        assertTrue(ConflictDetector.computeAutoXIndices(4, board.regions, marks).isNotEmpty())

        // Placing a conflicting Crown at (1, 2) puts both Crowns in conflict -> zero Auto-X markers
        marks[6] = CellMark.CROWN
        assertEquals(setOf(1, 6), ConflictDetector.findConflictingCells(4, board.regions, marks))
        assertTrue(ConflictDetector.computeAutoXIndices(4, board.regions, marks).isEmpty())

        // Moving (1, 2) to valid (1, 3)=7 restores Auto-X cleanly
        marks[6] = CellMark.EMPTY
        marks[7] = CellMark.CROWN
        assertTrue(ConflictDetector.findConflictingCells(4, board.regions, marks).isEmpty())
        assertTrue(ConflictDetector.computeAutoXIndices(4, board.regions, marks).isNotEmpty())
    }

    @Test
    fun fakeMonetizationSupportsMultiSkuUnlockWarmupExemptionAndShields() {
        val prefs = InMemorySharedPreferences()
        val controller = FakeMonetizationController(prefs)

        assertEquals(FakeMonetizationController.INITIAL_FREE_HINTS, controller.hintBalance.value)
        assertFalse(controller.isAdFree.value)
        assertFalse(controller.hasUnlimitedUndos.value)
        assertEquals(0, controller.availableStreakShields.value)

        // Warmup levels (<= 3 solves) never show forced interstitials
        var finishedEarly = false
        controller.showInterstitialIfEligible(completedLevelCount = 3) { finishedEarly = true }
        assertTrue(finishedEarly)
        assertNull(controller.activeAdOverlay.value)

        // Solve #6 triggers an interstitial when not ad-free
        controller.showInterstitialIfEligible(completedLevelCount = 6) {}
        assertNotNull(controller.activeAdOverlay.value)
        controller.completeActiveAd(earned = false)
        assertNull(controller.activeAdOverlay.value)

        // Rapid solve #9 inside the 120s cooldown floor must skip the forced ad
        var skippedByCooldown = false
        controller.showInterstitialIfEligible(completedLevelCount = 9) { skippedByCooldown = true }
        assertTrue(skippedByCooldown)
        assertNull(controller.activeAdOverlay.value)

        // Welcome Starter ($1.99) grants +15 Hints, 3d Ad-Free, 3d Unlimited Undos (one-time)
        controller.launchWelcomeStarterPurchase()
        assertTrue(controller.isWelcomeStarterClaimed.value)
        assertEquals(18, controller.hintBalance.value)
        assertTrue(controller.isAdFree.value)
        assertTrue(controller.hasUnlimitedUndos.value)
        assertTrue(controller.unlimitedUndoRemainingHours.value in 70..72)

        // Daily Archive Pass ($4.99) unlocks Archive + 2 Weekly Streak Shields
        controller.launchArchivePassPurchase()
        assertTrue(controller.isArchivePassUnlocked.value)
        assertEquals(2, controller.availableStreakShields.value)
        assertTrue(controller.consumeStreakShieldIfAvailable())
        assertEquals(1, controller.availableStreakShields.value)

        // Crown Grid Pro ($11.99) unlocks Ad-Free, Pro, Unlimited Undos, +40 Hints, +1 Weekly Shield
        controller.launchProBundlePurchase()
        assertTrue(controller.isProUnlocked.value)
        assertEquals(58, controller.hintBalance.value)
        assertEquals(2, controller.availableStreakShields.value)

        // Strategist Crate ($7.99) adds +85 Hints & Master Chest ($14.99) adds +200 Hints
        controller.launchStrategistCratePurchase()
        assertEquals(143, controller.hintBalance.value)
        controller.launchMasterChestPurchase()
        assertEquals(343, controller.hintBalance.value)

        // Grandmaster Complete Vault ($19.99) unlocks everything + infinite Shields + 100 Hints
        controller.launchVaultBundlePurchase()
        assertTrue(controller.isVaultUnlocked.value)
        assertEquals(443, controller.hintBalance.value)
        assertEquals(Int.MAX_VALUE, controller.availableStreakShields.value)
        assertTrue(controller.consumeStreakShieldIfAvailable())
        assertEquals(Int.MAX_VALUE, controller.availableStreakShields.value)
    }

    @Test
    fun difficultyStatsTrackCompletedAbandonedWinRateAverageAndWinStreaks() {
        val initial = GameProgress()
        assertEquals(0, initial.totalGamesPlayed)
        assertNull(initial.overallWinRatePercent)
        assertNull(initial.overallAverageSeconds)
        assertEquals(0, initial.bestWinStreak)

        // Two Warmup solves (30s, 60s) and one Standard solve (120s)
        val afterThreeWins = initial
            .recordSolve(DifficultyTier.WARMUP, 30)
            .recordSolve(DifficultyTier.WARMUP, 60)
            .recordSolve(DifficultyTier.STANDARD, 120)

        assertEquals(3, afterThreeWins.totalGamesPlayed)
        assertEquals(3, afterThreeWins.totalWins)
        assertEquals(0, afterThreeWins.totalAbandoned)
        assertEquals(100, afterThreeWins.overallWinRatePercent)
        assertEquals(70, afterThreeWins.overallAverageSeconds)
        assertEquals(3, afterThreeWins.currentWinStreak)
        assertEquals(3, afterThreeWins.bestWinStreak)

        val warmupStats = afterThreeWins.statsForTier(DifficultyTier.WARMUP)
        assertEquals(2, warmupStats.gamesPlayed)
        assertEquals(100, warmupStats.winRatePercent)
        assertEquals(45, warmupStats.averageSolveSeconds)
        assertEquals(30, warmupStats.bestTimeSeconds)

        // Abandoning a Master board resets current win streak, preserves bestWinStreak, and lowers win rate
        val afterAbandon = afterThreeWins.recordAbandonment(DifficultyTier.MASTER)
        assertEquals(4, afterAbandon.totalGamesPlayed)
        assertEquals(3, afterAbandon.totalWins)
        assertEquals(1, afterAbandon.totalAbandoned)
        assertEquals(75, afterAbandon.overallWinRatePercent)
        assertEquals(0, afterAbandon.currentWinStreak)
        assertEquals(3, afterAbandon.bestWinStreak)

        val masterStats = afterAbandon.statsForTier(DifficultyTier.MASTER)
        assertEquals(1, masterStats.gamesPlayed)
        assertEquals(0, masterStats.wins)
        assertEquals(1, masterStats.abandoned)
        assertEquals(0, masterStats.winRatePercent)
        assertNull(masterStats.averageSolveSeconds)
        assertNull(masterStats.bestTimeSeconds)
    }

    @Test
    fun legacyStatsBackfillDerivesTierWinsAndAverageTimesWithoutDoubleCounting() {
        val dateKey = "2026-12-10"
        val dailyTier = PuzzleGenerator.difficultyForDate(dateKey)
        val backfilled = PuzzleRepository.backfillLegacyDifficultyStats(
            bestTimesByLevelId = mapOf(
                "curated_5_1" to 40,
                "proc_warmup_101" to 60,
                "daily_$dateKey" to 90,
            ),
            dailyCompletions = mapOf(dateKey to 90),
            bestTimesByDifficulty = mapOf(
                DifficultyTier.WARMUP to 40,
                dailyTier to 90,
                DifficultyTier.MASTER to 180,
            ),
        )

        val warmup = backfilled[DifficultyTier.WARMUP]!!
        assertEquals(2, warmup.wins)
        assertEquals(0, warmup.abandoned)
        assertEquals(40, warmup.bestTimeSeconds)
        assertEquals(50, warmup.averageSolveSeconds)

        val dailyStats = backfilled[dailyTier]!!
        // daily_$dateKey appeared in both maps, so it must only count once
        assertEquals(if (dailyTier == DifficultyTier.WARMUP) 3 else 1, dailyStats.wins)

        val master = backfilled[DifficultyTier.MASTER]!!
        assertEquals(1, master.wins)
        assertEquals(180, master.bestTimeSeconds)
        assertEquals(180, master.averageSolveSeconds)
    }

    @Test
    fun shareFormatterIncludesPlayedTiersOmitsUnplayedTiersAndBuildsChallengeHook() {
        val progress = GameProgress()
            .recordSolve(DifficultyTier.WARMUP, 32)
            .recordSolve(DifficultyTier.STANDARD, 75)
            .recordSolve(DifficultyTier.STANDARD, 85)
            .copy(longestStreak = 5)

        val played = StatsShareFormatter.playedTiers(progress)
        assertEquals(listOf(DifficultyTier.WARMUP, DifficultyTier.STANDARD), played.map { it.tier })

        val text = StatsShareFormatter.buildShareSummaryText(progress)
        assertTrue(text.contains("100% Win Rate • 3 Played"))
        assertTrue(text.contains("5×5 Warmup: 1W · Avg 00:32 · Best 00:32"))
        assertTrue(text.contains("6×6 Standard: 2W · Avg 01:20 · Best 01:15"))
        assertFalse(text.contains("Master"))
        assertFalse(text.contains("Grandmaster"))
        assertTrue(text.contains("Think you can beat my 01:20 avg on 6×6?"))
        assertTrue(text.contains("#CrownGrid"))

        val mosaicLines = StatsShareFormatter.buildMiniBoardEmojiMosaic().lines()
        assertEquals(4, mosaicLines.size)

        val solveBoard = SeededPuzzles.curatedPuzzles.first()
        val spoilerFreeMosaic = StatsShareFormatter.buildBoardEmojiMosaic(solveBoard)
        assertEquals(solveBoard.size, spoilerFreeMosaic.lines().size)
        assertFalse(spoilerFreeMosaic.contains("👑"))

        val solveShare = StatsShareFormatter.buildSolveShareText(
            VictorySummary(
                board = solveBoard,
                elapsedSeconds = 42,
                movesCount = 10,
                isNewPersonalBest = true,
                personalBestSeconds = 42,
                streakAfterSolve = 4,
                showDailyStreakBanner = true,
                starsEarned = 3,
                hintsUsed = 0,
                parSeconds = 45,
            )
        )
        assertTrue(solveShare.contains("Solo (0 Hints)"))
        assertTrue(solveShare.contains("4-Day Daily Streak"))
        assertTrue(solveShare.contains("#CrownGrid"))
    }

    @Test
    fun appThemeModeResolutionAndParsingBehavePredictably() {
        assertEquals(ResolvedTheme.NIGHT, AppThemeMode.SYSTEM.resolve(isSystemDark = true))
        assertEquals(ResolvedTheme.DAY, AppThemeMode.SYSTEM.resolve(isSystemDark = false))
        assertEquals(ResolvedTheme.NIGHT, AppThemeMode.NIGHT.resolve(isSystemDark = false))
        assertEquals(ResolvedTheme.DAY, AppThemeMode.DAY.resolve(isSystemDark = true))

        assertEquals(AppThemeMode.NIGHT, AppThemeMode.fromName("night"))
        assertEquals(AppThemeMode.DAY, AppThemeMode.fromName("DAY"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromName("sepia"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromName("unknown_mode"))
    }

    @Test
    fun themePalettesPreserveEightDistinctRegionsAndReadableContrast() {
        val allPalettes = listOf(
            resolveCrownGridPalette(ResolvedTheme.NIGHT) to true,
            resolveCrownGridPalette(ResolvedTheme.DAY) to false,
        )

        assertEquals(NightPalette, resolveCrownGridPalette(ResolvedTheme.NIGHT))
        assertEquals(DayPalette, resolveCrownGridPalette(ResolvedTheme.DAY))

        for ((palette, expectedDark) in allPalettes) {
            assertEquals(expectedDark, palette.isDark)
            assertEquals(8, palette.regionPalette.size)
            assertEquals(8, palette.regionPalette.toSet().size)

            val bgLum = palette.bg.luminance()
            val textLum = palette.textPrimary.luminance()
            val contrast = (maxOf(bgLum, textLum) + 0.05f) / (minOf(bgLum, textLum) + 0.05f)
            assertTrue("Expected high WCAG contrast for ${palette.resolvedTheme}", contrast >= 9f)
        }
    }

    private fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        return (maxOf(l1, l2) + 0.05f) / (minOf(l1, l2) + 0.05f)
    }

    @Test
    fun allThemePalettesMeetWcagAaForSemanticForegroundsAndButtons() {
        val palettes = listOf(NightPalette, DayPalette)
        for (palette in palettes) {
            val surfaces = listOf(
                "bg" to palette.bg,
                "card" to palette.card,
                "cardHigh" to palette.cardHigh,
            )
            val foregrounds = listOf(
                "textPrimary" to palette.textPrimary,
                "textSecondary" to palette.textSecondary,
                "textMuted" to palette.textMuted,
                "crownGold" to palette.crownGold,
                "crownGoldBright" to palette.crownGoldBright,
                "successEmerald" to palette.successEmerald,
                "hintAzure" to palette.hintAzure,
                "conflictCoral" to palette.conflictCoral,
            )
            for ((bgName, bgColor) in surfaces) {
                for ((fgName, fgColor) in foregrounds) {
                    val ratio = contrastRatio(fgColor, bgColor)
                    assertTrue(
                        "${palette.resolvedTheme} $fgName on $bgName failed WCAG AA ($ratio)",
                        ratio >= 4.5f,
                    )
                }
            }
            val buttonBgs = listOf(
                "crownGold" to palette.crownGold,
                "successEmerald" to palette.successEmerald,
                "hintAzure" to palette.hintAzure,
                "conflictCoral" to palette.conflictCoral,
            )
            for ((btnName, btnColor) in buttonBgs) {
                val ratio = contrastRatio(palette.onCrownGold, btnColor)
                assertTrue(
                    "${palette.resolvedTheme} onCrownGold on $btnName failed WCAG AA ($ratio)",
                    ratio >= 4.5f,
                )
            }
        }
    }

    private fun srgbToLinear(c: Float): Double =
        if (c <= 0.04045f) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)

    private fun linearToSrgb(c: Double): Double {
        val clamped = c.coerceIn(0.0, 1.0)
        return if (clamped <= 0.0031308) 12.92 * clamped else 1.055 * Math.pow(clamped, 1.0 / 2.4) - 0.055
    }

    private fun simulateCvd(color: Color, type: String): Triple<Double, Double, Double> {
        val r = srgbToLinear(color.red)
        val g = srgbToLinear(color.green)
        val b = srgbToLinear(color.blue)
        // Vienot 1999 linear RGB simulation matrices
        val (sr, sg, sb) = when (type) {
            "deutan" -> Triple(
                0.367322 * r + 0.860646 * g - 0.227968 * b,
                0.280085 * r + 0.672501 * g + 0.047413 * b,
                -0.011820 * r + 0.042940 * g + 0.968881 * b,
            )
            "protan" -> Triple(
                0.152286 * r + 1.052583 * g - 0.204868 * b,
                0.114503 * r + 0.786281 * g + 0.099216 * b,
                -0.003882 * r - 0.048116 * g + 1.051998 * b,
            )
            else -> Triple(r, g, b)
        }
        return Triple(linearToSrgb(sr) * 255.0, linearToSrgb(sg) * 255.0, linearToSrgb(sb) * 255.0)
    }

    private fun redmeanDistance(a: Triple<Double, Double, Double>, b: Triple<Double, Double, Double>): Double {
        val rMean = (a.first + b.first) / 2.0
        val dr = a.first - b.first
        val dg = a.second - b.second
        val db = a.third - b.third
        return kotlin.math.sqrt(
            (2.0 + rMean / 256.0) * dr * dr + 4.0 * dg * dg + (2.0 + (255.0 - rMean) / 256.0) * db * db,
        )
    }

    @Test
    fun regionPalettesPassWcagContrastAndCvdSeparationAndNightHalationChecks() {
        // Night: every region >= 4.5:1 vs white (supports high-contrast white X marks & micro-glyphs)
        for ((i, reg) in NightPalette.regionPalette.withIndex()) {
            val ratio = contrastRatio(Color.White, reg)
            assertTrue("Night region $i failed WCAG AA vs white ($ratio)", ratio >= 4.5f)
        }
        // Day: every region >= 6.0:1 vs Day ink textPrimary
        for ((i, reg) in DayPalette.regionPalette.withIndex()) {
            val ratio = contrastRatio(DayPalette.textPrimary, reg)
            assertTrue("Day region $i contrast too low vs ink ($ratio)", ratio >= 6.0f)
        }
        // Night primary text softened below harsh pure white / #F3F4F6 to reduce OLED halation
        assertTrue("Night textPrimary luminance too harsh (${NightPalette.textPrimary.luminance()})", NightPalette.textPrimary.luminance() <= 0.85f)
        assertTrue("Night textPrimary contrast dropped below 12:1", contrastRatio(NightPalette.textPrimary, NightPalette.bg) >= 12f)
        // Night outer board rim stays clearly separated from obsidian background
        assertTrue("Night inkBorder rim melts into bg", contrastRatio(NightPalette.inkBorder, NightPalette.bg) >= 1.6f)
        // Micro-glyph secondary cue alpha strong enough to aid colorblind scanning
        assertTrue("Day microGlyph alpha too faint", DayPalette.microGlyphColor.alpha >= 0.38f)
        assertTrue("Night microGlyph alpha too faint", NightPalette.microGlyphColor.alpha >= 0.40f)

        // Colorblind pair separation (all 28 pairs)
        val checks = listOf(
            Triple("Night", NightPalette.regionPalette, 35.0 to 30.0),
            Triple("Day", DayPalette.regionPalette, 35.0 to 25.0),
        )
        for ((name, regs, thresholds) in checks) {
            val (minDeutanTarget, minProtanTarget) = thresholds
            for (i in regs.indices) {
                for (j in i + 1 until regs.size) {
                    val dDeutan = redmeanDistance(simulateCvd(regs[i], "deutan"), simulateCvd(regs[j], "deutan"))
                    val dProtan = redmeanDistance(simulateCvd(regs[i], "protan"), simulateCvd(regs[j], "protan"))
                    assertTrue("$name regions ($i,$j) collide under deuteranopia ($dDeutan)", dDeutan >= minDeutanTarget)
                    assertTrue("$name regions ($i,$j) collide under protanopia ($dProtan)", dProtan >= minProtanTarget)
                }
            }
        }
    }

    @Test
    fun curatedBoardIdsInferExactDifficultyAndCaptionHandlesSingularBoard() {
        for (board in SeededPuzzles.curatedPuzzles) {
            assertEquals(
                "Mismatched inferred difficulty for ${board.id}",
                board.difficulty,
                PuzzleRepository.inferDifficultyFromBoardId(board.id),
            )
        }
        val singleWin = GameProgress().recordSolve(DifficultyTier.WARMUP, 42)
        val captionSingle = StatsShareFormatter.buildImageCaptionText(singleWin)
        assertTrue(captionSingle.contains("across 1 board on Crown Grid!"))
        assertFalse(captionSingle.contains("1 boards"))

        val twoWins = singleWin.recordSolve(DifficultyTier.WARMUP, 50)
        val captionPlural = StatsShareFormatter.buildImageCaptionText(twoWins)
        assertTrue(captionPlural.contains("across 2 boards on Crown Grid!"))
    }

    @Test
    fun liveDailyStreaksIgnoreArchiveBackfillAndAutoShieldBridgesMultiDayGapsSafely() {
        val repo = PuzzleRepository(InMemorySharedPreferences())
        val today = SimpleDate(2026, 12, 14)
        val d10 = SimpleDate(2026, 12, 10).toKey()
        val d11 = SimpleDate(2026, 12, 11).toKey()
        val d12 = SimpleDate(2026, 12, 12).toKey()
        val d13 = SimpleDate(2026, 12, 13).toKey()
        val d14 = today.toKey()

        // Archive completions in dailyCompletions without liveDailyDates must NOT inflate streaks
        val archiveOnly = GameProgress(
            dailyCompletions = mapOf(d10 to 55, d11 to 60, d12 to 65, d13 to 70),
            liveDailyDates = setOf(d14),
        )
        val liveOnlyStreak = repo.computeStreaks(archiveOnly.liveDailyDates, archiveOnly.repairedStreakDates, today)
        assertEquals(1 to 1, liveOnlyStreak)

        // Two-day gap (d12, d13) after live streak (d10, d11)
        val twoDayGap = GameProgress(
            liveDailyDates = setOf(d10, d11),
        )
        // 1 shield is insufficient for a 2-day gap -> do NOT waste the shield
        assertEquals(emptyList<String>(), twoDayGap.findAutoShieldGapDates(today, availableShields = 1))
        // 2 shields (Archive Pass) or Unlimited (Vault) bridges both missed days cleanly
        assertEquals(listOf(d12, d13), twoDayGap.findAutoShieldGapDates(today, availableShields = 2))
        assertEquals(listOf(d12, d13), twoDayGap.findAutoShieldGapDates(today, availableShields = Int.MAX_VALUE))

        val protectedStreak = repo.computeStreaks(
            liveDailyDates = twoDayGap.liveDailyDates,
            repairedDates = setOf(d12, d13),
            today = today,
        )
        assertEquals(4 to 4, protectedStreak)

        // Free-user yesterday repair works even when today - 2 was itself shielded
        val chainedYesterdayCheck = GameProgress(
            liveDailyDates = setOf(d11),
            repairedStreakDates = setOf(d12),
        )
        assertTrue(chainedYesterdayCheck.canRepairYesterday(today))
        assertEquals(2, chainedYesterdayCheck.yesterdayPotentialStreak(today))
    }
}

private class InMemorySharedPreferences : SharedPreferences {
    private val map = linkedMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = LinkedHashMap(map)
    override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (map[key] as? MutableSet<String>) ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = map.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = linkedMapOf<String, Any?>()
        private var clearAll = false

        override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
        override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
        override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
        override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
        override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
        override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
        override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
        override fun clear() = apply { clearAll = true }

        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            if (clearAll) map.clear()
            for ((k, v) in pending) {
                if (v == null) map.remove(k) else map[k] = v
            }
        }
    }
}
