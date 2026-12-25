package com.example.domain.model

data class PuzzleBoard(
    val id: String,
    val size: Int,
    val difficulty: DifficultyTier,
    val regions: List<Int>,
    val solution: List<Int>,
    val title: String,
    val isDaily: Boolean = false,
    val dailyDateKey: String? = null,
    val isCurated: Boolean = false,
) {
    fun regionAt(row: Int, col: Int): Int = regions[row * size + col]

    fun isSolutionCrown(row: Int, col: Int): Boolean = solution[row] == col
}
