package com.joclegg.puzzles.fiveletters.engine

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate
import kotlin.test.assertEquals

class GameStateTest {
    private val words = Words(answers = listOf("crane", "slate", "trace"), guesses = listOf("adieu", "audio", "crate", "react", "stale"))

    private fun GameState.enter(word: String) = word.fold(this) { state, letter -> state.type(letter) }.submit(words)

    @Test
    fun `given a typed word when it is submitted then it becomes a guess and typing clears`() {
        // Act
        val after = GameState("CRANE").enter("adieu")

        // Assert
        assertEquals(listOf("ADIEU") to "", after.guesses to after.draftWord)
    }

    @ParameterizedTest
    @CsvSource("cra,TOO_SHORT", "zzzzz,NOT_A_WORD")
    fun `given an unacceptable word when it is submitted then it is rejected and kept`(
        word: String,
        rejection: Rejection,
    ) {
        // Act
        val after = GameState("CRANE").enter(word)

        // Assert
        assertEquals(Triple(emptyList<String>(), word.uppercase(), rejection), Triple(after.guesses, after.draftWord, after.rejection))
    }

    @Test
    fun `given hard mode and a green letter when a guess drops it then it is rejected`() {
        // Arrange
        val game = GameState("CRANE", hardMode = true).enter("crate")

        // Act
        val after = game.enter("adieu")

        // Assert
        assertEquals(Rejection.MUST_USE_HINTS, after.rejection)
    }

    @Test
    fun `given hard mode when a guess keeps every hint then it is accepted`() {
        // Arrange
        val game = GameState("CRANE", hardMode = true).enter("react")

        // Act
        val after = game.enter("trace")

        // Assert
        assertEquals(2, after.guesses.size)
    }

    @Test
    fun `given a chosen slot when a letter is typed then it goes there and the next fills the first gap`() {
        // Act
        val after = GameState("CRANE").type('e', slot = 4).type('c')

        // Assert
        assertEquals(listOf('C', null, null, null, 'E'), after.draft)
    }

    @Test
    fun `given a filled slot when a letter is typed into it then nothing changes`() {
        // Arrange
        val game = GameState("CRANE").type('c')

        // Act
        val after = game.type('x', slot = 0)

        // Assert
        assertEquals(game, after)
    }

    @Test
    fun `given a full row when one slot is cleared then the rest stay`() {
        // Arrange
        val game = "crane".fold(GameState("CRANE")) { state, letter -> state.type(letter) }

        // Act
        val after = game.clear(1)

        // Assert
        assertEquals(listOf('C', null, 'A', 'N', 'E'), after.draft)
    }

    @Test
    fun `given a gap when delete is pressed then the last letter goes`() {
        // Arrange
        val game = GameState("CRANE").type('c').type('e', slot = 4)

        // Act
        val after = game.delete()

        // Assert
        assertEquals(listOf('C', null, null, null, null), after.draft)
    }

    @Test
    fun `given a row with a gap when it is submitted then it is too short`() {
        // Act
        val after = GameState("CRANE").type('e', slot = 4).submit(words)

        // Assert
        assertEquals(Rejection.TOO_SHORT, after.rejection)
    }

    @Test
    fun `given the answer when it is guessed then the game is won and further typing does nothing`() {
        // Arrange
        val game = GameState("CRANE").enter("adieu").enter("crane")

        // Act
        val after = game.type('a')

        // Assert
        assertEquals(true to "", after.isWon to after.draftWord)
    }

    @Test
    fun `given six wrong guesses when the last is submitted then the game is lost`() {
        // Act
        val after = (1..6).fold(GameState("CRANE")) { state, _ -> state.enter("adieu") }

        // Assert
        assertEquals(true, after.isLost)
    }

    @Test
    fun `given an extra guess when six guesses miss then the seventh can win`() {
        // Arrange
        val missed = (1..6).fold(GameState("CRANE", extraGuesses = 1)) { state, _ -> state.enter("adieu") }

        // Act
        val after = missed.enter("crane")

        // Assert
        assertEquals(false to true, missed.isLost to after.isWon)
    }

    @Test
    fun `given a won game when it is shared then the grid shows colours and no letters`() {
        // Arrange
        val game = GameState("CRANE").enter("trace").enter("crane")

        // Act
        val text = game.shareText("Five Letters 1")

        // Assert
        assertEquals("Five Letters 1 2/6\n\n⬜🟩🟩🟨🟩\n🟩🟩🟩🟩🟩", text)
    }

    @Test
    fun `given guesses when the keyboard is coloured then each letter shows its best mark`() {
        // Act
        val marks = GameState("CRANE").enter("react").enter("trace").letterMarks

        // Assert
        assertEquals(Mark.CORRECT, marks['R'])
        assertEquals(Mark.ABSENT, marks['T'])
    }

    @Test
    fun `given the same date when the daily word is picked twice then it matches, and the next day differs`() {
        // Arrange
        val big = Words((1..50).map { "w${it.toString().padStart(4, 'a')}".take(5) }, emptyList())
        val day = LocalDate.of(2026, 11, 1)

        // Act
        val words = listOf(big.daily(day), big.daily(day), big.daily(day.plusDays(1)))

        // Assert
        assertEquals(words[0], words[1])
        assertEquals(true, words[0] != words[2])
        assertEquals(8, Words.dayNumber(day))
    }

    @Test
    fun `given answers when one is appended then every earlier daily word stays the same`() {
        // Arrange
        val answers = (0 until 944).map { index -> (0 until 5).map { 'a' + (index shr (it * 2) and 3) + it * 4 }.joinToString("") }
        val before = Words(answers, emptyList())
        val after = Words(answers + "zesty", emptyList())
        val days = (0L until 944L).map { Words.FIRST_DAY.plusDays(it) }

        // Act
        val changed = days.filter { before.daily(it) != after.daily(it) }

        // Assert
        assertEquals(emptyList(), changed)
        assertEquals("ZESTY", after.daily(Words.FIRST_DAY.plusDays(944)))
    }

    @Test
    fun `given an answer missing from the word list when it is guessed then it is accepted and wins`() {
        // Act
        val after = GameState("GEEKY").enter("geeky")

        // Assert
        assertEquals(true, after.isWon)
    }

    @Test
    fun `given a guess when a hint is asked for then it gives the first letter not yet found in place`() {
        // Arrange
        val game = GameState("CRANE", guesses = listOf("CLOUD"))

        // Act
        val hint = game.hintLetter()

        // Assert
        assertEquals(1 to 'R', hint)
    }

    @Test
    fun `given a game when the word is revealed then the game is over and lost`() {
        // Act
        val game = GameState("CRANE", guesses = listOf("CLOUD")).revealWord()

        // Assert
        assertEquals(true to true, game.isOver to game.isLost)
    }
}
