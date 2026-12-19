package com.joclegg.puzzles.kakuro.engine

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class HexTest {
    @Test
    fun `given a seed when a hex puzzle is generated then it matches the web board`() {
        // Act
        val puzzle = Hex.generate(HEX_HARD_SIZE, 1)

        // Assert
        assertEquals(
            "8h;00000000081962000162375008546970074958200324758007100620056049100735168005687230071943500431960000000000;" +
                "13,17,21,28,29,36,37,41,53,68,83,86",
            puzzle.encode(),
        )
    }

    @Test
    fun `given a hex puzzle when it is encoded and decoded then its runs go three ways`() {
        // Act
        val puzzle = Puzzle.decode(Hex.generate(HEX_HARD_SIZE, 2).encode())

        // Assert
        assertEquals(37, puzzle.runs.size)
        assertEquals(
            3,
            puzzle.runs
                .map { it.direction }
                .toSet()
                .size,
        )
        assertEquals(true, puzzle.runs.all { it.cells.size in 2..MAX_DIGIT })
    }
}
