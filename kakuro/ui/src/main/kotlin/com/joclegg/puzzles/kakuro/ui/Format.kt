package com.joclegg.puzzles.kakuro.ui

import androidx.compose.ui.res.stringResource
import com.joclegg.puzzles.kakuro.core.data.PuzzleRef
import com.joclegg.puzzles.kakuro.engine.HEX_EASY_SIZE
import com.joclegg.puzzles.kakuro.engine.HEX_HARD_SIZE
import com.joclegg.puzzles.kakuro.engine.HEX_SIZE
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
