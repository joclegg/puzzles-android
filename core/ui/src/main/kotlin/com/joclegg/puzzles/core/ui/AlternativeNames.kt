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
        val shapes = listOf(R.string.alternative_blocks, R.string.alternative_squares, R.string.alternative_hexes).shuffled(random)
        val numbers =
            listOf(
                R.string.alternative_number_blocks,
                R.string.alternative_number_squares,
                R.string.alternative_number_hexes,
            ).shuffled(random)
        val words = listOf(R.string.alternative_words_1, R.string.alternative_words_2, R.string.alternative_words_3).shuffled(random)
        val mines = listOf(R.string.alternative_oopsquares, R.string.alternative_noopsquares).random(random)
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

    fun hasHexName(
        title: String,
        enabled: Boolean,
        names: Map<String, Int> = session,
    ): Boolean = enabled && names[title] in hexNames

    private val hexNames = setOf(R.string.alternative_hexes, R.string.alternative_number_hexes)

    private val oopsquaresRules =
        listOf(
            "boom" to "oops",
            "try again" to "un-oops me",
            "new board" to "fresh oopsquares",
            "home" to "noop",
            "every cell that is not a mine" to "every noopsquare",
            "it is safe to open" to "it is a noopsquare",
            "this flag is not on a mine" to "this is not an oopsquare",
            "flags are not on mines" to "are not oopsquares",
            "flag the cells you know are mines" to "flag the oopsquares you know",
            "place flags" to "place oopsquares",
            "flag mode" to "oopsquare mode",
            "a mine" to "an oopsquare",
            "mines" to "oopsquares",
            "mine" to "oopsquare",
        ).map { (pattern, replacement) -> Regex("\\b$pattern\\b", RegexOption.IGNORE_CASE) to replacement }

    fun oopsquaresText(text: String): String =
        oopsquaresRules.fold(text) { current, (pattern, replacement) ->
            pattern.replace(current) { match ->
                if (match.value.first().isUpperCase()) {
                    replacement.replaceFirstChar { it.uppercase() }
                } else {
                    replacement
                }
            }
        }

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
fun minesText(text: String): String =
    if (LocalAlternativeNames.current) {
        AlternativeNames.oopsquaresText(text)
    } else {
        text
    }

@Composable
fun gameName(title: String): String = AlternativeNames.name(LocalContext.current, title, LocalAlternativeNames.current)

@Composable
fun hasHexName(title: String): Boolean = AlternativeNames.hasHexName(title, LocalAlternativeNames.current)

@Composable
fun homeTitle(
    title: String,
    hex: Boolean,
    hexTitle: String? = null,
): String =
    when {
        hex && hexTitle != null && !LocalAlternativeNames.current -> hexTitle
        else -> gameName(title)
    }
