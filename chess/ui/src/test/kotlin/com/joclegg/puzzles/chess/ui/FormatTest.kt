package com.joclegg.puzzles.chess.ui

import com.joclegg.puzzles.chess.engine.GameState
import com.joclegg.puzzles.chess.engine.Puzzle
import com.joclegg.puzzles.chess.engine.Side
import com.joclegg.puzzles.chess.engine.squareOf
import org.junit.Assert.assertEquals
import org.junit.Test

private const val MATE_IN_ONE =
    "0000H|r4rk1/pp3ppp/8/2bqp2b/3N4/P2Bn2P/1PPN1P2/R1BQ1RK1 w - - 1 15|d1h5 d5g2|916|mate mateIn1|"
private const val TACTIC = "000o3|8/2p1k3/6p1/1p1P1p2/1P3P2/3K2Pp/7P/8 b - - 1 43|e7d6 d3d4 g6g5 f4g5|959|crushing endgame|"

class FormatTest {
    @Test
    fun `given a mate in one for black when the status is shown then it says so`() {
        // Act
        val text = statusText(GameState(Puzzle.decode(MATE_IN_ONE)), settling = false)

        // Assert
        assertEquals("Black to play, mate in 1", text)
    }

    @Test
    fun `given a wrong move when the status is shown then it asks for another try`() {
        // Act
        val text = statusText(GameState(Puzzle.decode(TACTIC)).play("d3e3"), settling = false)

        // Assert
        assertEquals("Not the best move. Try again.", text)
    }

    @Test
    fun `given a right move when the status is shown then it encourages the player`() {
        // Act
        val text = statusText(GameState(Puzzle.decode(TACTIC)).play("d3d4"), settling = false)

        // Assert
        assertEquals("Correct! Keep going.", text)
    }

    @Test
    fun `given each side when the board is laid out then the player's pieces are at the bottom`() {
        // Act
        val white = boardSquares(Side.WHITE)
        val black = boardSquares(Side.BLACK)

        // Assert
        assertEquals(squareOf("a8"), white.first())
        assertEquals(squareOf("h1"), black.first())
    }

    @Test
    fun `given a square with a piece when it is labelled then the label names both`() {
        // Act
        val label = squareLabel(squareOf("g1"), 'N')

        // Assert
        assertEquals("g1, white knight", label)
    }
}
