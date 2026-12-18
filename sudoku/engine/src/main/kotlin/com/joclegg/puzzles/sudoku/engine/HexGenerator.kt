package com.joclegg.puzzles.sudoku.engine

import kotlin.random.Random

object HexGenerator {
    private const val FILL_BUDGET = 2000
    private val grid = Grid.HEX

    fun generate(seed: Long): Puzzle {
        val random = Random(seed)
        val solution = fill(random)
        val givens = solution.toMutableList()
        for (cell in solution.indices.toList().shuffled(random)) {
            givens[cell] = 0
            if (!solvesBySingles(givens)) {
                givens[cell] = solution[cell]
            }
        }
        return Puzzle(givens = givens, solution = solution)
    }

    fun solvesBySingles(givens: List<Int>): Boolean {
        val values = givens.toIntArray()
        var progress = true
        while (progress) {
            progress = false
            for (cell in values.indices) {
                if (values[cell] != 0) {
                    continue
                }
                val mask = candidates(values, cell)
                if (Integer.bitCount(mask) == 1) {
                    values[cell] = singleDigit(mask)
                    progress = true
                }
            }
            for (house in grid.houses) {
                for (digit in grid.digits) {
                    if (house.any { values[it] == digit }) {
                        continue
                    }
                    val spots = house.filter { values[it] == 0 && candidates(values, it) and digitBit(digit) != 0 }
                    if (spots.size == 1 && house.size == grid.size) {
                        values[spots[0]] = digit
                        progress = true
                    }
                }
            }
        }
        return values.all { it != 0 }
    }

    private fun candidates(
        values: IntArray,
        cell: Int,
    ): Int {
        var mask = grid.allDigits
        for (peer in grid.peers[cell]) {
            mask = mask and digitBit(values[peer]).inv()
        }
        return mask
    }

    private fun fill(random: Random): List<Int> {
        while (true) {
            val values = IntArray(grid.cells)
            val budget = intArrayOf(FILL_BUDGET)
            if (fillFrom(values, 0, random, budget)) {
                return values.toList()
            }
        }
    }

    private fun fillFrom(
        values: IntArray,
        cell: Int,
        random: Random,
        budget: IntArray,
    ): Boolean {
        if (cell == values.size) {
            return true
        }
        val mask = candidates(values, cell)
        for (digit in (1..7).toList().shuffled(random)) {
            if (mask and digitBit(digit) == 0) {
                continue
            }
            if (budget[0] <= 0) {
                return false
            }
            budget[0]--
            values[cell] = digit
            if (fillFrom(values, cell + 1, random, budget)) {
                return true
            }
            values[cell] = 0
        }
        return false
    }
}
