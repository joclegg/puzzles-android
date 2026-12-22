package com.joclegg.puzzles.sightlines.engine

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals

class GridTest {
    @Test
    fun `given the sizes when they are listed then squares come first and hex boards follow, easiest first`() {
        // Assert
        assertEquals(listOf(4, 5, 6, 7, 8, 9, 11, 10, 12), SIZES)
    }

    @ParameterizedTest
    @CsvSource(
        "BBB. .... .... ....,0,2,6",
        "BBRB B... B... R...,0,3,3",
        "BRBB .... .... ....,0,0,3",
        "B... B... B... B...,5,1,6",
    )
    fun `given a grid when a cell looks along its row and column then it sees blue dots up to the first red`(
        text: String,
        cell: Int,
        seen: Int,
        reach: Int,
    ) {
        // Arrange
        val grid = Grid.parse(4, text)

        // Act
        val result = grid.seen(cell) to Direction.SQUARE.sumOf { grid.reach(cell, it) }

        // Assert
        assertEquals(seen to reach, result)
    }
}
