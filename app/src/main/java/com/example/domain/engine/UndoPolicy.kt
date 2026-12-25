package com.example.domain.engine

object UndoPolicy {
    const val EASY_UNDO_LIMIT = 5
    const val HARD_UNDO_LIMIT = 10
    const val REWARDED_UNDO_REFILL_AMOUNT = 5
    const val MAX_RESETS_PER_BOARD = 1

    /**
     * Returns null when the grid size has unlimited free Undos (4x4 tutorial/warmup),
     * otherwise the per-board free Undo cap (5 for 5x5–6x6, 10 for 7x7–8x8).
     */
    fun freeUndoQuotaForBoard(boardSize: Int): Int? = when {
        boardSize <= 4 -> null
        boardSize <= 6 -> EASY_UNDO_LIMIT
        else -> HARD_UNDO_LIMIT
    }
}
