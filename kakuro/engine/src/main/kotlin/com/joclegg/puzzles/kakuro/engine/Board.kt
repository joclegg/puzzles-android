package com.joclegg.puzzles.kakuro.engine

val SQUARE_SIZES = listOf(6, 8, 10, 12)

val SIZES = SQUARE_SIZES + HEX_SIZE + HEX_EASY_SIZE + HEX_HARD_SIZE

enum class RunDirection(
    val label: String,
) {
    ACROSS("across"),
    DOWN("down"),
    DOWN_RIGHT("down right"),
    DOWN_LEFT("down left"),
}

const val MAX_DIGIT = 9

data class Run(
    val cells: List<Int>,
    val sum: Int,
    val isAcross: Boolean,
    val clueCell: Int,
    val direction: RunDirection =
        if (isAcross) {
            RunDirection.ACROSS
        } else {
            RunDirection.DOWN
        },
)

data class Puzzle(
    val size: Int,
    val solution: List<Int>,
    val givens: Set<Int> = emptySet(),
    val hex: Boolean = false,
) {
    val isWhite: List<Boolean> = solution.map { it != 0 }

    val runs: List<Run> by lazy {
        if (hex) {
            Hex.runs(size, solution)
        } else {
            findRuns()
        }
    }

    val runsOf: Map<Int, List<Run>> by lazy {
        runs.flatMap { run -> run.cells.map { it to run } }.groupBy({ it.first }, { it.second })
    }

    val acrossClues: Map<Int, Int> by lazy { cluesOf(RunDirection.ACROSS) }

    val downClues: Map<Int, Int> by lazy {
        cluesOf(
            if (hex) {
                RunDirection.DOWN_RIGHT
            } else {
                RunDirection.DOWN
            },
        )
    }

    val slantClues: Map<Int, Int> by lazy { cluesOf(RunDirection.DOWN_LEFT) }

    private fun cluesOf(direction: RunDirection) = runs.filter { it.direction == direction }.associate { it.clueCell to it.sum }

    fun encode(): String {
        val shape =
            if (hex) {
                HEX_SHAPE
            } else {
                ""
            }
        return "$size$shape;${solution.joinToString("")};${givens.sorted().joinToString(",")}"
    }

    private fun findRuns(): List<Run> =
        listOf(true, false).flatMap { across ->
            (0 until size).flatMap { line ->
                val cells = (0 until size).map { position -> cellAt(line, position, across) }
                segments(cells).map { run -> Run(run, run.sumOf { solution[it] }, across, clueBefore(run.first(), across)) }
            }
        }

    private fun segments(cells: List<Int>): List<List<Int>> {
        val found = mutableListOf<List<Int>>()
        var current = mutableListOf<Int>()
        for (cell in cells + -1) {
            if (cell >= 0 && isWhite[cell]) {
                current += cell
            } else {
                if (current.size > 1) {
                    found += current
                }
                current = mutableListOf()
            }
        }
        return found
    }

    private fun cellAt(
        line: Int,
        position: Int,
        across: Boolean,
    ) = if (across) {
        line * size + position
    } else {
        position * size + line
    }

    private fun clueBefore(
        cell: Int,
        across: Boolean,
    ) = if (across) {
        cell - 1
    } else {
        cell - size
    }

    companion object {
        fun decode(text: String): Puzzle {
            val (shape, solution, givens) = text.split(';')
            return Puzzle(
                shape.removeSuffix(HEX_SHAPE).toInt(),
                solution.map { it.digitToInt() },
                givens
                    .split(',')
                    .filter { it.isNotEmpty() }
                    .map(String::toInt)
                    .toSet(),
                shape.endsWith(HEX_SHAPE),
            )
        }
    }
}
