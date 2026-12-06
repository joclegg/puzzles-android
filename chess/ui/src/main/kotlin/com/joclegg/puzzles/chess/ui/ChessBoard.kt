package com.joclegg.puzzles.chess.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joclegg.puzzles.chess.engine.Hint
import com.joclegg.puzzles.chess.engine.Move
import com.joclegg.puzzles.chess.engine.Position
import com.joclegg.puzzles.chess.engine.Side
import com.joclegg.puzzles.chess.engine.sideOf
import com.joclegg.puzzles.chess.engine.squareName

@Immutable
data class BoardUi(
    val position: Position,
    val orientation: Side,
    val selected: Int? = null,
    val targets: List<Int> = emptyList(),
    val lastMove: String? = null,
    val wrong: String? = null,
    val hint: Hint? = null,
    val showCoordinates: Boolean = true,
    val enabled: Boolean = true,
)

fun boardSquares(orientation: Side): List<Int> =
    (0 until 64).map { index ->
        val row = index / 8
        val column = index % 8
        if (orientation == Side.WHITE) {
            (7 - row) * 8 + column
        } else {
            row * 8 + (7 - column)
        }
    }

fun isLightSquare(square: Int): Boolean = (square / 8 + square % 8) % 2 == 1

fun pieceName(piece: Char): String {
    val side =
        if (sideOf(piece) == Side.WHITE) {
            "white"
        } else {
            "black"
        }
    val type =
        when (piece.lowercaseChar()) {
            'p' -> "pawn"
            'n' -> "knight"
            'b' -> "bishop"
            'r' -> "rook"
            'q' -> "queen"
            else -> "king"
        }
    return "$side $type"
}

fun squareLabel(
    square: Int,
    piece: Char?,
): String =
    if (piece == null) {
        squareName(square)
    } else {
        "${squareName(square)}, ${pieceName(piece)}"
    }

fun pieceDrawable(piece: Char): Int =
    when (piece) {
        'K' -> R.drawable.chess_piece_white_king
        'Q' -> R.drawable.chess_piece_white_queen
        'R' -> R.drawable.chess_piece_white_rook
        'B' -> R.drawable.chess_piece_white_bishop
        'N' -> R.drawable.chess_piece_white_knight
        'P' -> R.drawable.chess_piece_white_pawn
        'k' -> R.drawable.chess_piece_black_king
        'q' -> R.drawable.chess_piece_black_queen
        'r' -> R.drawable.chess_piece_black_rook
        'b' -> R.drawable.chess_piece_black_bishop
        'n' -> R.drawable.chess_piece_black_knight
        else -> R.drawable.chess_piece_black_pawn
    }

@Composable
fun ChessBoard(
    board: BoardUi,
    onSquare: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val squares = boardSquares(board.orientation)
    Column(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .testTag("board"),
    ) {
        for (row in 0 until 8) {
            Row(Modifier.weight(1f)) {
                for (column in 0 until 8) {
                    val index = row * 8 + column
                    Square(
                        board = board,
                        square = squares[index],
                        rankLabel = column == 0,
                        fileLabel = row == 7,
                        onSquare = onSquare,
                        modifier = Modifier.weight(1f).fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun Square(
    board: BoardUi,
    square: Int,
    rankLabel: Boolean,
    fileLabel: Boolean,
    onSquare: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalChessColors.current
    val piece = board.position.board[square]
    val light = isLightSquare(square)
    val last = board.lastMove?.let(Move::parse)
    val wrong = board.wrong?.let(Move::parse)
    val isHint = board.hint != null && (board.hint.from == square || board.hint.to == square)
    val isTarget = square in board.targets
    val isSelected = board.selected == square
    val description =
        buildString {
            append(squareLabel(square, piece))
            if (isSelected) {
                append(", selected")
            }
            if (isHint) {
                append(", hint")
            }
            if (isTarget) {
                append(", can move here")
            }
        }
    val ink =
        if (light) {
            colors.dark
        } else {
            colors.light
        }
    Box(
        modifier
            .background(
                if (light) {
                    colors.light
                } else {
                    colors.dark
                },
            ).clickable(enabled = board.enabled) { onSquare(square) }
            .semantics {
                contentDescription = description
                selected = isSelected
            }.testTag(squareTag(square)),
    ) {
        if (last != null && (last.from == square || last.to == square)) {
            Box(Modifier.fillMaxSize().background(colors.last))
        }
        if (wrong != null && (wrong.from == square || wrong.to == square)) {
            Box(Modifier.fillMaxSize().background(colors.wrong))
        }
        if (isSelected) {
            Box(Modifier.fillMaxSize().background(colors.selected))
        }
        if (isHint) {
            Box(Modifier.fillMaxSize().border(4.dp, colors.hint))
        }
        if (piece != null) {
            Image(painterResource(pieceDrawable(piece)), null, Modifier.fillMaxSize().padding(3.dp))
        }
        if (isTarget) {
            if (piece == null) {
                Box(Modifier.align(Alignment.Center).fillMaxSize(0.3f).background(colors.move, CircleShape))
            } else {
                Box(Modifier.fillMaxSize().padding(2.dp).border(5.dp, colors.move, CircleShape))
            }
        }
        if (board.showCoordinates && rankLabel) {
            Text(
                "${square / 8 + 1}",
                color = ink,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 3.dp),
            )
        }
        if (board.showCoordinates && fileLabel) {
            Text(
                "${"abcdefgh"[square % 8]}",
                color = ink,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 3.dp),
            )
        }
    }
}
