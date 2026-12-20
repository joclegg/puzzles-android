package com.joclegg.puzzles.crossword.engine

val SIZES = listOf(11, 13, 15, 4, 5, 6)

val SQUARE_SIZES = listOf(11, 13, 15)

val HEX_SIZES = listOf(4, 5, 6)

const val BLOCK = '#'

const val EMPTY = '.'

const val HEX_PREFIX = "h"

enum class Direction {
    ACROSS,
    DOWN,
    DOWN_LEFT,
}

data class Word(
    val number: Int,
    val direction: Direction,
    val cells: List<Int>,
) {
    val length: Int get() = cells.size

    val isAcross: Boolean get() = direction == Direction.ACROSS
}

data class Coord(
    val row: Int,
    val column: Int,
)

data class Puzzle(
    val size: Int,
    val solution: String,
    val isHex: Boolean = false,
) {
    val isWhite: List<Boolean> = solution.map { it != BLOCK }

    val directions: List<Direction> =
        if (isHex) {
            Direction.entries
        } else {
            listOf(Direction.ACROSS, Direction.DOWN)
        }

    val coords: List<Coord> by lazy {
        if (isHex) {
            hexCells(size).map { (q, r) -> Coord(r + size, 2 * q + r + 2 * size) }
        } else {
            solution.indices.map { Coord(it / size, it % size) }
        }
    }

    private val next: Map<Direction, List<Int>> by lazy { directions.associateWith { direction -> steps(direction, 1) } }

    private val previous: Map<Direction, List<Int>> by lazy { directions.associateWith { direction -> steps(direction, -1) } }

    val numbers: Map<Int, Int> by lazy { findNumbers() }

    val words: List<Word> by lazy { directions.flatMap { findWords(it) } }

    val across: List<Word> by lazy { words.filter { it.direction == Direction.ACROSS } }

    val down: List<Word> by lazy { words.filter { it.direction == Direction.DOWN } }

    private val wordOf: Map<Pair<Int, Direction>, Word> by lazy {
        words.flatMap { word -> word.cells.map { (it to word.direction) to word } }.toMap()
    }

    fun wordsIn(direction: Direction): List<Word> = words.filter { it.direction == direction }

    fun wordAt(
        cell: Int,
        direction: Direction,
    ): Word? = wordOf[cell to direction]

    fun wordAt(
        cell: Int,
        isAcross: Boolean,
    ): Word? =
        if (isAcross) {
            wordAt(cell, Direction.ACROSS)
        } else {
            wordAt(cell, Direction.DOWN)
        }

    fun step(
        cell: Int,
        direction: Direction,
        by: Int,
    ): Int? {
        val line =
            if (by > 0) {
                next[direction]
            } else {
                previous[direction]
            }
        return line?.get(cell)?.takeIf { it >= 0 }
    }

    fun encode() =
        if (isHex) {
            "$HEX_PREFIX$size;$solution"
        } else {
            "$size;$solution"
        }

    private val minLength: Int
        get() =
            if (isHex) {
                HEX_MIN_WORD
            } else {
                SQUARE_MIN_WORD
            }

    private fun steps(
        direction: Direction,
        by: Int,
    ): List<Int> {
        val index = coords.withIndex().associate { (cell, coord) -> coord to cell }
        val (dRow, dColumn) =
            if (isHex) {
                when (direction) {
                    Direction.ACROSS -> 0 to 2
                    Direction.DOWN -> 1 to 1
                    Direction.DOWN_LEFT -> 1 to -1
                }
            } else {
                when (direction) {
                    Direction.ACROSS -> 0 to 1
                    else -> 1 to 0
                }
            }
        return coords.map { coord ->
            val target = Coord(coord.row + dRow * by, coord.column + dColumn * by)
            if (!isHex && (target.column !in 0 until size || target.row !in 0 until size)) {
                -1
            } else {
                index[target] ?: -1
            }
        }
    }

    private fun run(
        start: Int,
        direction: Direction,
    ): List<Int> {
        val cells = mutableListOf<Int>()
        var cell: Int? = start
        while (cell != null && isWhite[cell]) {
            cells += cell
            cell = step(cell, direction, 1)
        }
        return cells
    }

    private fun startsWord(
        cell: Int,
        direction: Direction,
    ): Boolean {
        if (!isWhite[cell]) {
            return false
        }
        val before = step(cell, direction, -1)
        if (before != null && isWhite[before]) {
            return false
        }
        return run(cell, direction).size >= minLength
    }

    private fun findNumbers(): Map<Int, Int> {
        val found = linkedMapOf<Int, Int>()
        for (cell in solution.indices) {
            if (directions.any { startsWord(cell, it) }) {
                found[cell] = found.size + 1
            }
        }
        return found
    }

    private fun findWords(direction: Direction): List<Word> =
        numbers.filterKeys { startsWord(it, direction) }.map { (start, number) -> Word(number, direction, run(start, direction)) }

    companion object {
        private const val SQUARE_MIN_WORD = 2
        private const val HEX_MIN_WORD = 3

        fun decode(text: String): Puzzle {
            val (head, solution) = text.trim().split(';')
            val isHex = head.startsWith(HEX_PREFIX)
            return Puzzle(head.removePrefix(HEX_PREFIX).toInt(), solution.uppercase(), isHex)
        }
    }
}

fun hexCells(radius: Int): List<Pair<Int, Int>> =
    (-radius..radius).flatMap { r ->
        (maxOf(-radius, -radius - r)..minOf(radius, radius - r)).map { q -> q to r }
    }

fun enumeration(word: Word) = "(${word.length})"

class Clues(
    private val clues: Map<String, String>,
) {
    fun clueFor(answer: String): String = clues[answer].orEmpty()

    companion object {
        fun parse(text: String): Clues =
            Clues(
                text
                    .lines()
                    .filter { ';' in it }
                    .associate { line -> line.substringBefore(';').trim().uppercase() to line.substringAfter(';').trim() },
            )
    }
}
