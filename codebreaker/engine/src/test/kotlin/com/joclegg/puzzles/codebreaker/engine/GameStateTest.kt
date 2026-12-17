package com.joclegg.puzzles.codebreaker.engine

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals

class GameStateTest {
    private val puzzle = Puzzle.decode("4 6 1 0123")

    private fun GameState.guess(vararg colours: Int) = colours.fold(this) { state, colour -> state.placePeg(colour) }.submit()

    @Test
    fun `given a solved code when shared then the score and feedback are included`() {
        val state = GameState(puzzle).guess(0, 2, 4, 5).guess(0, 1, 2, 3)

        assertEquals("Easy 2/10 · 0:42\n🟩🟨⬛⬛\n🟩🟩🟩🟩", state.shareText("Easy", "0:42"))
    }

    @ParameterizedTest
    @CsvSource("0123,0123,4,0", "0123,3210,0,4", "0011,0105,1,2", "0123,4444,0,0", "1122,1111,2,0")
    fun `given a code and a guess when scored then the pegs count right places and wrong places`(
        code: String,
        guess: String,
        exact: Int,
        partial: Int,
    ) {
        // Act
        val result = feedback(code.map { it.digitToInt() }, guess.map { it.digitToInt() })

        // Assert
        assertEquals(Feedback(exact, partial), result)
    }

    @Test
    fun `given an empty guess when the third slot is chosen then only that slot fills`() {
        // Act
        val state = GameState(puzzle).placePeg(2, target = 2)

        // Assert
        assertEquals(listOf(null, null, 2, null), state.draft)
        assertEquals(state, state.placePeg(3, target = 2))
        assertEquals(listOf(3, null, 2, null), state.placePeg(3).draft)
    }

    @Test
    fun `given two pegs placed when one is cleared then only that slot empties`() {
        // Arrange
        val state = GameState(puzzle).placePeg(4).placePeg(5)

        // Act
        val cleared = state.clearPeg(0)

        // Assert
        assertEquals(listOf(4, 5, null, null), state.draft)
        assertEquals(listOf(null, 5, null, null), cleared.draft)
    }

    @Test
    fun `given a part filled guess when submitted then nothing is guessed`() {
        // Act
        val state = GameState(puzzle).placePeg(1).submit()

        // Assert
        assertEquals(emptyList(), state.guesses)
    }

    @Test
    fun `given the code when guessed then the game is solved`() {
        // Act
        val state = GameState(puzzle).guess(0, 1, 2, 3)

        // Assert
        assertEquals(true, state.isSolved)
        assertEquals(false, state.isLost)
    }

    @Test
    fun `given every guess missed when the last is used then the game is lost and takes no more`() {
        // Arrange
        val lost = (1..MAX_GUESSES).fold(GameState(puzzle)) { state, _ -> state.guess(5, 5, 5, 5) }

        // Act
        val after = lost.guess(0, 1, 2, 3)

        // Assert
        assertEquals(true, lost.isLost)
        assertEquals(MAX_GUESSES, after.guesses.size)
    }

    @Test
    fun `given an extra guess when the usual guesses miss then one more guess can solve it`() {
        // Arrange
        val missed = (1..MAX_GUESSES).fold(GameState(puzzle, extraGuesses = 1)) { state, _ -> state.guess(5, 5, 5, 5) }

        // Act
        val after = missed.guess(*puzzle.code.toIntArray())

        // Assert
        assertEquals(false, missed.isLost)
        assertEquals(true, after.isSolved)
    }

    @Test
    fun `given an extra guess when restarted then only the usual guesses are left`() {
        // Arrange
        val retried = GameState(puzzle, extraGuesses = 1).guess(5, 5, 5, 5)

        // Act
        val restarted = retried.restart()

        // Assert
        assertEquals(GameState(puzzle), restarted)
    }

    @Test
    fun `given a hint when shown then the first wrong peg is revealed and kept`() {
        // Act
        val state = GameState(puzzle).placePeg(0).withHint()

        // Assert
        assertEquals(listOf(1), state.revealed)
        assertEquals(listOf(0, 1, null, null), state.draft)
        assertEquals(1, state.clearPeg(1).draft[1])
    }

    @Test
    fun `given progress when encoded and replayed then the game is restored`() {
        // Arrange
        val state = GameState(puzzle).guess(5, 4, 3, 2).withHint()

        // Act
        val restored = GameState.replay(puzzle, ProgressCodec.decode(ProgressCodec.encode(state.progress)))

        // Assert
        assertEquals("5432;0", ProgressCodec.encode(state.progress))
        assertEquals(state, restored)
    }
}
