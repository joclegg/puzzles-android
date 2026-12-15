package com.joclegg.puzzles.mines.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameStateTest {
    private val board = Board.decode("4 3 0 3.11")

    @Test
    fun `given a new game when started then the area around the start is open`() {
        // Act
        val state = GameState(board)

        // Assert
        assertEquals(List(3) { listOf(true, true, true, false) }.flatten(), state.opened)
    }

    @Test
    fun `given a mine when opened then the game is lost`() {
        // Act
        val state = GameState(board).open(3)

        // Assert
        assertEquals(true, state.isLost)
        assertEquals(3, state.exploded)
    }

    @Test
    fun `given a lost board when retried then only the mine is undone`() {
        // Arrange
        val lost = GameState(board).flag(7).open(3)

        // Act
        val state = lost.retry()

        // Assert
        assertEquals(false, state.isLost)
        assertEquals(listOf(Move(MoveKind.FLAG, 7)), state.moves)
    }

    @Test
    fun `given the last safe cell when opened then the game is solved`() {
        // Act
        val state = GameState(board).open(7)

        // Assert
        assertEquals(true, state.isSolved)
    }

    @Test
    fun `given a flagged cell when opened then nothing happens`() {
        // Act
        val state = GameState(board).flag(3).open(3)

        // Assert
        assertNull(state.exploded)
    }

    @Test
    fun `given a number with its mines flagged when tapped then the cells around it open`() {
        // Act
        val state = GameState(board).flag(3).flag(11).open(6)

        // Assert
        assertEquals(true, state.opened[7])
    }

    @Test
    fun `given a number missing flags when tapped then no move is made`() {
        // Act
        val state = GameState(board).open(6)

        // Assert
        assertEquals(emptyList(), state.moves)
    }

    @Test
    fun `given a flag when placed twice then it is removed and the count goes back`() {
        // Act
        val once = GameState(board).flag(3)
        val twice = once.flag(3)

        // Assert
        assertEquals(1, once.flagsLeft)
        assertEquals(2, twice.flagsLeft)
    }

    @Test
    fun `given a flag when undone then it is gone`() {
        // Act
        val state = GameState(board).flag(3).undo()

        // Assert
        assertEquals(false, state.flagged[3])
    }

    @Test
    fun `given a wrong flag when a hint is shown then it points at the flag`() {
        // Act
        val state = GameState(board).flag(7).withHint()

        // Assert
        assertEquals(Hint.WrongFlags(listOf(7)), state.hint)
    }

    @Test
    fun `given a new game when a hint is shown then it points at the first deduced mine`() {
        // Act
        val state = GameState(board).withHint()

        // Assert
        assertEquals(Hint.Mine(listOf(3)), state.hint)
    }

    @Test
    fun `given the mines flagged when a hint is shown then it points at a safe cell`() {
        // Act
        val state = GameState(board).flag(3).flag(11).withHint()

        // Assert
        assertEquals(Hint.Safe(listOf(7)), state.hint)
    }

    @Test
    fun `given moves when encoded and replayed then the game is restored`() {
        // Arrange
        val state = GameState(board).flag(3).flag(11).open(6)

        // Act
        val restored = GameState.replay(board, MoveCodec.decode(MoveCodec.encode(state.moves)))

        // Assert
        assertEquals("f3,f11,o6", MoveCodec.encode(state.moves))
        assertEquals(state, restored)
    }

    @Test
    fun `given a number missing flags when asked for flag targets then its hidden neighbours are offered`() {
        // Act
        val targets = GameState(board).flagTargets(2)

        // Assert
        assertEquals(listOf(3, 7), targets)
    }

    @Test
    fun `given a number with all its flags when asked for flag targets then nothing is offered`() {
        // Act
        val targets = GameState(board).flag(3).flagTargets(2)

        // Assert
        assertEquals(emptyList(), targets)
    }

    @Test
    fun `given an empty or hidden cell when asked for flag targets then nothing is offered`() {
        // Act
        val state = GameState(board)

        // Assert
        assertEquals(emptyList(), state.flagTargets(0))
        assertEquals(emptyList(), state.flagTargets(3))
    }
}
