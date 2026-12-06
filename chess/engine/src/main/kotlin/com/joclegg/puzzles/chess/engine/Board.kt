package com.joclegg.puzzles.chess.engine

enum class Side {
    WHITE,
    BLACK,
    ;

    val opponent: Side
        get() =
            if (this == WHITE) {
                BLACK
            } else {
                WHITE
            }
}

data class Move(
    val from: Int,
    val to: Int,
    val promotion: Char? = null,
) {
    fun uci(): String = squareName(from) + squareName(to) + (promotion?.toString() ?: "")

    companion object {
        fun parse(text: String): Move =
            Move(
                squareOf(text.substring(0, 2)),
                squareOf(text.substring(2, 4)),
                text.getOrNull(4),
            )
    }
}

private data class Castle(
    val right: Char,
    val king: Int,
    val to: Int,
    val rookFrom: Int,
    val rookTo: Int,
    val empty: List<Int>,
    val safe: List<Int>,
)

private val CASTLES =
    listOf(
        Castle('K', 4, 6, 7, 5, listOf(5, 6), listOf(4, 5, 6)),
        Castle('Q', 4, 2, 0, 3, listOf(1, 2, 3), listOf(4, 3, 2)),
        Castle('k', 60, 62, 63, 61, listOf(61, 62), listOf(60, 61, 62)),
        Castle('q', 60, 58, 56, 59, listOf(57, 58, 59), listOf(60, 59, 58)),
    )

private val KNIGHT_STEPS = listOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
private val KING_STEPS = listOf(1 to 0, 1 to 1, 0 to 1, -1 to 1, -1 to 0, -1 to -1, 0 to -1, 1 to -1)
private val ROOK_DIRECTIONS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
private val BISHOP_DIRECTIONS = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
private const val FILES = "abcdefgh"
private val PROMOTIONS = listOf('q', 'r', 'b', 'n')

fun squareName(square: Int): String = "${FILES[square % 8]}${square / 8 + 1}"

fun squareOf(name: String): Int = (name[1].digitToInt() - 1) * 8 + FILES.indexOf(name[0])

fun sideOf(piece: Char): Side =
    if (piece.isUpperCase()) {
        Side.WHITE
    } else {
        Side.BLACK
    }

