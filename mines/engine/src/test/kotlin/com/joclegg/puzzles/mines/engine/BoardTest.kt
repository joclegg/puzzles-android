package com.joclegg.puzzles.mines.engine

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals

class BoardTest {
    @ParameterizedTest
    @CsvSource("0,1 3 4", "4,0 1 2 3 5 6 7 8", "8,4 5 7")
    fun `given a cell when its neighbours are listed then only cells on the board are included`(
        cell: Int,
        expected: String,
    ) {
        // Arrange
        val board = Board.decode("3 3 0 ")

        // Act
        val around = board.neighbours(cell)

        // Assert
        assertEquals(expected.split(' ').map { it.toInt() }, around)
    }

    @Test
    fun `given an empty corner when opened then the empty area and its numbered edge open`() {
        // Arrange
        val board = Board.decode("3 3 0 8")
        val none = List(9) { false }

        // Act
        val opened = board.openFrom(none, none, 0)

        // Assert
        assertEquals(List(8) { true } + false, opened)
    }

    @Test
    fun `given a board when encoded and decoded then it is unchanged`() {
        // Arrange
        val board = Generator.generate(Level.EASY, 3)

        // Act
        val decoded = Board.decode(board.encode())

        // Assert
        assertEquals(board, decoded)
    }

    @Test
    fun `given a board that needs a guess when solved then the solver gives up`() {
        // Act
        val solves = Solver.solves(Board.decode("2 2 0 1.2"))

        // Assert
        assertEquals(false, solves)
    }
}
