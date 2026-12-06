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
        assertEquals(
            setOf(R.string.alternative_blocks, R.string.alternative_squares),
            setOf(names["Two Tone"], names["Sightlines"]),
        )
        assertEquals(
            setOf(R.string.alternative_number_blocks, R.string.alternative_number_squares),
            setOf(names["Sudoku"], names["Kakuro"]),
        )
        assertEquals(
            setOf(R.string.alternative_words_1, R.string.alternative_words_2, R.string.alternative_words_3),
            setOf(names["Five Letters"], names["Word Wheel"], names["Crossword"]),
        )
        assertTrue(names["Mines"] in setOf(R.string.alternative_shortsightedlines, R.string.alternative_oopsquares))
        assertEquals(R.string.alternative_colour_words, names.getValue("Code Breaker"))
        assertEquals(R.string.alternative_rectangles, names.getValue("Slide Out"))
        assertEquals(R.string.alternative_horse_squares, names.getValue("Chess"))
        assertEquals(R.string.alternative_card_stacks, names.getValue("Solitaire"))
    }
}
