package com.joclegg.puzzles.mines.engine

import kotlin.test.Test
import kotlin.test.assertEquals

class NotesTest {
    private val game = GameState(Board.decode("4 3 0 3.11"))

    @Test
    fun `given a number when noted then it is marked in that colour`() {
        // Act
        val notes = Notes().toggle(game, colour = 1, cell = 2)

        // Assert
        assertEquals(setOf(Note(1, 2)), notes.marks)
    }

    @Test
    fun `given hidden cells when noted in two colours then the cages overlap`() {
        // Act
        val notes =
            Notes()
                .toggle(game, colour = 0, cell = 3)
                .toggle(game, colour = 1, cell = 3)

        // Assert
        assertEquals(setOf(Note(0, 3), Note(1, 3)), notes.cages)
    }

    @Test
    fun `given a caged cell when noted again then it leaves the cage`() {
        // Act
        val notes = Notes().toggle(game, 0, 3).toggle(game, 0, 3)

        // Assert
        assertEquals(emptySet(), notes.cages)
    }

    @Test
    fun `given the last mark of a colour when cleared then its cage goes too`() {
        // Arrange
        val notes = Notes().toggle(game, 0, 2).toggle(game, 0, 3).toggle(game, 1, 3)

        // Act
        val cleared = notes.toggle(game, 0, 2)

        // Assert
        assertEquals(emptySet(), cleared.marks)
        assertEquals(setOf(Note(1, 3)), cleared.cages)
    }

    @Test
    fun `given an empty open cell when noted then nothing changes`() {
        // Act
        val notes = Notes().toggle(game, 0, 0)

        // Assert
        assertEquals(Notes(), notes)
    }
}
