package com.example.domain.model

enum class HighlightScope {
    ROW,
    COLUMN,
    REGION,
    CELL,
}

data class HintResult(
    val row: Int,
    val col: Int,
    val targetMark: CellMark,
    val explanation: String,
    val highlightScope: HighlightScope,
    val highlightIndex: Int,
    val clearCellIndices: Set<Int> = emptySet(),
    val batchEliminateIndices: Set<Int> = emptySet(),
    val applyTargetMark: Boolean = true,
)
