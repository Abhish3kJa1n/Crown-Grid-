package com.example.domain.engine

import com.example.domain.model.DifficultyTier
import com.example.domain.model.PuzzleBoard

object SeededPuzzles {

    /**
     * 4x4 Interactive Tutorial board (guaranteed unique solution: [1, 3, 0, 2]).
     * Step 1: Region 0 is a single forced cell (0, 1).
     * Step 2: Placing (0, 1) eliminates (0, 2), (0, 3), (1, 2), leaving (1, 3) forced in Region 1.
     * Step 3: Remaining rows force (2, 0) and (3, 2).
     */
    val tutorialBoard = PuzzleBoard(
        id = "tutorial_4x4",
        size = 4,
        difficulty = DifficultyTier.WARMUP,
        regions = listOf(
            2, 0, 1, 1,
            2, 2, 1, 1,
            2, 2, 3, 3,
            2, 3, 3, 3,
        ),
        solution = listOf(1, 3, 0, 2),
        title = "Tutorial • 4×4",
        isCurated = true,
    )

    // 10 Curated 5x5 Warmup Boards (mathematically verified unique & contiguous)
    private val warmupSeeds: List<Pair<List<Int>, List<Int>>> = listOf(
        listOf(0,0,0,1,1,3,1,1,1,2,3,3,3,3,2,3,3,3,3,3,3,3,3,4,4) to listOf(0,2,4,1,3),
        listOf(1,1,0,0,0,1,1,1,0,0,1,1,2,2,3,1,3,3,3,3,4,4,4,4,3) to listOf(3,0,2,4,1),
        listOf(0,0,0,0,0,1,1,0,0,0,1,1,2,2,0,4,4,2,4,3,4,4,4,4,4) to listOf(3,0,2,4,1),
        listOf(0,0,0,0,0,2,2,0,1,1,2,2,0,0,0,2,2,3,3,0,2,4,0,0,0) to listOf(2,4,0,3,1),
        listOf(0,0,0,0,0,2,0,0,0,1,2,2,0,0,1,2,2,0,3,1,2,4,3,3,3) to listOf(2,4,0,3,1),
        listOf(0,0,0,0,3,1,3,3,3,3,4,2,2,3,3,4,4,4,3,3,4,4,4,4,3) to listOf(3,0,2,4,1),
        listOf(0,2,2,1,1,0,2,2,1,1,2,2,3,3,3,2,2,4,3,3,4,4,4,3,3) to listOf(0,3,1,4,2),
        listOf(0,0,1,1,1,2,1,1,1,1,2,1,1,1,1,3,3,3,3,3,3,3,3,3,4) to listOf(1,3,0,2,4),
        listOf(0,0,1,1,1,0,1,1,1,1,2,1,1,1,1,2,4,3,3,4,2,4,4,4,4) to listOf(1,3,0,2,4),
        listOf(0,0,0,2,2,3,0,1,2,2,3,3,3,2,2,3,3,3,3,4,3,3,4,4,4) to listOf(0,2,4,1,3),
    )

    // 8 Curated 6x6 Standard Boards (mathematically verified unique & contiguous)
    private val standardSeeds: List<Pair<List<Int>, List<Int>>> = listOf(
        listOf(2,2,2,0,1,1,2,2,2,2,1,1,2,3,2,4,4,4,3,3,2,4,4,4,3,5,2,4,4,4,3,5,5,4,4,4) to listOf(3,5,2,0,4,1),
        listOf(0,0,0,0,1,1,0,0,1,1,1,1,2,0,1,1,1,1,2,0,3,3,1,4,2,0,0,3,1,4,0,0,0,5,5,5) to listOf(1,4,0,2,5,3),
        listOf(5,5,5,4,0,0,1,5,2,4,0,3,5,5,2,4,0,3,5,5,4,4,3,3,5,5,4,4,4,4,5,5,5,5,4,4) to listOf(4,0,2,5,3,1),
        listOf(0,1,1,1,1,1,2,1,1,3,1,1,2,2,2,3,1,1,3,3,3,3,3,1,5,5,5,4,4,4,5,5,5,5,5,4) to listOf(0,4,1,3,5,2),
        listOf(0,0,0,0,0,1,0,2,0,1,1,1,2,2,3,1,1,4,2,4,3,3,3,4,4,4,4,4,3,4,4,5,4,4,4,4) to listOf(2,4,0,3,5,1),
        listOf(0,0,0,0,0,0,0,0,0,1,1,2,2,2,2,2,2,2,2,2,2,3,5,5,4,2,2,3,5,5,5,5,5,5,5,5) to listOf(2,4,1,3,0,5),
        listOf(0,0,0,0,0,0,3,3,0,0,4,1,2,3,3,0,4,4,5,5,3,0,4,4,5,5,3,4,4,4,5,5,5,4,4,4) to listOf(3,5,0,2,4,1),
        listOf(1,1,2,2,2,0,1,1,2,2,2,2,1,3,2,2,2,4,5,3,2,2,4,4,5,5,5,5,4,4,5,5,5,5,5,5) to listOf(5,0,3,1,4,2),
    )

