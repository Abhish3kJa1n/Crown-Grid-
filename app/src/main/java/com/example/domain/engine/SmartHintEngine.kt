package com.example.domain.engine

import com.example.domain.model.CellMark
import com.example.domain.model.HighlightScope
import com.example.domain.model.HintResult
import com.example.domain.model.PuzzleBoard
import kotlin.math.abs
import kotlin.math.max

object SmartHintEngine {

    fun computeNextHint(board: PuzzleBoard, manualMarks: List<CellMark>): HintResult? {
        val size = board.size
        val regions = board.regions
        val solution = board.solution
        val isEasyOrMedium = size <= 6

        // 1. Check if any placed Crown is incorrect against the unique solution.
        val wrongCrownIndices = mutableListOf<Int>()
        for (idx in manualMarks.indices) {
            if (manualMarks[idx] == CellMark.CROWN) {
                val r = idx / size
                val c = idx % size
                if (solution[r] != c) {
                    wrongCrownIndices.add(idx)
                }
            }
        }
        if (wrongCrownIndices.isNotEmpty()) {
            val primaryWrong = wrongCrownIndices.first()
            val wr = primaryWrong / size
            val wc = primaryWrong % size
            val wrongReg = regions[primaryWrong]

            if (isEasyOrMedium) {
                // On 4x4–6x6, convert the misplaced Crown to X without handing away the solution spot.
                return HintResult(
                    row = wr,
                    col = wc,
                    targetMark = CellMark.USER_X,
                    explanation = "Cleared misplaced Crown at Row ${wr + 1}, Column ${wc + 1} — Region ${wrongReg + 1}'s Crown belongs elsewhere.",
                    highlightScope = HighlightScope.REGION,
                    highlightIndex = wrongReg,
                    applyTargetMark = true,
                )
            }

            // On 7x7–8x8 deep grids, recover by moving that row's Crown to its valid spot.
            val targetCol = solution[wr]
            val targetReg = regions[wr * size + targetCol]
            val toClear = mutableSetOf(primaryWrong)
            for (otherWrong in wrongCrownIndices) {
                if (otherWrong == primaryWrong) continue
                val orow = otherWrong / size
                val ocol = otherWrong % size
                if (orow == wr || ocol == targetCol || regions[otherWrong] == targetReg ||
                    max(abs(orow - wr), abs(ocol - targetCol)) <= 1
                ) {
                    toClear.add(otherWrong)
                }
            }
            return HintResult(
                row = wr,
                col = targetCol,
                targetMark = CellMark.CROWN,
                explanation = "Moved misplaced Crown in Row ${wr + 1} to Column ${targetCol + 1} — the unique fit for Region ${targetReg + 1}.",
                highlightScope = HighlightScope.REGION,
                highlightIndex = targetReg,
                clearCellIndices = toClear,
                applyTargetMark = true,
            )
        }

        // 2. Build candidate matrix from valid placed Crowns + manual X marks
        val allowed = BooleanArray(size * size) { idx -> manualMarks[idx] != CellMark.USER_X }
        val rowPlaced = BooleanArray(size)
        val colPlaced = BooleanArray(size)
        val regionPlaced = BooleanArray(size)

        for (idx in manualMarks.indices) {
            if (manualMarks[idx] == CellMark.CROWN) {
                val r = idx / size
                val c = idx % size
                val reg = regions[idx]
                rowPlaced[r] = true
                colPlaced[c] = true
                regionPlaced[reg] = true
                eliminateForCrown(size, regions, allowed, r, c, reg)
            }
        }

        // If all rows already have valid Crowns, nothing left to hint
        if (rowPlaced.all { it }) return null

        // 3. Recover immediately if a user-placed X makes a Region / Row / Column impossible
        findBlockedSolutionRecovery(
            size = size,
            regions = regions,
            solution = solution,
            manualMarks = manualMarks,
            allowed = allowed,
            rowPlaced = rowPlaced,
            colPlaced = colPlaced,
            regionPlaced = regionPlaced,
            allowDirectCrown = !isEasyOrMedium,
        )?.let { return it }

        // 4. Teaching-first Batch-X eliminations (Line-Region Confinements & Shared-Attack Blocking)
        findBatchEliminationHint(
            size = size,
            regions = regions,
            manualMarks = manualMarks,
            allowed = allowed,
            rowPlaced = rowPlaced,
            colPlaced = colPlaced,
            regionPlaced = regionPlaced,
        )?.let { return it }

        // 5. Direct forced cell (1 candidate left): Spotlight-only on 4x4–6x6, Direct Crown on 7x7–8x8
        findDirectForcedCrown(
            size = size,
            regions = regions,
            manualMarks = manualMarks,
            allowed = allowed,
            rowPlaced = rowPlaced,
            colPlaced = colPlaced,
            regionPlaced = regionPlaced,
            viaEliminations = false,
            allowDirectCrown = !isEasyOrMedium,
        )?.let { return it }

        // 6. Propagate multi-step confinements in memory
        val simAllowed = allowed.copyOf()
        val simRowPlaced = rowPlaced.copyOf()
        val simColPlaced = colPlaced.copyOf()
        val simRegionPlaced = regionPlaced.copyOf()
        var stepUsedPropagation = false

        for (iteration in 0 until size * 4) {
            var changed = false

            for (reg in 0 until size) {
                if (simRegionPlaced[reg]) continue
                val candidates = regions.indices.filter { regions[it] == reg && simAllowed[it] }
                if (candidates.isEmpty()) continue

                val rows = candidates.map { it / size }.toSet()
                if (rows.size == 1) {
                    val r = rows.first()
                    for (c in 0 until size) {
                        val idx = r * size + c
                        if (simAllowed[idx] && regions[idx] != reg) {
                            simAllowed[idx] = false
                            changed = true
                            stepUsedPropagation = true
                        }
                    }
                }

                val cols = candidates.map { it % size }.toSet()
                if (cols.size == 1) {
                    val c = cols.first()
                    for (r in 0 until size) {
                        val idx = r * size + c
                        if (simAllowed[idx] && regions[idx] != reg) {
                            simAllowed[idx] = false
                            changed = true
                            stepUsedPropagation = true
                        }
                    }
                }
            }

            for (r in 0 until size) {
                if (simRowPlaced[r]) continue
                val candidates = (0 until size).map { r * size + it }.filter { simAllowed[it] }
                val regs = candidates.map { regions[it] }.toSet()
                if (regs.size == 1) {
                    val reg = regs.first()
                    for (idx in regions.indices) {
                        if (simAllowed[idx] && regions[idx] == reg && idx / size != r) {
                            simAllowed[idx] = false
                            changed = true
                            stepUsedPropagation = true
                        }
                    }
                }
            }

            for (c in 0 until size) {
                if (simColPlaced[c]) continue
                val candidates = (0 until size).map { it * size + c }.filter { simAllowed[it] }
                val regs = candidates.map { regions[it] }.toSet()
                if (regs.size == 1) {
                    val reg = regs.first()
                    for (idx in regions.indices) {
                        if (simAllowed[idx] && regions[idx] == reg && idx % size != c) {
                            simAllowed[idx] = false
                            changed = true
                            stepUsedPropagation = true
                        }
                    }
                }
            }

            findDirectForcedCrown(
                size = size,
                regions = regions,
                manualMarks = manualMarks,
                allowed = simAllowed,
                rowPlaced = simRowPlaced,
                colPlaced = simColPlaced,
                regionPlaced = simRegionPlaced,
                viaEliminations = stepUsedPropagation,
                allowDirectCrown = !isEasyOrMedium,
            )?.let { return it }

            if (!changed) break
        }

        // 7. If a subtle false USER_X blocked the true solution without emptying a scope, clear it
        val falseBlockedRow = (0 until size).firstOrNull { r ->
            !rowPlaced[r] && manualMarks[r * size + solution[r]] == CellMark.USER_X
        }
        if (falseBlockedRow != null) {
            val solCol = solution[falseBlockedRow]
            val solIdx = falseBlockedRow * size + solCol
            val solReg = regions[solIdx]
            return if (isEasyOrMedium) {
                HintResult(
                    row = falseBlockedRow,
                    col = solCol,
                    targetMark = CellMark.EMPTY,
                    explanation = "Cleared a false X at Row ${falseBlockedRow + 1}, Column ${solCol + 1} — re-examine Region ${solReg + 1}.",
                    highlightScope = HighlightScope.REGION,
                    highlightIndex = solReg,
                    clearCellIndices = setOf(solIdx),
                    applyTargetMark = false,
                )
            } else {
                HintResult(
                    row = falseBlockedRow,
                    col = solCol,
                    targetMark = CellMark.CROWN,
                    explanation = "Row ${falseBlockedRow + 1}, Column ${solCol + 1} was marked X, but chaining Region ${solReg + 1} proves it holds the Crown.",
                    highlightScope = HighlightScope.REGION,
                    highlightIndex = solReg,
                    applyTargetMark = true,
                )
            }
        }

        // 8. Deep-chain fallback: spotlight only on 4x4–6x6, direct Crown on 7x7–8x8
        var bestReg = -1
        var bestCandidateCount = Int.MAX_VALUE
        for (reg in 0 until size) {
            if (regionPlaced[reg]) continue
            val count = regions.indices.count { regions[it] == reg && allowed[it] }
            if (count in 1 until bestCandidateCount) {
                bestCandidateCount = count
                bestReg = reg
            }
        }

        val targetRow = if (bestReg >= 0) {
            (0 until size).firstOrNull { r -> !rowPlaced[r] && regions[r * size + solution[r]] == bestReg }
        } else {
            (0 until size).firstOrNull { !rowPlaced[it] }
        } ?: return null

        val targetCol = solution[targetRow]
        val targetIdx = targetRow * size + targetCol
        val targetReg = regions[targetIdx]

        return if (isEasyOrMedium) {
            HintResult(
                row = targetRow,
                col = targetCol,
                targetMark = CellMark.CROWN,
                explanation = "By chaining Row ${targetRow + 1} and Region ${targetReg + 1}, inspect the highlighted square.",
                highlightScope = HighlightScope.REGION,
                highlightIndex = targetReg,
                applyTargetMark = false,
            )
        } else {
            HintResult(
                row = targetRow,
                col = targetCol,
                targetMark = CellMark.CROWN,
                explanation = "By chaining Row ${targetRow + 1} and Region ${targetReg + 1} constraints, (${targetRow + 1}, ${targetCol + 1}) is the only consistent Crown.",
                highlightScope = HighlightScope.REGION,
                highlightIndex = targetReg,
                applyTargetMark = true,
            )
        }
    }

