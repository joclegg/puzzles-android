package com.joclegg.puzzles.mines.engine

data class Board(
    val columns: Int,
    val rows: Int,
    val start: Int,
    val mines: List<Boolean>,
    val hex: Boolean = false,
) {
    val cells: Int get() = columns * rows

    val mineTotal: Int get() = mines.count { it }

    fun neighbours(cell: Int): List<Int> {
        val row = cell / columns
        val column = cell % columns
        if (hex) {
            val shift = row % 2
            return HEX_STEPS.mapNotNull { (dr, dc) ->
                val r = row + dr
                val offset =
                    if (dr == 0) {
                        0
                    } else {
                        shift
                    }
                val c = column + dc + offset
                if (r in 0 until rows && c in 0 until columns) {
                    r * columns + c
                } else {
                    null
                }
            }
        }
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

    fun encode(): String =
        (
            listOf("$columns", "$rows", "$start", mines.indices.filter { mines[it] }.joinToString(".")) +
                if (hex) {
                    listOf(HEX_SHAPE)
                } else {
                    emptyList()
                }
        ).joinToString(" ")

    companion object {
        const val HEX_SHAPE = "h"

        private val HEX_STEPS = listOf(-1 to -1, -1 to 0, 0 to -1, 0 to 1, 1 to -1, 1 to 0)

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
            return Board(columns, rows, parts[2].toInt(), List(columns * rows) { it in placed }, parts.getOrNull(4) == HEX_SHAPE)
        }
    }
}
