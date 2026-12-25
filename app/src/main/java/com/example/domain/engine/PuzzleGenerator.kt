package com.example.domain.engine

import com.example.domain.model.DifficultyTier
import com.example.domain.model.PuzzleBoard
import java.util.Random
import kotlin.math.abs

object PuzzleGenerator {

    private const val GENERATION_BUDGET_NS = 900_000_000L // 900ms ceiling (runs off main thread)
    private const val MAX_RECENT_FALLBACKS = 8
    private val recentFallbacksByTier = mutableMapOf<DifficultyTier, ArrayDeque<String>>()

    fun generatePuzzle(
        difficulty: DifficultyTier,
        seed: Long,
        id: String,
        title: String,
        isDaily: Boolean = false,
        dailyDateKey: String? = null,
    ): PuzzleBoard {
        val size = difficulty.size
        val random = Random(seed)
        val startNs = System.nanoTime()

        while (System.nanoTime() - startNs < GENERATION_BUDGET_NS) {
            val solution = placeNonAttackingCrowns(size, random) ?: continue
            val regions = growContiguousRegions(size, solution, random).toMutableList()

            // Try fast solution-guided border repair to lock uniqueness
            for (step in 0 until 20) {
                val solutions = PuzzleSolver.solveAll(size, regions, limit = 2)
                if (solutions.size == 1 && PuzzleSolver.areRegionsContiguous(size, regions)) {
                    return PuzzleBoard(
                        id = id,
                        size = size,
                        difficulty = difficulty,
                        regions = regions.toList(),
                        solution = solution,
                        title = title,
                        isDaily = isDaily,
                        dailyDateKey = dailyDateKey,
                        isCurated = false,
                    )
                }
                if (solutions.isEmpty()) break
                val alt = solutions.firstOrNull { it != solution } ?: break
                if (!repairBorderAgainstAltSolution(size, regions, solution, alt, random)) {
                    break
                }
                if (System.nanoTime() - startNs >= GENERATION_BUDGET_NS) break
            }
        }

        // Instant deterministic fallback using rotated/reflected/permuted verified template
        val template = if (isDaily) {
            SeededPuzzles.fallbackTemplateFor(difficulty, seed)
        } else {
            pickNonRepeatingFallback(difficulty, seed)
        }
        return transformVerifiedBoard(
            source = template,
            seed = seed,
            id = id,
            title = title,
            isDaily = isDaily,
            dailyDateKey = dailyDateKey,
        )
    }

    private fun pickNonRepeatingFallback(difficulty: DifficultyTier, seed: Long): PuzzleBoard {
        val pool = SeededPuzzles.curatedByDifficulty(difficulty)
        val startIdx = ((seed and 0x7FFFFFFFL) % pool.size).toInt()
        synchronized(recentFallbacksByTier) {
            val recent = recentFallbacksByTier.getOrPut(difficulty) { ArrayDeque() }
            var chosen = pool[startIdx]
            for (offset in pool.indices) {
                val candidate = pool[(startIdx + offset) % pool.size]
                if (candidate.id !in recent) {
                    chosen = candidate
                    break
                }
            }
            recent.addLast(chosen.id)
            while (recent.size > minOf(MAX_RECENT_FALLBACKS, pool.size - 1).coerceAtLeast(1)) {
                recent.removeFirst()
            }
            return chosen
        }
    }

    fun dailySeedForDate(dateKey: String): Long {
        var hash = -3750763034362895579L
        for (ch in dateKey) {
            hash = hash xor ch.code.toLong()
            hash *= 1099511628211L
        }
        return hash
    }

    fun difficultyForDate(dateKey: String): DifficultyTier {
        val parts = dateKey.split("-")
        if (parts.size != 3) return DifficultyTier.STANDARD
        val seed = dailySeedForDate(dateKey)
        val idx = ((seed ushr 16) % 4).toInt().let { if (it < 0) -it else it }
        return when (idx) {
            0 -> DifficultyTier.WARMUP
            1, 2 -> DifficultyTier.STANDARD
            else -> DifficultyTier.MASTER
        }
    }

    internal fun placeNonAttackingCrowns(size: Int, random: Random): List<Int>? {
        val cols = IntArray(size) { -1 }
        val usedCols = BooleanArray(size)

        fun backtrack(row: Int): Boolean {
            if (row == size) return true
            val candidates = (0 until size).shuffled(random)
            for (c in candidates) {
                if (usedCols[c]) continue
                if (row > 0 && abs(c - cols[row - 1]) <= 1) continue
                cols[row] = c
                usedCols[c] = true
                if (backtrack(row + 1)) return true
                usedCols[c] = false
                cols[row] = -1
            }
            return false
        }

        return if (backtrack(0)) cols.toList() else null
    }