    // 7 Curated 7x7 Master Boards (mathematically verified unique & contiguous)
    private val masterSeeds: List<Pair<List<Int>, List<Int>>> = listOf(
        listOf(2,2,0,0,1,1,1,2,2,0,2,1,1,1,6,2,2,2,3,3,1,6,6,4,3,3,3,1,6,6,4,3,3,3,3,6,6,6,3,5,3,3,6,6,6,6,6,3,3) to listOf(3,6,1,5,2,4,0),
        listOf(2,2,1,1,1,1,0,2,2,2,1,1,3,3,2,2,2,2,3,3,3,2,2,4,4,3,3,3,2,4,4,4,4,4,4,4,4,4,6,4,5,4,4,4,6,6,5,5,5) to listOf(6,3,0,4,1,5,2),
        listOf(0,0,0,0,0,0,0,0,6,0,0,0,1,1,6,6,2,5,0,1,1,6,5,5,5,0,3,1,6,4,4,5,3,3,3,6,5,5,5,3,3,3,6,6,6,5,5,5,3) to listOf(4,6,2,5,1,3,0),
        listOf(0,0,0,0,3,3,3,0,0,0,1,3,3,3,0,0,0,3,3,3,2,0,0,0,3,3,3,2,0,6,4,4,4,5,2,0,6,4,4,4,5,5,0,6,6,6,5,5,5) to listOf(0,3,6,4,2,5,1),
        listOf(0,1,1,1,1,1,1,1,1,1,1,1,1,1,1,5,3,3,2,1,1,5,5,3,3,2,2,1,5,5,5,3,6,4,1,5,5,5,5,6,6,1,5,5,6,6,6,6,6) to listOf(0,6,4,2,5,1,3),
        listOf(1,1,0,0,2,2,2,4,1,1,1,1,1,2,4,3,3,1,1,1,2,4,4,3,3,3,3,3,4,4,3,3,3,5,5,4,4,3,3,5,5,5,4,4,6,3,5,5,5) to listOf(3,1,6,4,0,5,2),
        listOf(0,0,0,0,0,2,2,1,1,3,0,0,2,2,1,1,3,0,2,2,2,1,3,3,3,3,2,2,1,5,3,3,3,2,4,1,5,3,3,5,6,6,1,5,5,5,5,6,6) to listOf(3,0,4,2,6,1,5),
    )

    // 6 Pre-verified 8x8 Grandmaster Curated Trials (mathematically verified unique & contiguous)
    private val grandmasterSeeds: List<Pair<List<Int>, List<Int>>> = listOf(
        listOf(0,0,0,0,0,7,7,7,0,0,0,0,3,1,7,7,2,2,0,0,3,1,1,7,2,2,2,0,3,5,7,7,2,4,4,0,3,5,5,7,2,2,2,5,5,5,5,7,6,7,5,5,5,7,7,7,7,7,7,7,7,7,7,7) to listOf(3,5,1,4,2,6,0,7),
        listOf(0,0,0,1,1,1,1,1,0,0,2,1,2,1,1,1,0,2,2,2,2,3,1,5,0,0,2,2,2,3,5,5,0,0,4,2,6,6,5,7,0,0,4,2,6,5,5,7,0,0,4,6,6,7,7,7,0,0,6,6,6,7,7,7) to listOf(0,3,1,5,2,6,4,7),
        listOf(4,4,4,1,2,2,0,0,4,4,1,1,2,2,2,3,4,4,4,5,2,2,2,3,4,4,4,5,5,2,5,3,6,4,4,5,5,5,5,5,6,6,4,5,5,5,7,7,6,6,6,5,5,5,7,7,6,6,6,5,5,7,7,7) to listOf(6,2,4,7,1,3,0,5),
        listOf(3,1,1,0,0,0,2,2,3,3,1,1,3,0,2,2,3,3,3,3,3,3,2,2,3,3,5,4,3,3,3,2,3,3,5,4,4,3,2,2,5,3,5,4,4,4,2,2,5,5,5,4,4,6,6,6,5,5,5,5,6,6,7,7) to listOf(4,2,6,1,3,0,5,7),
        listOf(0,0,1,1,5,5,5,5,0,1,1,1,1,1,5,5,0,1,2,3,3,3,5,5,6,6,4,4,4,3,5,5,6,6,4,4,4,3,5,5,6,6,4,5,5,5,5,5,4,6,4,5,5,5,5,5,4,4,4,4,7,7,7,5) to listOf(0,4,2,5,3,7,1,6),
        listOf(1,0,0,0,0,0,0,0,1,1,0,0,0,0,0,0,2,2,2,2,2,0,4,4,2,3,3,2,4,4,4,4,2,6,2,2,4,4,4,4,6,6,4,4,4,5,5,4,6,5,5,4,5,5,5,4,6,5,5,5,5,7,7,4) to listOf(3,1,4,2,7,5,0,6),
    )

