package com.joclegg.puzzles.crossword.engine

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class HexTest {
    @Test
    fun `given a hex line when it is decoded then its words are found in three directions`() {
        // Act
        val answers = hex.words.map { word -> word.cells.map { hex.solution[it] }.joinToString("") }

        // Assert
        assertEquals(
            listOf("PAL", "ASK", "PEEK", "KNEW", "DUE", "RAGS", "TACKINESS", "PASSE", "FUR", "ULCER", "SCANNER"),
            answers,
        )
    }

    @Test
    fun `given a hex line when a down right word is found then it follows its line of hexes`() {
        // Act
        val word = hex.wordsIn(Direction.DOWN).first()

        // Assert
        assertEquals(Word(1, Direction.DOWN, listOf(0, 6, 13, 21, 30, 39, 47, 54, 60)), word)
    }

    @Test
    fun `given a hex puzzle when it is encoded and decoded then it is unchanged`() {
        // Act
        val decoded = Puzzle.decode(hex.encode())

        // Assert
        assertEquals(hex, decoded)
    }

    @Test
    fun `given a hex in three words when it is tapped again and again then it cycles through all three directions`() {
        // Arrange
        val start = GameState(hex).tapCell(38).tapCell(39)

        // Act
        val seen = generateSequence(start) { it.tapCell(39) }.take(4).map { it.direction }.toList()

        // Assert
        assertEquals(listOf(Direction.ACROSS, Direction.DOWN, Direction.DOWN_LEFT, Direction.ACROSS), seen)
    }

    @Test
    fun `given a down left word when the down arrow is pressed then it moves down that diagonal`() {
        // Arrange
        val game = GameState(hex).selectWord(hex.wordsIn(Direction.DOWN_LEFT).first())

        // Act
        val moved = game.arrow(Arrow.DOWN)

        // Assert
        assertEquals(2 to 7, game.selected to moved.selected)
    }

    @Test
    fun `given a down left word when letters are typed then the selection moves along it`() {
        // Arrange
        val game = GameState(hex).selectWord(hex.wordsIn(Direction.DOWN_LEFT).first())

        // Act
        val typed = game.typed("ULC")

        // Assert
        assertEquals(20 to Direction.DOWN_LEFT, typed.selected to typed.direction)
    }
}