    internal fun growContiguousRegions(
        size: Int,
        solution: List<Int>,
        random: Random,
    ): List<Int> {
        val grid = IntArray(size * size) { -1 }
        val regionCells = Array(size) { mutableListOf<Int>() }
        val frontiers = Array(size) { mutableSetOf<Int>() }

        for (r in 0 until size) {
            val idx = r * size + solution[r]
            grid[idx] = r
            regionCells[r].add(idx)
        }

        fun addNeighborsToFrontier(reg: Int, cellIdx: Int) {
            val r = cellIdx / size
            val c = cellIdx % size
            val dirs = intArrayOf(-1, 0, 1, 0, 0, -1, 0, 1)
            for (d in 0 until 4) {
                val nr = r + dirs[d * 2]
                val nc = c + dirs[d * 2 + 1]
                if (nr in 0 until size && nc in 0 until size) {
                    val nIdx = nr * size + nc
                    if (grid[nIdx] == -1) {
                        frontiers[reg].add(nIdx)
                    }
                }
            }
        }

        for (reg in 0 until size) {
            addNeighborsToFrontier(reg, regionCells[reg][0])
        }

        var assigned = size
        val total = size * size

        val weights = IntArray(size) { idx ->
            if (size >= 6) {
                // Balanced organic growth: avoid forcing trivial 1–2 cell giveaway regions
                when {
                    idx < 2 -> 2
                    idx < size / 2 + 1 -> 3
                    else -> 5
                }
            } else {
                when {
                    idx < 2 -> 1
                    idx < size / 2 + 1 -> 3
                    else -> 6
                }
            }
        }
        for (i in weights.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = weights[i]
            weights[i] = weights[j]
            weights[j] = tmp
        }

        while (assigned < total) {
            val activeRegs = (0 until size).filter { reg ->
                frontiers[reg].removeIf { grid[it] != -1 }
                frontiers[reg].isNotEmpty()
            }
            if (activeRegs.isEmpty()) break

            val totalWeight = activeRegs.sumOf { weights[it] }
            var pick = random.nextInt(totalWeight)
            var chosenReg = activeRegs.last()
            for (reg in activeRegs) {
                pick -= weights[reg]
                if (pick < 0) {
                    chosenReg = reg
                    break
                }
            }

            val frontierList = frontiers[chosenReg].toList()
            val chosenCell = frontierList[random.nextInt(frontierList.size)]
            grid[chosenCell] = chosenReg
            regionCells[chosenReg].add(chosenCell)
            frontiers[chosenReg].remove(chosenCell)
            addNeighborsToFrontier(chosenReg, chosenCell)
            assigned++
        }

        return grid.toList()
    }

    internal fun repairBorderAgainstAltSolution(
        size: Int,
        regions: MutableList<Int>,
        solution: List<Int>,
        altSolution: List<Int>,
        random: Random,
    ): Boolean {
        val diffRows = (0 until size).filter { r -> altSolution[r] != solution[r] }.shuffled(random)
        val dirs = intArrayOf(-1, 0, 1, 0, 0, -1, 0, 1)

        for (r in diffRows) {
            val altCol = altSolution[r]
            val idx = r * size + altCol
            val oldReg = regions[idx]

            // Never strip the last cell of oldReg
            val oldRegCells = regions.indices.filter { regions[it] == oldReg }
            if (oldRegCells.size <= 1) continue

            val neighborRegs = mutableSetOf<Int>()
            for (d in 0 until 4) {
                val nr = r + dirs[d * 2]
                val nc = altCol + dirs[d * 2 + 1]
                if (nr in 0 until size && nc in 0 until size) {
                    val nReg = regions[nr * size + nc]
                    if (nReg != oldReg) neighborRegs.add(nReg)
                }
            }
            if (neighborRegs.isEmpty()) continue

            // Check if oldReg remains 4-connected without idx
            val remaining = oldRegCells.filter { it != idx }.toSet()
            if (!isSubsetContiguous(size, remaining)) continue

            val targetReg = neighborRegs.shuffled(random).first()
            regions[idx] = targetReg
            return true
        }
        return false
    }

    private fun isSubsetContiguous(size: Int, cells: Set<Int>): Boolean {
        if (cells.isEmpty()) return false
        val visited = HashSet<Int>(cells.size)
        val queue = ArrayDeque<Int>()
        val start = cells.first()
        queue.add(start)
        visited.add(start)
        val dirs = intArrayOf(-1, 0, 1, 0, 0, -1, 0, 1)
        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            val r = curr / size
            val c = curr % size
            for (d in 0 until 4) {
                val nr = r + dirs[d * 2]
                val nc = c + dirs[d * 2 + 1]
                if (nr in 0 until size && nc in 0 until size) {
                    val nIdx = nr * size + nc
                    if (nIdx in cells && visited.add(nIdx)) {
                        queue.add(nIdx)
                    }
                }
            }
        }
        return visited.size == cells.size
    }

    fun transformVerifiedBoard(
        source: PuzzleBoard,
        seed: Long,
        id: String,
        title: String,
        isDaily: Boolean = false,
        dailyDateKey: String? = null,
    ): PuzzleBoard {
        val random = Random(seed)
        val n = source.size
        val rot = random.nextInt(4)
        val flipH = random.nextBoolean()
        val perm = (0 until n).shuffled(random)

        fun mapCoord(r: Int, c: Int): Pair<Int, Int> {
            val cc = if (flipH) n - 1 - c else c
            return when (rot) {
                0 -> r to cc
                1 -> cc to (n - 1 - r)
                2 -> (n - 1 - r) to (n - 1 - cc)
                else -> (n - 1 - cc) to r
            }
        }

        val newRegions = MutableList(n * n) { 0 }
        val newSolution = MutableList(n) { 0 }

        for (r in 0 until n) {
            for (c in 0 until n) {
                val (nr, nc) = mapCoord(r, c)
                newRegions[nr * n + nc] = perm[source.regions[r * n + c]]
            }
            val (sr, sc) = mapCoord(r, source.solution[r])
            newSolution[sr] = sc
        }

        return PuzzleBoard(
            id = id,
            size = n,
            difficulty = source.difficulty,
            regions = newRegions,
            solution = newSolution,
            title = title,
            isDaily = isDaily,
            dailyDateKey = dailyDateKey,
            isCurated = false,
        )
    }
}
