package com.example.domain.engine

import kotlin.math.abs
import kotlin.math.max

object PuzzleSolver {

    fun areRegionsContiguous(size: Int, regions: List<Int>): Boolean {
        if (regions.size != size * size) return false
        val cellsByRegion = Array(size) { mutableListOf<Int>() }
        for (idx in regions.indices) {
            val reg = regions[idx]
            if (reg !in 0 until size) return false
            cellsByRegion[reg].add(idx)
        }
        val visited = BooleanArray(size * size)
        val queue = ArrayDeque<Int>()
        for (reg in 0 until size) {
            val cells = cellsByRegion[reg]
            if (cells.isEmpty()) return false
            queue.clear()
            val start = cells[0]
            queue.add(start)
            visited[start] = true
            var count = 0
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                count++
                val r = curr / size
                val c = curr % size
                val neighbors = listOf(
                    (r - 1) to c,
                    (r + 1) to c,
                    r to (c - 1),
                    r to (c + 1),
                )
                for ((nr, nc) in neighbors) {
                    if (nr in 0 until size && nc in 0 until size) {
                        val nIdx = nr * size + nc
                        if (!visited[nIdx] && regions[nIdx] == reg) {
                            visited[nIdx] = true
                            queue.add(nIdx)
                        }
                    }
                }
            }
            if (count != cells.size) return false
        }
        return true
    }

    fun hasUniqueSolution(size: Int, regions: List<Int>): Boolean {
        return solveAll(size, regions, limit = 2).size == 1
    }

    fun solveUnique(size: Int, regions: List<Int>): List<Int>? {
        val solutions = solveAll(size, regions, limit = 2)
        return if (solutions.size == 1) solutions[0] else null
    }

    fun solveAll(size: Int, regions: List<Int>, limit: Int = 2): List<List<Int>> {
        if (regions.size != size * size) return emptyList()
        val initialState = SolverState(
            size = size,
            regions = regions,
            allowed = BooleanArray(size * size) { true },
            rowCrownCol = IntArray(size) { -1 },
            colPlaced = BooleanArray(size),
            regionPlaced = BooleanArray(size),
        )
        val results = mutableListOf<List<Int>>()
        search(initialState, limit, results)
        return results
    }

    private class SolverState(
        val size: Int,
        val regions: List<Int>,
        val allowed: BooleanArray,
        val rowCrownCol: IntArray,
        val colPlaced: BooleanArray,
        val regionPlaced: BooleanArray,
    ) {
        fun copy(): SolverState = SolverState(
            size = size,
            regions = regions,
            allowed = allowed.copyOf(),
            rowCrownCol = rowCrownCol.copyOf(),
            colPlaced = colPlaced.copyOf(),
            regionPlaced = regionPlaced.copyOf(),
        )

        fun place(r: Int, c: Int): Boolean {
            val reg = regions[r * size + c]
            if (rowCrownCol[r] != -1) return rowCrownCol[r] == c
            if (colPlaced[c] || regionPlaced[reg]) return false
            if (!allowed[r * size + c]) return false

            rowCrownCol[r] = c
            colPlaced[c] = true
            regionPlaced[reg] = true

            for (idx in 0 until size * size) {
                if (!allowed[idx]) continue
                val rr = idx / size
                val cc = idx % size
                if (rr == r && cc == c) continue
                if (rr == r || cc == c || regions[idx] == reg || max(abs(rr - r), abs(cc - c)) <= 1) {
                    allowed[idx] = false
                }
            }
            return true
        }

        fun propagate(): Boolean {
            var changed = true
            while (changed) {
                changed = false

                // 1. Check rows and naked singles in rows
                for (r in 0 until size) {
                    if (rowCrownCol[r] != -1) continue
                    var count = 0
                    var lastCol = -1
                    var commonReg = -2
                    for (c in 0 until size) {
                        val idx = r * size + c
                        if (allowed[idx]) {
                            count++
                            lastCol = c
                            val reg = regions[idx]
                            commonReg = if (commonReg == -2) reg else if (commonReg == reg) reg else -1
                        }
                    }
                    if (count == 0) return false
                    if (count == 1) {
                        if (!place(r, lastCol)) return false
                        changed = true
                        continue
                    }
                    if (commonReg >= 0) {
                        for (idx in 0 until size * size) {
                            if (allowed[idx] && regions[idx] == commonReg && idx / size != r) {
                                allowed[idx] = false
                                changed = true
                            }
                        }
                    }
                }

                // 2. Check columns and naked singles in columns
                for (c in 0 until size) {
                    if (colPlaced[c]) continue
                    var count = 0
                    var lastRow = -1
                    var commonReg = -2
                    for (r in 0 until size) {
                        val idx = r * size + c
                        if (allowed[idx]) {
                            count++
                            lastRow = r
                            val reg = regions[idx]
                            commonReg = if (commonReg == -2) reg else if (commonReg == reg) reg else -1
                        }
                    }
                    if (count == 0) return false
                    if (count == 1) {
                        if (!place(lastRow, c)) return false
                        changed = true
                        continue
                    }
                    if (commonReg >= 0) {
                        for (idx in 0 until size * size) {
                            if (allowed[idx] && regions[idx] == commonReg && idx % size != c) {
                                allowed[idx] = false
                                changed = true
                            }
                        }
                    }
                }

                // 3. Check regions, naked singles, and pointing rows/cols
                for (reg in 0 until size) {
                    if (regionPlaced[reg]) continue
                    var count = 0
                    var lastIdx = -1
                    var commonRow = -2
                    var commonCol = -2
                    for (idx in 0 until size * size) {
                        if (regions[idx] == reg && allowed[idx]) {
                            count++
                            lastIdx = idx
                            val r = idx / size
                            val c = idx % size
                            commonRow = if (commonRow == -2) r else if (commonRow == r) r else -1
                            commonCol = if (commonCol == -2) c else if (commonCol == c) c else -1
                        }
                    }
                    if (count == 0) return false
                    if (count == 1) {
                        if (!place(lastIdx / size, lastIdx % size)) return false
                        changed = true
                        continue
                    }
                    if (commonRow >= 0) {
                        for (c in 0 until size) {
                            val idx = commonRow * size + c
                            if (allowed[idx] && regions[idx] != reg) {
                                allowed[idx] = false
                                changed = true
                            }
                        }
                    }
                    if (commonCol >= 0) {
                        for (r in 0 until size) {
                            val idx = r * size + commonCol
                            if (allowed[idx] && regions[idx] != reg) {
                                allowed[idx] = false
                                changed = true
                            }
                        }
                    }
                }
            }
            return true
        }
    }

    private fun search(state: SolverState, limit: Int, results: MutableList<List<Int>>) {
        if (results.size >= limit) return
        if (!state.propagate()) return

        // Find unplaced row with Minimum Remaining Values (MRV)
        var bestRow = -1
        var bestCount = Int.MAX_VALUE
        for (r in 0 until state.size) {
            if (state.rowCrownCol[r] != -1) continue
            var count = 0
            for (c in 0 until state.size) {
                if (state.allowed[r * state.size + c]) count++
            }
            if (count == 0) return
            if (count < bestCount) {
                bestCount = count
                bestRow = r
                if (count == 2) break
            }
        }

        if (bestRow == -1) {
            // All rows placed
            results.add(state.rowCrownCol.toList())
            return
        }

        for (c in 0 until state.size) {
            if (!state.allowed[bestRow * state.size + c]) continue
            val next = state.copy()
            if (next.place(bestRow, c)) {
                search(next, limit, results)
                if (results.size >= limit) return
            }
        }
    }
}
