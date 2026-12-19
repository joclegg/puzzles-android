package com.joclegg.puzzles.twotone.engine

import kotlin.random.Random

data class Puzzle(
    val givens: Grid,
    val solution: Grid,
) {
    val size: Int get() = givens.size

    fun isGiven(cell: Int) = givens.tiles[cell] != Tile.EMPTY

    fun encode(): String {
        val shape =
            if (givens.hex) {
                HEX_SHAPE
            } else {
                ""
            }
        return "$size$shape;${givens.encode()};${solution.encode()}"
    }

    companion object {
        fun decode(text: String): Puzzle {
            val (shape, givens, solution) = text.split(';')
            val hex = shape.endsWith(HEX_SHAPE)
            val size = shape.removeSuffix(HEX_SHAPE).toInt()
            return Puzzle(Grid.parse(size, givens, hex), Grid.parse(size, solution, hex))
        }
    }
}

object Generator {
    fun generate(
        size: Int,
        seed: Long,
        legacy: Boolean = false,
    ): Puzzle {
        if (size in HEX_DIMENSIONS) {
            return Hex.generate(size, seed)
        }
        val random = Random(seed)
        val solution = fill(Grid.empty(size), 0, random, legacy) ?: error("No $size x $size grid could be filled")
        var givens = solution
        for (cell in solution.tiles.indices.shuffled(random)) {
            val without = givens.with(cell, Tile.EMPTY)
            if (Solver.solveLogically(without) == solution) {
                givens = without
            }
        }
        return Puzzle(givens, solution)
    }

    private fun fill(
        grid: Grid,
        cell: Int,
        random: Random,
        legacy: Boolean,
    ): Grid? {
        if (cell == grid.tiles.size) {
            return grid
        }
        val options = listOf(Tile.RED, Tile.BLUE).shuffled(random)
        for (tile in options) {
            val next = grid.with(cell, tile)
            if (fits(next, cell, legacy)) {
                fill(next, cell + 1, random, legacy)?.let { return it }
            }
        }
        return null
    }

    private fun fits(
        grid: Grid,
        cell: Int,
        legacy: Boolean,
    ): Boolean {
        val row = Line(true, cell / grid.size)
        val column = Line(false, cell % grid.size)
        return listOf(row, column).all { line ->
            val tiles = grid.tilesOf(line)
            val noThree =
                (0..grid.size - Grid.RUN).none { start ->
                    val run = tiles.subList(start, start + Grid.RUN)
                    run[0] != Tile.EMPTY && run.all { it == run[0] }
                }
            val balanced = listOf(Tile.RED, Tile.BLUE).all { tile -> tiles.count { it == tile } <= grid.size / 2 }
            val unique =
                Tile.EMPTY in tiles ||
                    grid.lines.none { it != line && it.isRow == line.isRow && grid.tilesOf(it) == tiles }
            noThree && balanced && unique && (legacy || canComplete(tiles, grid.size))
        }
    }

    private fun canComplete(
        tiles: List<Tile>,
        size: Int,
    ): Boolean {
        val filled = tiles.indexOf(Tile.EMPTY)
        if (filled == -1) {
            return true
        }
        val prefix = tiles.subList(0, filled)
        val last = prefix.lastOrNull()
        val streak =
            if (last == null) {
                0
            } else if (prefix.size >= 2 && prefix[prefix.size - 2] == last) {
                2
            } else {
                1
            }
        return arrangeable(
            reds = size / 2 - prefix.count { it == Tile.RED },
            blues = size / 2 - prefix.count { it == Tile.BLUE },
            last = last,
            streak = streak,
        )
    }

    private fun arrangeable(
        reds: Int,
        blues: Int,
        last: Tile?,
        streak: Int,
    ): Boolean {
        if (reds == 0 && blues == 0) {
            return true
        }
        return listOf(Tile.RED, Tile.BLUE).any { tile ->
            val left =
                if (tile == Tile.RED) {
                    reds
                } else {
                    blues
                }
            val run =
                if (tile == last) {
                    streak + 1
                } else {
                    1
                }
            left > 0 &&
                run < Grid.RUN &&
                arrangeable(
                    reds =
                        if (tile == Tile.RED) {
                            reds - 1
                        } else {
                            reds
                        },
                    blues =
                        if (tile == Tile.BLUE) {
                            blues - 1
                        } else {
                            blues
                        },
                    last = tile,
                    streak = run,
                )
        }
    }
}
