package com.joclegg.puzzles.sightlines.engine

import java.util.concurrent.ConcurrentHashMap

enum class Dot(
    val code: Char,
) {
    EMPTY('.'),
    BLUE('B'),
    RED('R'),
    ;

    val next: Dot
        get() =
            when (this) {
                EMPTY -> BLUE
                BLUE -> RED
                RED -> EMPTY
            }

    companion object {
        fun of(code: Char) = entries.first { it.code == code }
    }
}

const val HEX_SIZE = 10
const val HEX_COLUMNS = 7
const val HEX_ROWS = 12
private const val HEX_SHAPE = "h"

const val HEX_EASY_SIZE = 11
const val HEX_HARD_SIZE = 12
val HEX_DIMENSIONS: Map<Int, Pair<Int, Int>> =
    mapOf(
        HEX_EASY_SIZE to (5 to 8),
        HEX_SIZE to (HEX_COLUMNS to 12),
        HEX_HARD_SIZE to (9 to 14),
    )
val HEX_SIZES = listOf(HEX_EASY_SIZE, HEX_SIZE, HEX_HARD_SIZE)
val SQUARE_SIZES = (4..9).toList()
val SIZES = SQUARE_SIZES + HEX_SIZE + HEX_EASY_SIZE + HEX_HARD_SIZE

enum class Direction(
    val rowStep: Int,
    val colStep: Int,
) {
    UP(-1, 0),
    DOWN(1, 0),
    LEFT(0, -1),
    RIGHT(0, 1),
    HEX_EAST(0, 1),
    HEX_WEST(0, -1),
    HEX_SOUTH_EAST(1, 0),
    HEX_NORTH_WEST(-1, 0),
    HEX_NORTH_EAST(-1, 1),
    HEX_SOUTH_WEST(1, -1),
    ;

    companion object {
        val SQUARE = listOf(UP, DOWN, LEFT, RIGHT)
        val HEX = listOf(HEX_EAST, HEX_WEST, HEX_SOUTH_EAST, HEX_NORTH_WEST, HEX_NORTH_EAST, HEX_SOUTH_WEST)
    }
}

data class Grid(
    val size: Int,
    val dots: List<Dot>,
    val hex: Boolean = false,
) {
    init {
        require(dots.size % size == 0 && (hex || dots.size == size * size)) { "A grid needs size x size dots" }
    }

    val directions: List<Direction>
        get() =
            if (hex) {
                Direction.HEX
            } else {
                Direction.SQUARE
            }

    val isFull: Boolean get() = Dot.EMPTY !in dots

    fun with(
        cell: Int,
        dot: Dot,
    ) = copy(dots = dots.toMutableList().also { it[cell] = dot })

    fun ray(
        cell: Int,
        direction: Direction,
    ): List<Int> = RAYS.getOrPut(Triple(size, dots.size, hex)) { rays() }[cell][direction.ordinal]

    fun seen(
        cell: Int,
        direction: Direction,
    ) = count(ray(cell, direction)) { it == Dot.BLUE }

    fun seen(cell: Int) = directions.sumOf { seen(cell, it) }

    fun reach(
        cell: Int,
        direction: Direction,
    ) = count(ray(cell, direction)) { it != Dot.RED }

    private inline fun count(
        ray: List<Int>,
        keep: (Dot) -> Boolean,
    ): Int {
        var count = 0
        while (count < ray.size && keep(dots[ray[count]])) {
            count++
        }
        return count
    }

    private fun rays(): List<List<List<Int>>> =
        dots.indices.map { cell ->
            Direction.entries.map { direction ->
                if (direction in directions) {
                    computeRay(cell, direction)
                } else {
                    emptyList()
                }
            }
        }

    private fun computeRay(
        cell: Int,
        direction: Direction,
    ): List<Int> {
        if (hex) {
            return hexRay(cell, direction)
        }
        val cells = mutableListOf<Int>()
        var row = cell / size + direction.rowStep
        var col = cell % size + direction.colStep
        while (row in 0 until size && col in 0 until size) {
            cells += row * size + col
            row += direction.rowStep
            col += direction.colStep
        }
        return cells
    }

    private fun hexRay(
        cell: Int,
        direction: Direction,
    ): List<Int> {
        val rows = dots.size / size
        val cells = mutableListOf<Int>()
        var row = cell / size
        var axial = cell % size - Math.floorDiv(row, 2)
        while (true) {
            row += direction.rowStep
            axial += direction.colStep
            val col = axial + Math.floorDiv(row, 2)
            if (row !in 0 until rows || col !in 0 until size) {
                return cells
            }
            cells += row * size + col
        }
    }

    fun encode() = dots.joinToString("") { it.code.toString() }

    companion object {
        private val RAYS = ConcurrentHashMap<Triple<Int, Int, Boolean>, List<List<List<Int>>>>()

        fun empty(size: Int) = Grid(size, List(size * size) { Dot.EMPTY })

        fun parse(
            size: Int,
            text: String,
            hex: Boolean = false,
        ) = Grid(size, text.filterNot { it.isWhitespace() }.map(Dot::of), hex)
    }
}

data class Puzzle(
    val solution: Grid,
    val numbers: Map<Int, Int>,
    val walls: Set<Int>,
) {
    val size: Int get() = solution.size

    val givens: Grid
        get() =
            Grid(
                size,
                solution.dots.indices.map { cell ->
                    when (cell) {
                        in numbers -> Dot.BLUE
                        in walls -> Dot.RED
                        else -> Dot.EMPTY
                    }
                },
                solution.hex,
            )

    fun isGiven(cell: Int) = cell in numbers || cell in walls

    fun brokenCells(grid: Grid): Set<Int> =
        grid.dots.indices
            .filter { cell ->
                val number = numbers[cell]
                val reach = grid.directions.sumOf { grid.reach(cell, it) }
                when {
                    number != null -> grid.seen(cell) > number || reach < number
                    grid.dots[cell] == Dot.BLUE -> reach == 0
                    else -> false
                }
            }.toSet()

    fun encode(): String {
        val clues =
            solution.dots.indices.joinToString("") { cell ->
                when (cell) {
                    in numbers -> numbers.getValue(cell).toString(RADIX)
                    in walls -> WALL.toString()
                    else -> "."
                }
            }
        val shape =
            if (solution.hex) {
                HEX_SHAPE
            } else {
                ""
            }
        return "$size$shape;$clues;${solution.encode()}"
    }

    companion object {
        private const val RADIX = 36
        private const val WALL = 'X'

        fun decode(text: String): Puzzle {
            val (size, clues, solution) = text.split(';')
            val numbers = mutableMapOf<Int, Int>()
            val walls = mutableSetOf<Int>()
            clues.forEachIndexed { cell, code ->
                when (code) {
                    '.' -> Unit
                    WALL -> walls += cell
                    else -> numbers[cell] = code.digitToInt(RADIX)
                }
            }
            return Puzzle(Grid.parse(size.removeSuffix(HEX_SHAPE).toInt(), solution, size.endsWith(HEX_SHAPE)), numbers, walls)
        }
    }
}
