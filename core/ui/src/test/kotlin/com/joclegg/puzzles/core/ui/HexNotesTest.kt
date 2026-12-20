package com.joclegg.puzzles.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class HexNotesTest {
    @Test
    fun `given seven digits when laid out then rows are two three two`() {
        val rows = hexNoteSpots(7).groupBy { it.y }.values.map { it.size }

        assertEquals(listOf(2, 3, 2), rows)
    }

    @Test
    fun `given nine digits when laid out then every digit is inside the hexagon`() {
        hexNoteSpots(9).forEach { spot ->
            val dy = abs(spot.y - 0.5f)
            val halfWidth =
                if (dy <= 0.25f) {
                    0.5f
                } else {
                    (0.5f - dy) * 2
                }
            assertTrue("digit ${spot.digit}", abs(spot.x - 0.5f) + 0.1f <= halfWidth)
        }
        assertEquals((1..9).toList(), hexNoteSpots(9).map { it.digit })
    }
}
