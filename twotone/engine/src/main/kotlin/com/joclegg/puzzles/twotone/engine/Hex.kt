package com.joclegg.puzzles.twotone.engine

import kotlin.random.Random

const val HEX_SIZE = 7
const val HEX_ROWS = 12
const val HEX_SHAPE = "h"
const val HEX_EASY_SIZE = 5
const val HEX_HARD_SIZE = 9
val HEX_DIMENSIONS: Map<Int, Pair<Int, Int>> =
    mapOf(
        HEX_EASY_SIZE to (5 to 8),
        HEX_SIZE to (HEX_SIZE to 12),
        HEX_HARD_SIZE to (9 to 14),
    )
val HEX_SIZES = listOf(HEX_EASY_SIZE, HEX_SIZE, HEX_HARD_SIZE)

object Hex {
    private const val FILL_BUDGET = 1000
    private val COLOURS = listOf(Tile.RED, Tile.BLUE, Tile.YELLOW)
    private val STEPS = listOf(0 to 1, 1 to 0, 1 to -1)

    fun lines(grid: Grid): List<List<Int>> {
        val result = mutableListOf<List<Int>>()
        for ((rowStep, axialStep) in STEPS) {
            for (cell in grid.tiles.indices) {
                val row = cell / grid.size
                val axial = cell % grid.size - Math.floorDiv(row, 2)
                if (cellAt(grid, row - rowStep, axial - axialStep) != -1) {
                    continue
                }
                val line = mutableListOf<Int>()
                var next = cell
                while (next != -1) {
                    line += next
                    next = cellAt(grid, row + line.size * rowStep, axial + line.size * axialStep)
                }
                result += line
            }
        }
        return result
    }

    fun lineOk(
        tiles: List<Tile>,
        line: List<Int>,
    ): Boolean {
        val cap = (line.size + COLOURS.size - 1) / COLOURS.size
        val floor = line.size / COLOURS.size
        var short = 0
        for (colour in COLOURS) {
            val count = line.count { tiles[it] == colour }
            if (count > cap) {
                return false
            }
            short += maxOf(0, floor - count)
        }
        var empty = 0
        for (i in line.indices) {
            val tile = tiles[line[i]]
            if (tile == Tile.EMPTY) {
                empty++
            } else if (i >= Grid.RUN - 1 && tiles[line[i - 1]] == tile && tiles[line[i - 2]] == tile) {
                return false
            }
        }
        return short <= empty
    }

    fun broken(grid: Grid): Set<Int> = lines(grid).filterNot { lineOk(grid.tiles, it) }.flatten().toSet()

    fun next(grid: Grid): Pair<Int, Tile>? {
        val linesOf = linesByCell(grid)
        val tiles = grid.tiles.toMutableList()
        for (cell in tiles.indices) {
            if (tiles[cell] != Tile.EMPTY) {
                continue
            }
            val options = optionsAt(tiles, cell, linesOf)
            if (options.size == 1) {
                return cell to options[0]
            }
        }
        return null
    }

    fun ruledOut(
        grid: Grid,
        cell: Int,
        answer: Tile,
    ): List<RuledOut> {
        val linesOf = linesByCell(grid)
        val tiles = grid.tiles.toMutableList()
        val result = mutableListOf<RuledOut>()
        for (colour in COLOURS) {
            if (colour == answer) {
                continue
            }
            tiles[cell] = colour
            val line = linesOf[cell].firstOrNull { !lineOk(tiles, it) } ?: continue
            result += RuledOut(colour, why(tiles, line, cell, colour), line)
        }
        return result
    }

    private fun why(
        tiles: List<Tile>,
        line: List<Int>,
        cell: Int,
        colour: Tile,
    ): Why {
        val at = line.indexOf(cell)
        val run =
            (maxOf(0, at - Grid.RUN + 1)..minOf(at, line.size - Grid.RUN)).any { start ->
                (start until start + Grid.RUN).all { tiles[line[it]] == colour }
            }
        val cap = (line.size + COLOURS.size - 1) / COLOURS.size
        return when {
            run -> Why.RUN
            line.count { tiles[it] == colour } > cap -> Why.MANY
            else -> Why.ROOM
        }
    }

