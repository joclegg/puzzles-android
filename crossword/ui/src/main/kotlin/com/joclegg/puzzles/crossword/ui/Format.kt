package com.joclegg.puzzles.crossword.ui

import com.joclegg.puzzles.crossword.core.data.PuzzleRef
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun sizeLabel(size: Int) =
    when (size) {
        11 -> "Small"
        13 -> "Medium"
        15 -> "Large"
        4 -> "Hex easy"
        5 -> "Hex medium"
        6 -> "Hex hard"
        else -> "$size x $size"
    }

fun modeSizeLabel(size: Int) =
    when (size) {
        11 -> "Small"
        13 -> "Medium"
        15 -> "Large"
        4 -> "Easy"
        5 -> "Medium"
        6 -> "Hard"
        else -> "$size x $size"
    }

fun PuzzleRef.title(): String =
    if (isDaily) {
        val date = LocalDate.parse(id.removePrefix(PuzzleRef.DAILY_PREFIX).substringBefore('_'))
        "Daily · ${date.format(DateTimeFormatter.ofPattern("d MMM"))} · ${sizeLabel(size)}"
    } else {
        sizeLabel(size)
    }
