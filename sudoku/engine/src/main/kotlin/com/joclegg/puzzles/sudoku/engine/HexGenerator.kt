package com.joclegg.puzzles.sudoku.engine

import kotlin.random.Random

object HexGenerator {
    private const val FILL_BUDGET = 2000
    private val grid = Grid.HEX

    val LEVELS = listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)

    private val EXTRA_GIVENS = mapOf(Difficulty.EASY to 10, Difficulty.MEDIUM to 4)

    private val CAGE_SIZE = mapOf(Difficulty.EASY to 2, Difficulty.MEDIUM to 3, Difficulty.HARD to 4)

    val adjacent: List<List<Int>> by lazy {
        val result = List(grid.cells) { mutableSetOf<Int>() }
        for (line in grid.houses.filter { house -> grid.boxes.none { it.contentEquals(house) } }) {
            for (index in 1 until line.size) {
                result[line[index]].add(line[index - 1])
                result[line[index - 1]].add(line[index])
            }
        }
        result.map { it.sorted() }
    }

    fun generate(
        seed: Long,
        difficulty: Difficulty = Difficulty.HARD,
    ): Puzzle {
        val random = Random(seed)
        val solution = fill(random)
        val givens = solution.toMutableList()
        for (cell in solution.indices.toList().shuffled(random)) {
            givens[cell] = 0
            if (!solvesBySingles(givens)) {
                givens[cell] = solution[cell]
            }
        }
        val empty = givens.indices.filter { givens[it] == 0 }
        for (cell in empty.shuffled(random).take(EXTRA_GIVENS[difficulty] ?: 0)) {
            givens[cell] = solution[cell]
        }
        return Puzzle(givens = givens, solution = solution)
    }

    fun generateKiller(
        seed: Long,
        difficulty: Difficulty,
    ): Puzzle {
        val random = Random(seed)
        val solution = fill(random)
        val cells = solution.indices.toList()
        val cageOf = IntArray(cells.size) { -1 }
        val groups = mutableListOf<MutableList<Int>>()
        val maxSize = CAGE_SIZE[difficulty] ?: 2
        for (start in cells.shuffled(random)) {
            if (cageOf[start] != -1) {
                continue
            }
            val group = mutableListOf(start)
            cageOf[start] = groups.size
            while (group.size < maxSize) {
                val options =
                    group
                        .flatMap { adjacent[it] }
                        .distinct()
                        .filter { cell -> cageOf[cell] == -1 && group.all { solution[it] != solution[cell] } }
                        .sorted()
                if (options.isEmpty()) {
                    break
                }
                val pick = options[random.nextInt(options.size)]
                group.add(pick)
                cageOf[pick] = groups.size
            }
            groups.add(group)
        }
        val cages = groups.map { group -> Cage(group.sorted(), group.sumOf { solution[it] }) }
        val givens = MutableList(cells.size) { 0 }
        for (cell in cells.shuffled(random)) {
            if (Solver(givens, cages).countSolutions() == 1) {
                break
            }
            givens[cell] = solution[cell]
        }
        return Puzzle(givens = givens, solution = solution, cages = cages)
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
