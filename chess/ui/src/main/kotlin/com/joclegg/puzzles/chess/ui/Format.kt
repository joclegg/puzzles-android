package com.joclegg.puzzles.chess.ui

import com.joclegg.puzzles.chess.engine.GameState
import com.joclegg.puzzles.chess.engine.Side
import com.joclegg.puzzles.chess.core.data.PuzzleRef
import com.joclegg.puzzles.chess.engine.Level
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun Level.label(): String = name.lowercase().replaceFirstChar { it.uppercase() }

fun PuzzleRef.title(): String =
    if (isDaily) {
        val date = LocalDate.parse(id.removePrefix(PuzzleRef.DAILY_PREFIX).substringBefore('_'))
        "Daily · ${date.format(DateTimeFormatter.ofPattern("d MMM"))} · ${level.label()}"
    } else {
        level.label()
    }

fun statusText(
    game: GameState,
    settling: Boolean,
): String {
    val side =
        if (game.puzzle.player == Side.WHITE) {
            "White"
        } else {
            "Black"
        }
    val mate = game.puzzle.mateIn
    return when {
        game.isSolved -> "Solved"
        game.wrong != null -> "Not the best move. Try again."
        settling -> "Correct"
        game.moves.isNotEmpty() -> "Correct! Keep going."
        mate == null -> "$side to play"
        else -> "$side to play, mate in $mate"
    }
}
