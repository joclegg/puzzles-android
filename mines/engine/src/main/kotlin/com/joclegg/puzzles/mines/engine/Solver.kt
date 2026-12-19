package com.joclegg.puzzles.mines.engine

data class Deductions(
    val safe: List<Int>,
    val mines: List<Int>,
)

object Solver {
    fun rounds(
        board: Board,
        opened: List<Boolean>,
    ): List<Deductions> {
        val none = List(board.cells) { false }
        var open = opened
        val known = MutableList(board.cells) { false }
        val result = mutableListOf<Deductions>()
        while (true) {
            val found = deduce(board, open, known)
            if (found.safe.isEmpty() && found.mines.isEmpty()) {
                return result
            }
            result += found
            found.mines.forEach { known[it] = true }
            found.safe.forEach { open = board.openFrom(open, none, it) }
        }
    }

    fun solves(board: Board): Boolean {
        val none = List(board.cells) { false }
        val start = board.openFrom(none, none, board.start)
        val final =
            rounds(board, start).fold(start) { open, round ->
                round.safe.fold(open) { current, cell -> board.openFrom(current, none, cell) }
            }
        return board.mines.indices.all { board.mines[it] || final[it] }
    }

    private data class Constraint(
        val cells: List<Int>,
        val mines: Int,
    )

    private fun deduce(
        board: Board,
        opened: List<Boolean>,
        known: List<Boolean>,
    ): Deductions {
        val safe = sortedSetOf<Int>()
        val mines = sortedSetOf<Int>()
        val constraints = linkedMapOf<Int, Constraint>()
        opened.indices.filter { opened[it] }.forEach { cell ->
            val around = board.neighbours(cell)
            val unknown = around.filter { !opened[it] && !known[it] }
            if (unknown.isNotEmpty()) {
                constraints[cell] = Constraint(unknown, board.mineCount(cell) - around.count { known[it] })
            }
        }
        constraints.values.forEach { (cells, left) ->
            if (left == 0) {
                safe += cells
            } else if (left == cells.size) {
                mines += cells
            }
        }
        constraints.forEach { (cell, outer) ->
            val inside = outer.cells.toSet()
            nearby(board, cell).forEach { other ->
                val inner = constraints[other]
                if (inner != null && inner.cells.size < outer.cells.size && inner.cells.all { it in inside }) {
                    val rest = outer.cells.filter { it !in inner.cells }
                    val left = outer.mines - inner.mines
                    if (left == 0) {
                        safe += rest
                    } else if (left == rest.size) {
                        mines += rest
                    }
                }
            }
        }
        val unknown = board.mines.indices.filter { !opened[it] && !known[it] }
        val left = board.mineTotal - known.count { it }
        if (unknown.isNotEmpty() && left == 0) {
            safe += unknown
        } else if (unknown.isNotEmpty() && left == unknown.size) {
            mines += unknown
        }
        return Deductions(safe.toList(), mines.toList())
    }

    private fun nearby(
        board: Board,
        cell: Int,
    ): List<Int> {
        if (board.hex) {
            return board
                .neighbours(cell)
                .flatMap { listOf(it) + board.neighbours(it) }
                .distinct()
                .filter { it != cell }
        }
        val row = cell / board.columns
        val column = cell % board.columns
        return buildList {
            for (dr in -2..2) {
                for (dc in -2..2) {
                    val r = row + dr
                    val c = column + dc
                    if ((dr != 0 || dc != 0) && r in 0 until board.rows && c in 0 until board.columns) {
                        add(r * board.columns + c)
                    }
                }
            }
        }
    }
}
