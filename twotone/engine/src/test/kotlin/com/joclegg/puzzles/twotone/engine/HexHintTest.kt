package com.joclegg.puzzles.twotone.engine

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class HexHintTest {
    private fun hexRow(text: String) = Grid(text.length, text.map { code -> Tile.entries.first { it.code == code } }, hex = true)

    @Test
    fun `given two reds before a gap when the gap is explained then red is ruled out for making three in a row`() {
        // Arrange
        val grid = hexRow("RR...")

        // Act
        val ruledOut = Hex.ruledOut(grid, 2, Tile.BLUE)

        // Assert
        assertEquals(listOf(Tile.RED to Why.RUN), ruledOut.map { it.tile to it.why })
    }

    @Test
    fun `given a line holding its share of red when another red is tried then red is ruled out for too many`() {
        // Arrange
        val grid = hexRow("R.R..")

        // Act
        val ruledOut = Hex.ruledOut(grid, 4, Tile.BLUE)

        // Assert
        assertEquals(listOf(Tile.RED to Why.MANY), ruledOut.map { it.tile to it.why })
    }
}
