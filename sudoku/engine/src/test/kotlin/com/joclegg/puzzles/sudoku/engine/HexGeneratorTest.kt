package com.joclegg.puzzles.sudoku.engine

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HexGeneratorTest {
    @Test
    fun `given the hex grid when its houses are listed then it has seven flowers of seven and no house longer than seven`() {
        assertEquals(49, Grid.HEX.cells)
        assertEquals(List(7) { 7 }, Grid.HEX.boxes.map { it.size })
        assertEquals(7, Grid.HEX.houses.maxOf { it.size })
    }

    @Test
    fun `given seed 1 when a hex puzzle is generated then it matches the other apps and singles solve it`() {
        val puzzle = HexGenerator.generate(1)
        assertTrue(HexGenerator.solvesBySingles(puzzle.givens))
        assertEquals(
            "0000000000000000100005030000270000100000060030000|2734127275634134127565634127275634134127565634156|",
            PuzzleCodec.encode(puzzle),
        )
    }
}
