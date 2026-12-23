package com.joclegg.puzzles.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AlternativeNamesTest {
    @Test
    fun `given all games when names are shuffled then every game gets a distinct alias from its pool`() {
        val names = AlternativeNames.assignments(Random(42))

        assertEquals(12, names.values.toSet().size)
        assertTrue(
            setOf(R.string.alternative_blocks, R.string.alternative_squares, R.string.alternative_hexes)
                .containsAll(setOf(names["Two Tone"], names["Sightlines"])),
        )
        assertTrue(
            setOf(R.string.alternative_number_blocks, R.string.alternative_number_squares, R.string.alternative_number_hexes)
                .containsAll(setOf(names["Sudoku"], names["Kakuro"])),
        )
        assertEquals(
            setOf(R.string.alternative_words_1, R.string.alternative_words_2, R.string.alternative_words_3),
            setOf(names["Five Letters"], names["Word Wheel"], names["Crossword"]),
        )
        assertTrue(names["Mines"] in setOf(R.string.alternative_oopsquares, R.string.alternative_noopsquares))
        assertEquals(R.string.alternative_colour_words, names.getValue("Code Breaker"))
        assertEquals(R.string.alternative_rectangles, names.getValue("Slide Out"))
        assertEquals(R.string.alternative_horse_squares, names.getValue("Chess"))
        assertEquals(R.string.alternative_card_stacks, names.getValue("Solitaire"))
    }

    @Test
    fun `given each alias when checking for a hex name then only the two hex names match`() {
        val names =
            mapOf(
                "Two Tone" to R.string.alternative_hexes,
                "Kakuro" to R.string.alternative_number_hexes,
                "Sightlines" to R.string.alternative_blocks,
                "Sudoku" to R.string.alternative_number_squares,
                "Mines" to R.string.alternative_oopsquares,
            )

        assertEquals(setOf("Two Tone", "Kakuro"), names.keys.filter { AlternativeNames.hasHexName(it, true, names) }.toSet())
        assertEquals(emptyList<String>(), names.keys.filter { AlternativeNames.hasHexName(it, false, names) })
    }

    @Test
    fun `given Mines copy when alternative names are on then mines are oopsquares and safe cells noopsquares`() {
        assertEquals("Oops! That was an oopsquare.", AlternativeNames.oopsquaresText("Boom! That was a mine."))
        assertEquals("Open every noopsquare.", AlternativeNames.oopsquaresText("Open every cell that is not a mine."))
        assertEquals("These 3 are not oopsquares.", AlternativeNames.oopsquaresText("These 3 flags are not on mines."))
        assertEquals("Un-oops me", AlternativeNames.oopsquaresText("Try again"))
        assertEquals("Fresh oopsquares", AlternativeNames.oopsquaresText("New board"))
        assertEquals("Noop", AlternativeNames.oopsquaresText("Home"))
        assertEquals("Oopsquare mode", AlternativeNames.oopsquaresText("Flag mode"))
    }
}