    private fun decodeBoardSeed(encoded: String, size: Int): Pair<List<Int>, List<Int>> {
        val parts = encoded.split('|')
        require(parts.size == 2 && parts[0].length == size * size && parts[1].length == size) {
            "Malformed campaign board encoding for size $size"
        }
        val regions = parts[0].map { it.digitToInt() }
        val solution = parts[1].map { it.digitToInt() }
        return regions to solution
    }

    private fun buildTierCurated(
        prefix: String,
        titlePrefix: String,
        size: Int,
        difficulty: DifficultyTier,
        preservedSeeds: List<Pair<List<Int>, List<Int>>>,
        additionalEncoded: List<String>,
    ): List<PuzzleBoard> {
        val allSeeds = preservedSeeds + additionalEncoded.map { decodeBoardSeed(it, size) }
        return allSeeds.mapIndexed { index, (regions, solution) ->
            PuzzleBoard(
                id = "${prefix}_${index + 1}",
                size = size,
                difficulty = difficulty,
                regions = regions,
                solution = solution,
                title = "$titlePrefix #${index + 1}",
                isCurated = true,
            )
        }
    }

    private val warmupCurated: List<PuzzleBoard> by lazy {
        buildTierCurated(
            prefix = "curated_5",
            titlePrefix = "Warmup",
            size = 5,
            difficulty = DifficultyTier.WARMUP,
            preservedSeeds = warmupSeeds,
            additionalEncoded = CampaignBoardBank.warmupAdditional,
        )
    }

    private val standardCurated: List<PuzzleBoard> by lazy {
        buildTierCurated(
            prefix = "curated_6",
            titlePrefix = "Standard",
            size = 6,
            difficulty = DifficultyTier.STANDARD,
            preservedSeeds = standardSeeds,
            additionalEncoded = CampaignBoardBank.standardAdditional,
        )
    }

    private val masterCurated: List<PuzzleBoard> by lazy {
        buildTierCurated(
            prefix = "curated_7",
            titlePrefix = "Master",
            size = 7,
            difficulty = DifficultyTier.MASTER,
            preservedSeeds = masterSeeds,
            additionalEncoded = CampaignBoardBank.masterAdditional,
        )
    }

    private val grandmasterCurated: List<PuzzleBoard> by lazy {
        buildTierCurated(
            prefix = "curated_8",
            titlePrefix = "Grandmaster",
            size = 8,
            difficulty = DifficultyTier.GRANDMASTER,
            preservedSeeds = grandmasterSeeds,
            additionalEncoded = CampaignBoardBank.grandmasterAdditional,
        )
    }

    val curatedPuzzles: List<PuzzleBoard> by lazy {
        warmupCurated + standardCurated + masterCurated + grandmasterCurated
    }

    fun curatedByDifficulty(difficulty: DifficultyTier): List<PuzzleBoard> =
        when (difficulty) {
            DifficultyTier.WARMUP -> warmupCurated
            DifficultyTier.STANDARD -> standardCurated
            DifficultyTier.MASTER -> masterCurated
            DifficultyTier.GRANDMASTER -> grandmasterCurated
        }

    fun fallbackTemplateFor(difficulty: DifficultyTier, seed: Long): PuzzleBoard {
        val list = curatedByDifficulty(difficulty)
        val idx = ((seed and 0x7FFFFFFFL) % list.size).toInt()
        return list[idx]
    }

    val allTemplatesForVerification: List<PuzzleBoard> by lazy {
        listOf(tutorialBoard) + curatedPuzzles
    }
}