data class Position(
    val board: List<Char?>,
    val turn: Side,
    val castling: String,
    val enPassant: Int?,
) {
    val isCheck: Boolean
        get() {
            val king = kingSquare(turn) ?: return false
            return isAttacked(king, turn.opponent)
        }

    val isCheckmate: Boolean get() = isCheck && legalMoves().isEmpty()

    fun legalMoves(): List<Move> =
        pseudoMoves().filter { move ->
            val next = play(move)
            val king = next.kingSquare(turn)
            king != null && !next.isAttacked(king, next.turn)
        }

    fun play(move: Move): Position {
        val piece = board[move.from] ?: return this
        val squares = board.toMutableList()
        val type = piece.lowercaseChar()
        if (type == 'p' && move.to == enPassant) {
            squares[
                move.to +
                    if (turn == Side.WHITE) {
                        -8
                    } else {
                        8
                    },
            ] = null
        }
        if (type == 'k' && kotlin.math.abs(move.to - move.from) == 2) {
            CASTLES.find { it.king == move.from && it.to == move.to }?.let {
                squares[it.rookTo] = squares[it.rookFrom]
                squares[it.rookFrom] = null
            }
        }
        squares[move.from] = null
        squares[move.to] =
            when {
                move.promotion == null -> piece
                turn == Side.WHITE -> move.promotion.uppercaseChar()
                else -> move.promotion
            }
        return Position(
            board = squares,
            turn = turn.opponent,
            castling =
                castling.filter { right ->
                    val castle = CASTLES.first { it.right == right }
                    listOf(castle.king, castle.rookFrom).none { it == move.from || it == move.to }
                },
            enPassant =
                if (type == 'p' && kotlin.math.abs(move.to - move.from) == 16) {
                    (move.from + move.to) / 2
                } else {
                    null
                },
        )
    }

    private fun kingSquare(side: Side): Int? {
        val index =
            board.indexOf(
                if (side == Side.WHITE) {
                    'K'
                } else {
                    'k'
                },
            )
        return index.takeIf { it >= 0 }
    }

    private fun pieceAt(
        file: Int,
        rank: Int,
    ): Char? = board[rank * 8 + file]

    private fun onBoard(
        file: Int,
        rank: Int,
    ) = file in 0..7 && rank in 0..7

    private fun isAttacked(
        square: Int,
        by: Side,
    ): Boolean {
        val file = square % 8
        val rank = square / 8

        fun isOwn(
            df: Int,
            dr: Int,
            types: String,
        ): Boolean {
            if (!onBoard(file + df, rank + dr)) {
                return false
            }
            val piece = pieceAt(file + df, rank + dr) ?: return false
            return sideOf(piece) == by && piece.lowercaseChar() in types
        }
        val pawnRank =
            if (by == Side.WHITE) {
                -1
            } else {
                1
            }
        if (isOwn(-1, pawnRank, "p") || isOwn(1, pawnRank, "p")) {
            return true
        }
        if (KNIGHT_STEPS.any { (df, dr) -> isOwn(df, dr, "n") } || KING_STEPS.any { (df, dr) -> isOwn(df, dr, "k") }) {
            return true
        }

        fun slides(
            directions: List<Pair<Int, Int>>,
            types: String,
        ): Boolean =
            directions.any { (df, dr) ->
                var step = 1
                var found = false
                while (onBoard(file + df * step, rank + dr * step)) {
                    val piece = pieceAt(file + df * step, rank + dr * step)
                    if (piece != null) {
                        found = sideOf(piece) == by && piece.lowercaseChar() in types
                        break
                    }
                    step++
                }
                found
            }
        return slides(ROOK_DIRECTIONS, "rq") || slides(BISHOP_DIRECTIONS, "bq")
    }

    private fun pseudoMoves(): List<Move> {
        val moves = mutableListOf<Move>()
        board.forEachIndexed { from, piece ->
            if (piece == null || sideOf(piece) != turn) {
                return@forEachIndexed
            }
            val type = piece.lowercaseChar()
            if (type == 'p') {
                moves += pawnMoves(from)
                return@forEachIndexed
            }
            val sliding = type in "brq"
            val directions =
                when (type) {
                    'n' -> KNIGHT_STEPS
                    'k' -> KING_STEPS
                    'b' -> BISHOP_DIRECTIONS
                    'r' -> ROOK_DIRECTIONS
                    else -> ROOK_DIRECTIONS + BISHOP_DIRECTIONS
                }
            for ((df, dr) in directions) {
                var step = 1
                while (
                    step <
                    if (sliding) {
                        8
                    } else {
                        2
                    }
                ) {
                    val file = from % 8 + df * step
                    val rank = from / 8 + dr * step
                    if (!onBoard(file, rank)) {
                        break
                    }
                    val target = pieceAt(file, rank)
                    if (target != null && sideOf(target) == turn) {
                        break
                    }
                    moves += Move(from, rank * 8 + file)
                    if (target != null) {
                        break
                    }
                    step++
                }
            }
        }
        return moves + castlingMoves()
    }

    private fun pawnMoves(from: Int): List<Move> {
        val forward =
            if (turn == Side.WHITE) {
                8
            } else {
                -8
            }
        val startRank =
            if (turn == Side.WHITE) {
                1
            } else {
                6
            }
        val lastRank =
            if (turn == Side.WHITE) {
                7
            } else {
                0
            }
        val targets = mutableListOf<Int>()
        val one = from + forward
        if (board[one] == null) {
            targets += one
            val two = one + forward
            if (from / 8 == startRank && board[two] == null) {
                targets += two
            }
        }
        for (side in listOf(-1, 1)) {
            if (from % 8 + side !in 0..7) {
                continue
            }
            val to = one + side
            val target = board[to]
            if ((target != null && sideOf(target) != turn) || to == enPassant) {
                targets += to
            }
        }
        return targets.flatMap { to ->
            if (to / 8 == lastRank) {
                PROMOTIONS.map { Move(from, to, it) }
            } else {
                listOf(Move(from, to))
            }
        }
    }

    private fun castlingMoves(): List<Move> =
        castling.mapNotNull { right ->
            val castle = CASTLES.first { it.right == right }
            val own = sideOf(right)
            val king =
                if (own == Side.WHITE) {
                    'K'
                } else {
                    'k'
                }
            val rook =
                if (own == Side.WHITE) {
                    'R'
                } else {
                    'r'
                }
            val allowed =
                own == turn &&
                    board[castle.king] == king &&
                    board[castle.rookFrom] == rook &&
                    castle.empty.all { board[it] == null } &&
                    castle.safe.none { isAttacked(it, own.opponent) }
            if (allowed) {
                Move(castle.king, castle.to)
            } else {
                null
            }
        }

    companion object {
        fun parse(fen: String): Position {
            val fields = fen.trim().split(Regex("\\s+"))
            val squares = MutableList<Char?>(64) { null }
            fields[0].split('/').forEachIndexed { index, row ->
                val rank = 7 - index
                var file = 0
                for (char in row) {
                    if (char.isDigit()) {
                        file += char.digitToInt()
                    } else {
                        squares[rank * 8 + file] = char
                        file++
                    }
                }
            }
            return Position(
                board = squares,
                turn =
                    if (fields.getOrNull(1) == "b") {
                        Side.BLACK
                    } else {
                        Side.WHITE
                    },
                castling = fields.getOrNull(2)?.takeIf { it != "-" } ?: "",
                enPassant = fields.getOrNull(3)?.takeIf { it != "-" }?.let(::squareOf),
            )
        }
    }
}
