package com.joclegg.puzzles.mines.ui

import com.joclegg.puzzles.mines.core.data.PuzzleRef
import com.joclegg.puzzles.mines.engine.Hint
import com.joclegg.puzzles.mines.engine.Level
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun Level.label(): String =
    when (this) {
        Level.HEX_EASY -> "Hex easy"
        Level.HEX -> "Hex medium"
        Level.HEX_HARD -> "Hex hard"
        else -> name.lowercase().replaceFirstChar { it.uppercase() }
    }

fun Level.modeLabel(): String =
    when (this) {
        Level.HEX_EASY -> "Easy"
        Level.HEX -> "Medium"
        Level.HEX_HARD -> "Hard"
        else -> label()
    }

fun PuzzleRef.title(): String =
    if (isDaily) {
        val date = LocalDate.parse(id.removePrefix(PuzzleRef.DAILY_PREFIX).substringBefore('_'))
        "Daily · ${date.format(DateTimeFormatter.ofPattern("d MMM"))} · ${level.label()}"
    } else {
        level.label()
    }

fun Hint.message(): String =
    when (this) {
        is Hint.WrongFlags -> {
            if (cells.size == 1) {
                "This flag is not on a mine."
            } else {
                "These ${cells.size} flags are not on mines."
            }
        }

        is Hint.Safe -> {
            "The numbers around this cell show it is safe to open."
        }

        is Hint.Mine -> {
            "The numbers around this cell show it hides a mine."
        }
    }
