package com.joclegg.puzzles.codebreaker.ui

import com.joclegg.puzzles.codebreaker.core.data.PuzzleRef
import com.joclegg.puzzles.codebreaker.engine.Level
import java.time.LocalDate
import java.time.format.DateTimeFormatter

val COLOUR_NAMES = listOf("Red", "Orange", "Yellow", "Green", "Blue", "Purple", "Pink", "White")

fun Level.label(): String = name.lowercase().replaceFirstChar { it.uppercase() }

fun PuzzleRef.title(): String =
    if (isDaily) {
        val date = LocalDate.parse(id.removePrefix(PuzzleRef.DAILY_PREFIX).substringBefore('_'))
        "Daily · ${date.format(DateTimeFormatter.ofPattern("d MMM"))} · ${level.label()}"
    } else {
        level.label()
    }

fun guessesLeftLabel(left: Int): String =
    if (left == 1) {
        "1 guess left"
    } else {
        "$left guesses left"
    }
