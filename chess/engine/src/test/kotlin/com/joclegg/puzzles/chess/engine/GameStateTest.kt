package com.joclegg.puzzles.chess.engine

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val MATE_IN_ONE =
    "0000H|r4rk1/pp3ppp/8/2bqp2b/3N4/P2Bn2P/1PPN1P2/R1BQ1RK1 w - - 1 15|d1h5 d5g2|916|mate mateIn1 middlegame oneMove|"
private const val TACTIC = "000o3|8/2p1k3/6p1/1p1P1p2/1P3P2/3K2Pp/7P/8 b - - 1 43|e7d6 d3d4 g6g5 f4g5|959|crushing endgame|"
private const val TWO_MATES = "two|6k1/5ppp/8/8/8/8/1Q6/R3K3 b - - 0 1|g8h8 a1a8|900|mate mateIn1|"
private const val PROMOTION = "p|4k3/1P6/8/8/8/8/8/4K2r b - - 0 1|h1h2 b7b8q|900|mate|"

class GameStateTest {
    @Test
    fun `given a puzzle line when it is read then the setup move is played and the solver has the other side`() {
        // Act
        val puzzle = Puzzle.decode(MATE_IN_ONE)

        // Assert
        assertEquals("d1h5", puzzle.setup)
        assertEquals(listOf("d5g2"), puzzle.solution)
        assertEquals(Side.BLACK, puzzle.player)
        assertEquals(1, puzzle.mateIn)
        assertNull(Puzzle.decode(TACTIC).mateIn)
    }

    @Test
    fun `given a right move when it is played then the opponent replies`() {
        // Act
        val game = GameState(Puzzle.decode(TACTIC)).play("d3d4")

        // Assert
        assertEquals(listOf("d3d4", "g6g5"), game.moves)
        assertNull(game.wrong)
    }

    @Test
    fun `given a legal wrong move when it is played then it is marked and not kept`() {
        // Act
        val game = GameState(Puzzle.decode(TACTIC)).play("d3e3")

        // Assert
        assertEquals(emptyList(), game.moves)
        assertEquals("d3e3", game.wrong)
    }

    @Test
    fun `given an illegal move when it is played then nothing changes`() {
        // Arrange
        val start = GameState(Puzzle.decode(TACTIC))

        // Act
        val game = start.play("d3d6")

        // Assert
        assertSame(start, game)
    }

    @Test
    fun `given the last move when it is played then the puzzle is solved`() {
        // Act
        val game = GameState(Puzzle.decode(TACTIC)).play("d3d4").play("f4g5")

        // Assert
        assertTrue(game.isSolved)
    }

    @Test
    fun `given another mating move when it is played then it solves the puzzle`() {
        // Act
        val game = GameState(Puzzle.decode(TWO_MATES)).play("b2b8")

        // Assert
        assertTrue(game.isSolved)
    }

    @Test
    fun `given a hint when it is asked for twice then it shows the piece then the square`() {
        // Act
        val once = GameState(Puzzle.decode(TACTIC)).withHint()
        val twice = once.withHint()

        // Assert
        assertEquals(Hint(squareOf("d3"), null), once.hint)
        assertEquals(Hint(squareOf("d3"), squareOf("d4")), twice.hint)
    }

    @Test
    fun `given a right move and its reply when undone then both are taken back`() {
        // Act
        val game = GameState(Puzzle.decode(TACTIC)).play("d3d4").undo()

        // Assert
        assertEquals(emptyList(), game.moves)
    }

    @Test
    fun `given a puzzle when the solution is shown then the whole line is played`() {
        // Act
        val game = GameState(Puzzle.decode(TACTIC)).revealSolution()

        // Assert
        assertEquals(listOf("d3d4", "g6g5", "f4g5"), game.moves)
        assertTrue(game.isSolved)
    }

    @Test
    fun `given taps on the player's piece and a legal square when read then they make a move`() {
        // Arrange
        val game = GameState(Puzzle.decode(TACTIC))
        val king = squareOf("d3")

        // Act
        val first = game.tap(null, king)
        val second = game.tap(king, squareOf("d4"))

        // Assert
        assertEquals(Selection(king, null), first)
        assertEquals(Selection(null, king to squareOf("d4")), second)
    }

    @Test
    fun `given a tap on an opponent's piece when read then nothing is selected`() {
        // Act
        val selection = GameState(Puzzle.decode(TACTIC)).tap(null, squareOf("d6"))

        // Assert
        assertEquals(Selection(null, null), selection)
    }

    @Test
    fun `given a pawn reaching the last rank when checked then it is a promotion`() {
        // Arrange
        val game = GameState(Puzzle.decode(PROMOTION))

        // Act
        val promotes = game.isPromotion(squareOf("b7"), squareOf("b8"))

        // Assert
        assertTrue(promotes)
    }

    @Test
    fun `given a right move when the reply is held back then only the player's move shows`() {
        // Act
        val game = GameState(Puzzle.decode(TACTIC)).play("d3d4").withoutReply()

        // Assert
        assertEquals(listOf("d3d4"), game.moves)
    }
}
