package com.joclegg.puzzles.twotone.ui

import androidx.compose.ui.res.stringResource
import com.joclegg.puzzles.twotone.core.data.PuzzleRef
import com.joclegg.puzzles.twotone.engine.Deduction
import com.joclegg.puzzles.twotone.engine.HEX_EASY_SIZE
import com.joclegg.puzzles.twotone.engine.HEX_HARD_SIZE
import com.joclegg.puzzles.twotone.engine.HEX_SIZE
import com.joclegg.puzzles.twotone.engine.Hint
import com.joclegg.puzzles.twotone.engine.Reason
import com.joclegg.puzzles.twotone.engine.Tile
import com.joclegg.puzzles.twotone.engine.Why
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun sizeLabel(size: Int) =
    when (size) {
        HEX_EASY_SIZE -> "Hex easy"
        HEX_SIZE -> "Hex medium"
        HEX_HARD_SIZE -> "Hex hard"
        else -> "$size x $size"
    }

fun modeSizeLabel(size: Int) =
    when (size) {
        HEX_EASY_SIZE -> "Easy"
        HEX_SIZE -> "Medium"
        HEX_HARD_SIZE -> "Hard"
        else -> "$size x $size"
    }

fun PuzzleRef.title(): String =
    if (isDaily) {
        val date = LocalDate.parse(id.removePrefix(PuzzleRef.DAILY_PREFIX).substringBefore('_'))
        "Daily · ${date.format(DateTimeFormatter.ofPattern("d MMM"))} · ${sizeLabel(size)}"
    } else {
        sizeLabel(size)
    }

fun Hint.message(): String =
    when (this) {
        is Hint.Mistake -> {
            if (cells.size == 1) {
                "This tile is the wrong colour."
            } else {
                "These ${cells.size} tiles are the wrong colour."
            }
        }

        is Hint.Next -> {
            val line =
                if (deduction.line.isRow) {
                    "row"
                } else {
                    "column"
                }
            when (deduction.reason) {
                Reason.PAIR -> "Two tiles of the same colour sit side by side in this $line, so the tile next to them is the other colour."
                Reason.GAP -> "A gap between two tiles of the same colour in this $line must be the other colour."
                Reason.BALANCE -> "This $line already has half its tiles in one colour, so the rest are the other colour."
                Reason.HEX -> hexMessage(deduction)
                Reason.UNIQUE -> "Filling this $line one way would copy another $line, so it goes the other way."
            }
        }
    }

private fun Tile.colourName() = name.lowercase()

private fun hexMessage(deduction: Deduction): String {
    val reasons =
        deduction.ruledOut.map { out ->
            val colour = out.tile.colourName()
            when (out.why) {
                Why.RUN -> "$colour would make three ${colour}s in a row"
                Why.MANY -> "$colour would give a line too many ${colour}s"
                Why.ROOM -> "$colour would leave a line no room for the other colours"
            }
        }
    return "This tile must be ${deduction.tile.colourName()}: ${reasons.joinToString(", and ")}."
}
