package com.joclegg.puzzles.sightlines.engine

import kotlin.random.Random

object Generator {
    private const val RED_CHANCE = 0.3

    fun generate(
        size: Int,
        seed: Long,
    ): Puzzle {
        val random = Random(seed)
        val hex = size == HEX_SIZE
        val columns =
            if (hex) {
                HEX_COLUMNS
            } else {
                size
            }
        val rows =
            if (hex) {
                HEX_ROWS
            } else {
                size
            }
        val solution = solution(columns, rows, hex, random)
        var numbers =
            solution.dots.indices
                .filter { solution.dots[it] == Dot.BLUE }
                .associateWith { solution.seen(it) }
        var walls =
            solution.dots.indices
                .filter { solution.dots[it] == Dot.RED }
                .toSet()
        for (cell in solution.dots.indices.shuffled(random)) {
            val fewerNumbers = numbers - cell
            val fewerWalls = walls - cell
            val candidate = Puzzle(solution, fewerNumbers, fewerWalls)
            if (Solver.solveLogically(candidate.givens, fewerNumbers) == solution) {
                numbers = fewerNumbers
                walls = fewerWalls
            }
        }
        return Puzzle(solution, numbers, walls)
    }

    private fun solution(
        columns: Int,
        rows: Int,
        hex: Boolean,
        random: Random,
    ): Grid {
        var grid =
            Grid(
                columns,
                List(columns * rows) {
                    if (random.nextDouble() < RED_CHANCE) {
                        Dot.RED
                    } else {
                        Dot.BLUE
                    }
                },
                hex,
            )
        while (true) {
            val lonely = grid.dots.indices.firstOrNull { grid.dots[it] == Dot.BLUE && grid.seen(it) == 0 }
            if (lonely != null) {
                grid = grid.with(lonely, Dot.RED)
                continue
            }
            val crowded = grid.dots.indices.firstOrNull { grid.dots[it] == Dot.BLUE && grid.seen(it) > columns } ?: return grid
            val inView = grid.directions.flatMap { direction -> grid.ray(crowded, direction).take(grid.seen(crowded, direction)) }
            grid = grid.with(inView.random(random), Dot.RED)
        }
    }
}
