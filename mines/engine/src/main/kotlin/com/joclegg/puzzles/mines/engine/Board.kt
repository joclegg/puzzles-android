package com.joclegg.puzzles.mines.engine

data class Board(
    val columns: Int,
    val rows: Int,
    val start: Int,
    val mines: List<Boolean>,
) {
    val cells: Int get() = columns * rows

    val mineTotal: Int get() = mines.count { it }

    fun neighbours(cell: Int): List<Int> {
        val row = cell / columns
        val column = cell % columns
        return buildList {
            for (dr in -1..1) {
                for (dc in -1..1) {
                    val r = row + dr
                    val c = column + dc
                    if ((dr != 0 || dc != 0) && r in 0 until rows && c in 0 until columns) {
                        add(r * columns + c)
                    }
                }
            }
        }
    }

    fun mineCount(cell: Int): Int = neighbours(cell).count { mines[it] }

    fun openFrom(
        opened: List<Boolean>,
        flagged: List<Boolean>,
        cell: Int,
    ): List<Boolean> {
        val next = opened.toMutableList()
        val queue = ArrayDeque(listOf(cell))
        while (queue.isNotEmpty()) {
            val current = queue.removeLast()
            if (next[current] || flagged[current] || mines[current]) {
                continue
            }
            next[current] = true
            if (mineCount(current) == 0) {
                queue.addAll(neighbours(current))
            }
        }
        return next
    }

    fun encode(): String = listOf("$columns", "$rows", "$start", mines.indices.filter { mines[it] }.joinToString(".")).joinToString(" ")

    companion object {
        fun decode(text: String): Board {
            val parts = text.split(' ')
            val columns = parts[0].toInt()
            val rows = parts[1].toInt()
            val placed =
                parts
                    .getOrElse(3) { "" }
                    .split('.')
                    .filter { it.isNotEmpty() }
                    .map { it.toInt() }
                    .toSet()
            return Board(columns, rows, parts[2].toInt(), List(columns * rows) { it in placed })
        }
    }
}
