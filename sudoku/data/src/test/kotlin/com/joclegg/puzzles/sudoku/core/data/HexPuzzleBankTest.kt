package com.joclegg.puzzles.sudoku.core.data

import com.joclegg.puzzles.sudoku.engine.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HexPuzzleBankTest {
    private val bank = PuzzleBank { error("Hex modes read no bank file") }

    @Test
    fun `given a hex mode when a puzzle is picked then it is generated on a 49 cell board`() {
        // Act
        val classic = bank.get(GameMode.HEX, Difficulty.EASY, 1)
        val killer = bank.get(GameMode.KILLER_HEX, Difficulty.MEDIUM, 1)

        // Assert
        assertEquals("hex_easy:1", classic.id)
        assertEquals(49, classic.puzzle.givens.size)
        assertEquals(49, killer.puzzle.givens.size)
        assertTrue(killer.puzzle.cages.isNotEmpty())
    }

    @Test
    fun `given a killer hex daily id when it is parsed then it is not taken for killer`() {
        // Act
        val parsed = DailyIds.parse("daily_killer_hex_easy:2026-12-19")

        // Assert
        assertEquals(GameMode.KILLER_HEX, parsed?.first)
    }
}
