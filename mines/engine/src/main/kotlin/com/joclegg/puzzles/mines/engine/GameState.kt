package com.joclegg.puzzles.mines.engine

enum class MoveKind(
    val code: Char,
) {
    OPEN('o'),
    FLAG('f'),
}

data class Move(
    val kind: MoveKind,
    val cell: Int,
)

object MoveCodec {
    fun encode(moves: List<Move>) = moves.joinToString(",") { "${it.kind.code}${it.cell}" }

    fun decode(text: String): List<Move> =
        text.split(',').filter { it.isNotEmpty() }.map { move ->
            Move(MoveKind.entries.first { it.code == move[0] }, move.drop(1).toInt())
        }
}

sealed interface Hint {
    val cells: List<Int>

    data class WrongFlags(
        override val cells: List<Int>,
    ) : Hint

    data class Safe(
        override val cells: List<Int>,
    ) : Hint

    data class Mine(
        override val cells: List<Int>,
    ) : Hint
}

data class GameState(
    val board: Board,
    val opened: List<Boolean> = board.openFrom(List(board.cells) { false }, List(board.cells) { false }, board.start),
    val flagged: List<Boolean> = List(board.cells) { false },
    val moves: List<Move> = emptyList(),
    val exploded: Int? = null,
    val hint: Hint? = null,
) {
    val isLost: Boolean get() = exploded != null

    val isSolved: Boolean get() = exploded == null && board.mines.indices.all { board.mines[it] || opened[it] }

    val isOver: Boolean get() = isLost || isSolved

    val flagsLeft: Int get() = board.mineTotal - flagged.count { it }

    fun numberAt(cell: Int): Int = board.mineCount(cell)

    fun flag(cell: Int): GameState {
        if (isOver || opened[cell]) {
            return copy(hint = null)
        }
        return copy(
            flagged = flagged.toMutableList().also { it[cell] = !it[cell] },
            moves = moves + Move(MoveKind.FLAG, cell),
            hint = null,
        )
    }

    fun open(cell: Int): GameState {
        if (isOver || flagged[cell]) {
            return copy(hint = null)
        }
        val targets =
            if (opened[cell]) {
                chordTargets(cell)
            } else {
                listOf(cell)
            }
        if (targets.isEmpty()) {
            return copy(hint = null)
        }
        return copy(
            opened = targets.fold(opened) { current, target -> board.openFrom(current, flagged, target) },
            exploded = targets.firstOrNull { board.mines[it] },
            moves = moves + Move(MoveKind.OPEN, cell),
            hint = null,
        )
    }

    fun undo(): GameState {
        if (isOver || moves.isEmpty()) {
            return copy(hint = null)
        }
        return replay(board, moves.dropLast(1))
    }

    fun restart(): GameState = GameState(board)

    fun retry(): GameState {
        if (!isLost) {
            return this
        }
        return replay(board, moves.dropLast(1))
    }

    fun withHint(): GameState {
        if (isOver) {
            return this
        }
        val wrong = flagged.indices.filter { flagged[it] && !board.mines[it] }
        if (wrong.isNotEmpty()) {
            return copy(hint = Hint.WrongFlags(wrong))
        }
        val round =
            Solver
                .rounds(board, opened)
                .map { found -> Deductions(found.safe.filter { !opened[it] }, found.mines.filter { !flagged[it] }) }
                .firstOrNull { it.safe.isNotEmpty() || it.mines.isNotEmpty() }
                ?: return copy(hint = null)
        return copy(
            hint =
                if (round.safe.isNotEmpty()) {
                    Hint.Safe(listOf(round.safe.first()))
                } else {
                    Hint.Mine(listOf(round.mines.first()))
                },
        )
    }

    fun flagTargets(cell: Int): List<Int> {
        if (isOver || !opened[cell]) {
            return emptyList()
        }
        val around = board.neighbours(cell)
        if (around.count { flagged[it] } >= board.mineCount(cell)) {
            return emptyList()
        }
        return around.filter { !opened[it] && !flagged[it] }
    }

    private fun chordTargets(cell: Int): List<Int> {
        val around = board.neighbours(cell)
        if (around.count { flagged[it] } != board.mineCount(cell)) {
            return emptyList()
        }
        return around.filter { !opened[it] && !flagged[it] }
    }

    companion object {
        fun replay(
            board: Board,
            moves: List<Move>,
        ): GameState =
            moves.fold(GameState(board)) { state, move ->
                when (move.kind) {
                    MoveKind.FLAG -> state.flag(move.cell)
                    MoveKind.OPEN -> state.open(move.cell)
                }
            }
    }
}
