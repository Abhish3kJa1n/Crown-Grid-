package com.example.domain.engine

import com.example.domain.model.CellMark
import com.example.domain.model.PuzzleBoard
import kotlin.math.abs
import kotlin.math.max

object ConflictDetector {

    fun findConflictingCells(
        size: Int,
        regions: List<Int>,
        manualMarks: List<CellMark>,
    ): Set<Int> {
        val crownPositions = mutableListOf<Pair<Int, Int>>()
        for (idx in manualMarks.indices) {
            if (manualMarks[idx] == CellMark.CROWN) {
                crownPositions.add((idx / size) to (idx % size))
            }
        }
        if (crownPositions.size < 2) return emptySet()

        val conflicts = mutableSetOf<Int>()
        for (i in 0 until crownPositions.size) {
            val (r1, c1) = crownPositions[i]
            val idx1 = r1 * size + c1
            val reg1 = regions[idx1]
            for (j in i + 1 until crownPositions.size) {
                val (r2, c2) = crownPositions[j]
                val idx2 = r2 * size + c2
                val reg2 = regions[idx2]
                val sameRow = r1 == r2
                val sameCol = c1 == c2
                val sameRegion = reg1 == reg2
                val adjacent = max(abs(r1 - r2), abs(c1 - c2)) <= 1
                if (sameRow || sameCol || sameRegion || adjacent) {
                    conflicts.add(idx1)
                    conflicts.add(idx2)
                }
            }
        }
        return conflicts
    }

    fun computeAutoXIndices(
        size: Int,
        regions: List<Int>,
        manualMarks: List<CellMark>,
    ): Set<Int> {
        val conflicts = findConflictingCells(size, regions, manualMarks)
        val autoX = mutableSetOf<Int>()
        for (idx in manualMarks.indices) {
            if (manualMarks[idx] != CellMark.CROWN || idx in conflicts) continue
            val r = idx / size
            val c = idx % size
            val reg = regions[idx]

            // Same row and column
            for (k in 0 until size) {
                val rowIdx = r * size + k
                if (manualMarks[rowIdx] != CellMark.CROWN) autoX.add(rowIdx)
                val colIdx = k * size + c
                if (manualMarks[colIdx] != CellMark.CROWN) autoX.add(colIdx)
            }

            // Same region
            for (cellIdx in regions.indices) {
                if (regions[cellIdx] == reg && manualMarks[cellIdx] != CellMark.CROWN) {
                    autoX.add(cellIdx)
                }
            }

            // 8 adjacent neighbors
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until size && nc in 0 until size) {
                        val nIdx = nr * size + nc
                        if (manualMarks[nIdx] != CellMark.CROWN) {
                            autoX.add(nIdx)
                        }
                    }
                }
            }
        }
        return autoX
    }

    fun isBoardSolved(board: PuzzleBoard, manualMarks: List<CellMark>): Boolean {
        val crownCount = manualMarks.count { it == CellMark.CROWN }
        if (crownCount != board.size) return false
        return findConflictingCells(board.size, board.regions, manualMarks).isEmpty()
    }
}