    private fun findBlockedSolutionRecovery(
        size: Int,
        regions: List<Int>,
        solution: List<Int>,
        manualMarks: List<CellMark>,
        allowed: BooleanArray,
        rowPlaced: BooleanArray,
        colPlaced: BooleanArray,
        regionPlaced: BooleanArray,
        allowDirectCrown: Boolean,
    ): HintResult? {
        for (reg in 0 until size) {
            if (regionPlaced[reg]) continue
            if (regions.indices.none { regions[it] == reg && allowed[it] }) {
                val solRow = (0 until size).firstOrNull { r ->
                    !rowPlaced[r] && regions[r * size + solution[r]] == reg
                } ?: continue
                val solCol = solution[solRow]
                val solIdx = solRow * size + solCol
                if (manualMarks[solIdx] == CellMark.USER_X) {
                    return if (allowDirectCrown) {
                        HintResult(
                            row = solRow,
                            col = solCol,
                            targetMark = CellMark.CROWN,
                            explanation = "Row ${solRow + 1}, Column ${solCol + 1} was marked X, blocking Region ${reg + 1}'s required Crown.",
                            highlightScope = HighlightScope.REGION,
                            highlightIndex = reg,
                            applyTargetMark = true,
                        )
                    } else {
                        HintResult(
                            row = solRow,
                            col = solCol,
                            targetMark = CellMark.EMPTY,
                            explanation = "Cleared a blocking X at Row ${solRow + 1}, Column ${solCol + 1} inside Region ${reg + 1}.",
                            highlightScope = HighlightScope.REGION,
                            highlightIndex = reg,
                            clearCellIndices = setOf(solIdx),
                            applyTargetMark = false,
                        )
                    }
                }
            }
        }

        for (r in 0 until size) {
            if (rowPlaced[r]) continue
            if ((0 until size).none { allowed[r * size + it] }) {
                val c = solution[r]
                val solIdx = r * size + c
                if (manualMarks[solIdx] == CellMark.USER_X) {
                    return if (allowDirectCrown) {
                        HintResult(
                            row = r,
                            col = c,
                            targetMark = CellMark.CROWN,
                            explanation = "Row ${r + 1}, Column ${c + 1} was marked X, blocking Row ${r + 1}'s required Crown.",
                            highlightScope = HighlightScope.ROW,
                            highlightIndex = r,
                            applyTargetMark = true,
                        )
                    } else {
                        HintResult(
                            row = r,
                            col = c,
                            targetMark = CellMark.EMPTY,
                            explanation = "Cleared a blocking X in Row ${r + 1}, Column ${c + 1}.",
                            highlightScope = HighlightScope.ROW,
                            highlightIndex = r,
                            clearCellIndices = setOf(solIdx),
                            applyTargetMark = false,
                        )
                    }
                }
            }
        }

        for (c in 0 until size) {
            if (colPlaced[c]) continue
            if ((0 until size).none { allowed[it * size + c] }) {
                val r = (0 until size).firstOrNull { !rowPlaced[it] && solution[it] == c } ?: continue
                val solIdx = r * size + c
                if (manualMarks[solIdx] == CellMark.USER_X) {
                    return if (allowDirectCrown) {
                        HintResult(
                            row = r,
                            col = c,
                            targetMark = CellMark.CROWN,
                            explanation = "Row ${r + 1}, Column ${c + 1} was marked X, blocking Column ${c + 1}'s required Crown.",
                            highlightScope = HighlightScope.COLUMN,
                            highlightIndex = c,
                            applyTargetMark = true,
                        )
                    } else {
                        HintResult(
                            row = r,
                            col = c,
                            targetMark = CellMark.EMPTY,
                            explanation = "Cleared a blocking X in Row ${r + 1}, Column ${c + 1}.",
                            highlightScope = HighlightScope.COLUMN,
                            highlightIndex = c,
                            clearCellIndices = setOf(solIdx),
                            applyTargetMark = false,
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findBatchEliminationHint(
        size: Int,
        regions: List<Int>,
        manualMarks: List<CellMark>,
        allowed: BooleanArray,
        rowPlaced: BooleanArray,
        colPlaced: BooleanArray,
        regionPlaced: BooleanArray,
    ): HintResult? {
        // A. Region confined to a single Row or Column
        for (reg in 0 until size) {
            if (regionPlaced[reg]) continue
            val candidates = regions.indices.filter { regions[it] == reg && allowed[it] }
            if (candidates.size < 2) continue

            val rows = candidates.map { it / size }.toSet()
            if (rows.size == 1) {
                val r = rows.first()
                val toMarkX = (0 until size)
                    .map { r * size + it }
                    .filter { idx -> regions[idx] != reg && allowed[idx] && manualMarks[idx] == CellMark.EMPTY }
                    .toSet()
                if (toMarkX.isNotEmpty()) {
                    val anchor = toMarkX.first()
                    return HintResult(
                        row = anchor / size,
                        col = anchor % size,
                        targetMark = CellMark.USER_X,
                        explanation = "Region ${reg + 1} is confined to Row ${r + 1}, eliminating ${toMarkX.size} cell${if (toMarkX.size == 1) "" else "s"} in Row ${r + 1}.",
                        highlightScope = HighlightScope.REGION,
                        highlightIndex = reg,
                        batchEliminateIndices = toMarkX,
                        applyTargetMark = true,
                    )
                }
            }

            val cols = candidates.map { it % size }.toSet()
            if (cols.size == 1) {
                val c = cols.first()
                val toMarkX = (0 until size)
                    .map { it * size + c }
                    .filter { idx -> regions[idx] != reg && allowed[idx] && manualMarks[idx] == CellMark.EMPTY }
                    .toSet()
                if (toMarkX.isNotEmpty()) {
                    val anchor = toMarkX.first()
                    return HintResult(
                        row = anchor / size,
                        col = anchor % size,
                        targetMark = CellMark.USER_X,
                        explanation = "Region ${reg + 1} is confined to Column ${c + 1}, eliminating ${toMarkX.size} cell${if (toMarkX.size == 1) "" else "s"} in Column ${c + 1}.",
                        highlightScope = HighlightScope.REGION,
                        highlightIndex = reg,
                        batchEliminateIndices = toMarkX,
                        applyTargetMark = true,
                    )
                }
            }
        }

        // B. Row confined to a single Region
        for (r in 0 until size) {
            if (rowPlaced[r]) continue
            val candidates = (0 until size).map { r * size + it }.filter { allowed[it] }
            if (candidates.size < 2) continue
            val regs = candidates.map { regions[it] }.toSet()
            if (regs.size == 1) {
                val reg = regs.first()
                val toMarkX = regions.indices
                    .filter { idx -> regions[idx] == reg && idx / size != r && allowed[idx] && manualMarks[idx] == CellMark.EMPTY }
                    .toSet()
                if (toMarkX.isNotEmpty()) {
                    val anchor = toMarkX.first()
                    return HintResult(
                        row = anchor / size,
                        col = anchor % size,
                        targetMark = CellMark.USER_X,
                        explanation = "Row ${r + 1}'s Crown must sit inside Region ${reg + 1}, clearing ${toMarkX.size} cell${if (toMarkX.size == 1) "" else "s"} in Region ${reg + 1}.",
                        highlightScope = HighlightScope.ROW,
                        highlightIndex = r,
                        batchEliminateIndices = toMarkX,
                        applyTargetMark = true,
                    )
                }
            }
        }

        // C. Column confined to a single Region
        for (c in 0 until size) {
            if (colPlaced[c]) continue
            val candidates = (0 until size).map { it * size + c }.filter { allowed[it] }
            if (candidates.size < 2) continue
            val regs = candidates.map { regions[it] }.toSet()
            if (regs.size == 1) {
                val reg = regs.first()
                val toMarkX = regions.indices
                    .filter { idx -> regions[idx] == reg && idx % size != c && allowed[idx] && manualMarks[idx] == CellMark.EMPTY }
                    .toSet()
                if (toMarkX.isNotEmpty()) {
                    val anchor = toMarkX.first()
                    return HintResult(
                        row = anchor / size,
                        col = anchor % size,
                        targetMark = CellMark.USER_X,
                        explanation = "Column ${c + 1}'s Crown must sit inside Region ${reg + 1}, clearing ${toMarkX.size} cell${if (toMarkX.size == 1) "" else "s"} in Region ${reg + 1}.",
                        highlightScope = HighlightScope.COLUMN,
                        highlightIndex = c,
                        batchEliminateIndices = toMarkX,
                        applyTargetMark = true,
                    )
                }
            }
        }

        // D. Shared-attack elimination: every candidate in an unplaced region attacks an EMPTY cell outside it
        for (reg in 0 until size) {
            if (regionPlaced[reg]) continue
            val candidates = regions.indices.filter { regions[it] == reg && allowed[it] }
            if (candidates.size !in 2..4) continue
            val toMarkX = mutableSetOf<Int>()
            for (idx in allowed.indices) {
                if (regions[idx] == reg || !allowed[idx] || manualMarks[idx] != CellMark.EMPTY) continue
                val rr = idx / size
                val cc = idx % size
                val attackedByAll = candidates.all { cand ->
                    val cr = cand / size
                    val ccand = cand % size
                    cr == rr || ccand == cc || max(abs(cr - rr), abs(ccand - cc)) <= 1
                }
                if (attackedByAll) {
                    toMarkX.add(idx)
                }
            }
            if (toMarkX.isNotEmpty()) {
                val anchor = toMarkX.first()
                return HintResult(
                    row = anchor / size,
                    col = anchor % size,
                    targetMark = CellMark.USER_X,
                    explanation = "Every remaining square in Region ${reg + 1} blocks ${toMarkX.size} cell${if (toMarkX.size == 1) "" else "s"} nearby.",
                    highlightScope = HighlightScope.REGION,
                    highlightIndex = reg,
                    batchEliminateIndices = toMarkX,
                    applyTargetMark = true,
                )
            }
        }

        return null
    }

    private fun eliminateForCrown(
        size: Int,
        regions: List<Int>,
        allowed: BooleanArray,
        r: Int,
        c: Int,
        reg: Int,
    ) {
        for (otherIdx in allowed.indices) {
            val rr = otherIdx / size
            val cc = otherIdx % size
            if (rr == r || cc == c || regions[otherIdx] == reg || max(abs(rr - r), abs(cc - c)) <= 1) {
                allowed[otherIdx] = false
            }
        }
    }

    private fun findDirectForcedCrown(
        size: Int,
        regions: List<Int>,
        manualMarks: List<CellMark>,
        allowed: BooleanArray,
        rowPlaced: BooleanArray,
        colPlaced: BooleanArray,
        regionPlaced: BooleanArray,
        viaEliminations: Boolean,
        allowDirectCrown: Boolean,
    ): HintResult? {
        for (reg in 0 until size) {
            if (regionPlaced[reg]) continue
            val candidates = regions.indices.filter { regions[it] == reg && allowed[it] }
            if (candidates.size == 1) {
                val target = candidates[0]
                val r = target / size
                val c = target % size
                if (allowDirectCrown) {
                    return HintResult(
                        row = r,
                        col = c,
                        targetMark = CellMark.CROWN,
                        explanation = if (viaEliminations) {
                            "Line-region eliminations narrow Region ${reg + 1} down to Row ${r + 1}, Column ${c + 1}."
                        } else {
                            "Region ${reg + 1} only has one valid cell left after row, column, and neighbor eliminations."
                        },
                        highlightScope = HighlightScope.REGION,
                        highlightIndex = reg,
                        applyTargetMark = true,
                    )
                }
                val emptyPeersInReg = regions.indices
                    .filter { regions[it] == reg && it != target && manualMarks[it] == CellMark.EMPTY && !allowed[it] }
                    .toSet()
                return HintResult(
                    row = r,
                    col = c,
                    targetMark = CellMark.CROWN,
                    explanation = "Region ${reg + 1} has only 1 legal cell left — tap the highlighted square twice for a Crown.",
                    highlightScope = HighlightScope.REGION,
                    highlightIndex = reg,
                    batchEliminateIndices = emptyPeersInReg,
                    applyTargetMark = false,
                )
            }
        }

        for (r in 0 until size) {
            if (rowPlaced[r]) continue
            val candidates = (0 until size).map { r * size + it }.filter { allowed[it] }
            if (candidates.size == 1) {
                val target = candidates[0]
                val c = target % size
                if (allowDirectCrown) {
                    return HintResult(
                        row = r,
                        col = c,
                        targetMark = CellMark.CROWN,
                        explanation = if (viaEliminations) {
                            "Region confinements lock Row ${r + 1}'s Crown to Column ${c + 1}."
                        } else {
                            "Row ${r + 1} only has one valid cell left after region and neighbor eliminations."
                        },
                        highlightScope = HighlightScope.ROW,
                        highlightIndex = r,
                        applyTargetMark = true,
                    )
                }
                val emptyPeersInRow = (0 until size)
                    .map { r * size + it }
                    .filter { it != target && manualMarks[it] == CellMark.EMPTY && !allowed[it] }
                    .toSet()
                return HintResult(
                    row = r,
                    col = c,
                    targetMark = CellMark.CROWN,
                    explanation = "Row ${r + 1} has only 1 valid square left — tap the highlighted square twice for a Crown.",
                    highlightScope = HighlightScope.ROW,
                    highlightIndex = r,
                    batchEliminateIndices = emptyPeersInRow,
                    applyTargetMark = false,
                )
            }
        }

        for (c in 0 until size) {
            if (colPlaced[c]) continue
            val candidates = (0 until size).map { it * size + c }.filter { allowed[it] }
            if (candidates.size == 1) {
                val target = candidates[0]
                val r = target / size
                if (allowDirectCrown) {
                    return HintResult(
                        row = r,
                        col = c,
                        targetMark = CellMark.CROWN,
                        explanation = if (viaEliminations) {
                            "Region confinements lock Column ${c + 1}'s Crown to Row ${r + 1}."
                        } else {
                            "Column ${c + 1} only has one valid cell left after region and neighbor eliminations."
                        },
                        highlightScope = HighlightScope.COLUMN,
                        highlightIndex = c,
                        applyTargetMark = true,
                    )
                }
                val emptyPeersInCol = (0 until size)
                    .map { it * size + c }
                    .filter { it != target && manualMarks[it] == CellMark.EMPTY && !allowed[it] }
                    .toSet()
                return HintResult(
                    row = r,
                    col = c,
                    targetMark = CellMark.CROWN,
                    explanation = "Column ${c + 1} has only 1 valid square left — tap the highlighted square twice for a Crown.",
                    highlightScope = HighlightScope.COLUMN,
                    highlightIndex = c,
                    batchEliminateIndices = emptyPeersInCol,
                    applyTargetMark = false,
                )
            }
        }

        return null
    }
}
