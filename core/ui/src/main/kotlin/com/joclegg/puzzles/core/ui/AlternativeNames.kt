package com.joclegg.puzzles.core.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import kotlin.random.Random

val LocalAlternativeNames = staticCompositionLocalOf { false }

object AlternativeNames {
    private val session = assignments(Random.Default)

    fun assignments(random: Random): Map<String, Int> {
        val shapes = listOf(R.string.alternative_blocks, R.string.alternative_squares).shuffled(random)
        val numbers = listOf(R.string.alternative_number_blocks, R.string.alternative_number_squares).shuffled(random)
        val words = listOf(R.string.alternative_words_1, R.string.alternative_words_2, R.string.alternative_words_3).shuffled(random)
        val mines = listOf(R.string.alternative_shortsightedlines, R.string.alternative_oopsquares).random(random)
        return mapOf(
            "Two Tone" to shapes[0],
            "Sightlines" to shapes[1],
            "Sudoku" to numbers[0],
            "Kakuro" to numbers[1],
            "Five Letters" to words[0],
            "Word Wheel" to words[1],
            "Crossword" to words[2],
            "Mines" to mines,
            "Code Breaker" to R.string.alternative_colour_words,
            "Slide Out" to R.string.alternative_rectangles,
            "Chess" to R.string.alternative_horse_squares,
            "Solitaire" to R.string.alternative_card_stacks,
        )
    }

    fun name(
        context: Context,
        title: String,
        enabled: Boolean,
    ): String = session[title]?.takeIf { enabled }?.let(context::getString) ?: title

    fun fiveLettersText(
        context: Context,
        text: String,
        enabled: Boolean,
    ): String {
        if (!enabled) {
            return text
        }
        val original = "Five Letters"
        val alias = name(context, original, enabled)
        if (text.startsWith(original)) {
            return alias + text.removePrefix(original)
        }
        return context.getString(R.string.alternative_game_title, alias, text)
    }
}

@Composable
fun gameName(title: String): String = AlternativeNames.name(LocalContext.current, title, LocalAlternativeNames.current)
