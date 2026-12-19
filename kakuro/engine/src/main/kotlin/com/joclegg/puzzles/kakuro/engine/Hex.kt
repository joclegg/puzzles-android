package com.joclegg.puzzles.kakuro.engine

import kotlin.random.Random

const val HEX_SIZE = 7
const val HEX_COLUMNS = 8
const val HEX_SHAPE = "h"
const val HEX_EASY_SIZE = 5
const val HEX_HARD_SIZE = 9
val HEX_SIZES = listOf(HEX_EASY_SIZE, HEX_SIZE, HEX_HARD_SIZE)
val HEX_EXTRA_GIVENS: Map<Int, Int> = mapOf(HEX_EASY_SIZE to 12, HEX_SIZE to 5, HEX_HARD_SIZE to 0)

object Hex {
    private const val FILL_BUDGET = 2000
    private const val LAYOUT =
        "00000000011111000111111001111110011111100111111001100110011011100111111001111110011111100111110000000000"
    private val STEPS = listOf(0 to 1, 1 to 0, 1 to -1)
    private val DIRECTIONS = listOf(RunDirection.ACROSS, RunDirection.DOWN_RIGHT, RunDirection.DOWN_LEFT)
    private val DIGITS = (1..MAX_DIGIT).toList()

    fun runs(
        size: Int,
        solution: List<Int>,
    ): List<Run> {
        val isWhite = solution.map { it != 0 }
        val result = mutableListOf<Run>()
        STEPS.forEachIndexed { index, (rowStep, axialStep) ->
            for (cell in isWhite.indices) {
                val row = cell / size
                val axial = cell % size - Math.floorDiv(row, 2)
                val before = cellAt(size, isWhite.size, row - rowStep, axial - axialStep)
                if (!isWhite[cell] || (before != -1 && isWhite[before])) {
                    continue
                }
                val cells = mutableListOf<Int>()
                var next = cell
                while (next != -1 && isWhite[next]) {
                    cells += next
                    next = cellAt(size, isWhite.size, row + cells.size * rowStep, axial + cells.size * axialStep)
                }
                if (cells.size > 1) {
                    result += Run(cells, cells.sumOf { solution[it] }, index == 0, before, DIRECTIONS[index])
                }
            }
        }
        return result
    }

    fun generate(
        size: Int,
        seed: Long,
    ): Puzzle {
        val random = Random(seed)
        val isWhite = LAYOUT.map { it == '1' }
        val shape =
            isWhite.map {
                if (it) {
                    1
                } else {
                    0
                }
            }
        val runs = runs(HEX_COLUMNS, shape)
        val runsOf = List(isWhite.size) { cell -> runs.filter { cell in it.cells }.map { it.cells } }
        val whites = isWhite.indices.filter { isWhite[it] }
        var solution: List<Int>? = null
        while (solution == null) {
            solution = fill(MutableList(isWhite.size) { 0 }, 0, whites, runsOf, random, intArrayOf(FILL_BUDGET))
        }
        val filled = solution
        val sums = runs.associate { run -> run.cells to run.cells.sumOf { filled[it] } }
        var givens = whites.toSet()
        for (cell in whites.shuffled(random)) {
            val fewer = givens - cell
            val start =
                isWhite.indices.map {
                    if (it in fewer) {
                        filled[it]
                    } else {
                        0
                    }
                }
            if (solve(start, whites, sums, runsOf) == filled) {
                givens = fewer
            }
        }
        val hidden = whites.filter { it !in givens }
        givens = givens + hidden.shuffled(random).take(HEX_EXTRA_GIVENS.getValue(size))
        return Puzzle(HEX_COLUMNS, filled, givens, hex = true)
    }

    private fun cellAt(
        size: Int,
        count: Int,
        row: Int,
        axial: Int,
    ): Int {
        val col = axial + Math.floorDiv(row, 2)
        return if (row < 0 || row >= count / size || col < 0 || col >= size) {
            -1
        } else {
            row * size + col
        }
    }

    private fun fill(
        values: MutableList<Int>,
        index: Int,
        whites: List<Int>,
        runsOf: List<List<List<Int>>>,
        random: Random,
        budget: IntArray,
    ): List<Int>? {
        budget[0]--
        if (index == whites.size) {
            return values
        }
        val cell = whites[index]
        for (digit in DIGITS.shuffled(random)) {
            if (budget[0] < 0) {
                return null
            }
            if (runsOf[cell].all { cells -> cells.none { values[it] == digit } }) {
                values[cell] = digit
                fill(values, index + 1, whites, runsOf, random, budget)?.let { return it }
                values[cell] = 0
            }
        }
        return null
    }

    private fun fits(
        values: List<Int>,
        cells: List<Int>,
        sum: Int,
        cell: Int,
        digit: Int,
    ): Boolean {
        var total = digit
        val used = mutableSetOf(digit)
        var missing = 0
        for (other in cells) {
            when {
                other == cell -> {
                    continue
                }

                values[other] == 0 -> {
                    missing++
                }

                !used.add(values[other]) -> {
                    return false
                }

                else -> {
                    total += values[other]
                }
            }
        }
        val free = DIGITS.filter { it !in used }
        val low = free.take(missing).sum()
        val high = free.takeLast(missing).sum()
        return total + low <= sum && total + high >= sum
    }

    private fun solve(
        start: List<Int>,
        whites: List<Int>,
        sums: Map<List<Int>, Int>,
        runsOf: List<List<List<Int>>>,
    ): List<Int>? {
        val values = start.toMutableList()
        var progress = true
        while (progress) {
            progress = false
            for (cell in whites) {
                if (values[cell] != 0) {
                    continue
                }
                val options =
                    DIGITS.filter { digit ->
                        runsOf[cell].all { cells -> fits(values, cells, sums.getValue(cells), cell, digit) }
                    }
                if (options.isEmpty()) {
                    return null
                }
                if (options.size == 1) {
                    values[cell] = options[0]
                    progress = true
                }
            }
        }
        return values.takeIf { whites.all { values[it] != 0 } }
    }
}