    fun generate(
        size: Int,
        seed: Long,
    ): Puzzle {
        val random = Random(seed)
        val (columns, rows) = HEX_DIMENSIONS.getValue(size)
        val empty = Grid(columns, List(columns * rows) { Tile.EMPTY }, hex = true)
        val linesOf = linesByCell(empty)
        var tiles: List<Tile>? = null
        while (tiles == null) {
            tiles = fill(empty.tiles.toMutableList(), 0, linesOf, random, intArrayOf(FILL_BUDGET))
        }
        val solution = tiles.toList()
        var givens = solution
        for (cell in solution.indices.shuffled(random)) {
            val without = givens.toMutableList().also { it[cell] = Tile.EMPTY }
            if (solve(without, linesOf) == solution) {
                givens = without
            }
        }
        return Puzzle(empty.copy(tiles = givens), empty.copy(tiles = solution))
    }

    private fun cellAt(
        grid: Grid,
        row: Int,
        axial: Int,
    ): Int {
        val col = axial + Math.floorDiv(row, 2)
        val rows = grid.tiles.size / grid.size
        return if (row < 0 || row >= rows || col < 0 || col >= grid.size) {
            -1
        } else {
            row * grid.size + col
        }
    }

    private fun linesByCell(grid: Grid): List<List<List<Int>>> {
        val of = List(grid.tiles.size) { mutableListOf<List<Int>>() }
        for (line in lines(grid)) {
            for (cell in line) {
                of[cell] += line
            }
        }
        return of
    }

    private fun fitsAt(
        tiles: List<Tile>,
        cell: Int,
        linesOf: List<List<List<Int>>>,
    ) = linesOf[cell].all { lineOk(tiles, it) }

    private fun optionsAt(
        tiles: MutableList<Tile>,
        cell: Int,
        linesOf: List<List<List<Int>>>,
    ): List<Tile> {
        val before = tiles[cell]
        val options =
            COLOURS.filter { tile ->
                tiles[cell] = tile
                fitsAt(tiles, cell, linesOf)
            }
        tiles[cell] = before
        return options
    }

    private fun fill(
        tiles: MutableList<Tile>,
        cell: Int,
        linesOf: List<List<List<Int>>>,
        random: Random,
        budget: IntArray,
    ): List<Tile>? {
        budget[0]--
        if (cell == tiles.size) {
            return tiles
        }
        for (tile in COLOURS.shuffled(random)) {
            if (budget[0] < 0) {
                return null
            }
            tiles[cell] = tile
            if (fitsAt(tiles, cell, linesOf) && live(tiles, cell, linesOf)) {
                fill(tiles, cell + 1, linesOf, random, budget)?.let { return it }
            }
        }
        tiles[cell] = Tile.EMPTY
        return null
    }

    private fun live(
        tiles: MutableList<Tile>,
        cell: Int,
        linesOf: List<List<List<Int>>>,
    ) = linesOf[cell].all { line ->
        line.all { other -> tiles[other] != Tile.EMPTY || optionsAt(tiles, other, linesOf).isNotEmpty() }
    }

    private fun solve(
        start: List<Tile>,
        linesOf: List<List<List<Int>>>,
    ): List<Tile>? {
        val tiles = start.toMutableList()
        var progress = true
        while (progress) {
            progress = false
            for (cell in tiles.indices) {
                if (tiles[cell] != Tile.EMPTY) {
                    continue
                }
                val options = optionsAt(tiles, cell, linesOf)
                if (options.isEmpty()) {
                    return null
                }
                if (options.size == 1) {
                    tiles[cell] = options[0]
                    progress = true
                }
            }
        }
        return tiles.takeIf { Tile.EMPTY !in it }
    }
}
