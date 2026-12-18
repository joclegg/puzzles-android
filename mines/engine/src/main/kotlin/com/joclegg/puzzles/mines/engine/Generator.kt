package com.joclegg.puzzles.mines.engine

import kotlin.random.Random

enum class Level(
    val columns: Int,
    val rows: Int,
    val mines: Int,
    val hex: Boolean = false,
) {
    EASY(9, 9, 10),
    MEDIUM(16, 16, 40),
    HARD(16, 30, 99),
    HEX(7, 13, 18, hex = true),
    ;

    val id: String get() = name.lowercase()

    companion object {
        fun at(index: Int): Level = entries[index.coerceIn(0, entries.lastIndex)]
    }
}

object Generator {
    fun generate(
        level: Level,
        seed: Long,
    ): Board {
        val random = Random(seed)
        val cells = level.columns * level.rows
        val start = random.nextInt(cells)
        val shape = Board(level.columns, level.rows, start, List(cells) { false }, level.hex)
        val clear = shape.neighbours(start).toSet() + start
        val candidates = (0 until cells).filter { it !in clear }
        while (true) {
            val placed = candidates.shuffled(random).take(level.mines).toSet()
            val board = shape.copy(mines = List(cells) { it in placed })
            if (Solver.solves(board)) {
                return board
            }
        }
    }
}
