package com.joclegg.puzzles.chess.engine

object MoveCodec {
    fun encode(moves: List<String>) = moves.joinToString(" ")

    fun decode(text: String): List<String> = text.split(' ').filter { it.isNotEmpty() }
}

data class Hint(
    val from: Int,
    val to: Int?,
)

data class Selection(
    val selected: Int?,
    val move: Pair<Int, Int>?,
)

data class GameState(
    val puzzle: Puzzle,
    val moves: List<String> = emptyList(),
    val hint: Hint? = null,
    val wrong: String? = null,
) {
    val position: Position by lazy {
        moves.fold(puzzle.start) { position, move -> position.play(Move.parse(move)) }
    }

    val isSolved: Boolean
        get() = moves.size >= puzzle.solution.size || (moves.size % 2 == 1 && position.isCheckmate)

    val lastMove: String get() = moves.lastOrNull() ?: puzzle.setup

    fun play(move: String): GameState {
        if (isSolved || position.legalMoves().none { it.uci() == move }) {
            return this
        }
        val after = position.play(Move.parse(move))
        if (move != puzzle.solution[moves.size] && !after.isCheckmate) {
            return copy(hint = null, wrong = move)
        }
        val reply = puzzle.solution.getOrNull(moves.size + 1)
        val played =
            if (reply == null || after.isCheckmate) {
                moves + move
            } else {
                moves + move + reply
            }
        return GameState(puzzle, played)
    }

    fun undo(): GameState =
        if (isSolved || moves.isEmpty()) {
            copy(hint = null, wrong = null)
        } else {
            GameState(puzzle, moves.dropLast(2))
        }

    fun restart(): GameState = GameState(puzzle)

    fun revealSolution(): GameState = GameState(puzzle, puzzle.solution)

    fun withHint(): GameState {
        if (isSolved) {
            return this
        }
        val next = Move.parse(puzzle.solution[moves.size])
        return copy(
            hint =
                if (hint == null) {
                    Hint(next.from, null)
                } else {
                    Hint(next.from, next.to)
                },
            wrong = null,
        )
    }

    fun withoutReply(): GameState =
        if (moves.isNotEmpty() && moves.size % 2 == 0 && !isSolved) {
            GameState(puzzle, moves.dropLast(1))
        } else {
            this
        }

    fun targets(from: Int?): List<Int> =
        if (from == null || isSolved) {
            emptyList()
        } else {
            position
                .legalMoves()
                .filter { it.from == from }
                .map { it.to }
                .distinct()
        }

    fun isPromotion(
        from: Int,
        to: Int,
    ): Boolean = position.legalMoves().any { it.from == from && it.to == to && it.promotion != null }

    fun tap(
        selected: Int?,
        square: Int,
    ): Selection =
        when {
            isSolved -> Selection(null, null)
            selected != null && square in targets(selected) -> Selection(null, selected to square)
            square == selected || targets(square).isEmpty() -> Selection(null, null)
            else -> Selection(square, null)
        }
}
