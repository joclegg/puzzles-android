package com.joclegg.puzzles.mines.engine

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class GeneratorTest {
    @Test
    fun `given the levels when they are listed by difficulty then hex goes easiest first and the saved order stays`() {
        // Assert
        assertEquals(listOf(Level.EASY, Level.MEDIUM, Level.HARD, Level.HEX_EASY, Level.HEX, Level.HEX_HARD), Level.BY_DIFFICULTY)
        assertEquals(listOf(Level.EASY, Level.MEDIUM, Level.HARD, Level.HEX, Level.HEX_EASY, Level.HEX_HARD), Level.entries.toList())
    }

    @ParameterizedTest
    @EnumSource(Level::class)
    fun `given a level when a board is generated then it opens safely and solves without guessing`(level: Level) {
        // Act
        val board = Generator.generate(level, seed = 42)

        // Assert
        assertEquals(level.mines, board.mineTotal)
        assertEquals(level.columns * level.rows, board.cells)
        assertEquals(0, board.mineCount(board.start))
        assertEquals(false, board.mines[board.start])
        assertEquals(true, Solver.solves(board))
    }

    @Test
    fun `given seed 42 when an easy board is generated then it matches the web app`() {
        // Act
        val board = Generator.generate(Level.EASY, 42)

        // Assert
        assertEquals("9 9 71 1.8.13.19.20.43.64.73.75.76", board.encode())
    }

    @ParameterizedTest
    @EnumSource(Level::class)
    fun `given the daily seed for 29 November 2026 when generated then it matches the web app`(level: Level) {
        // Arrange
        val seed = LocalDate.parse("2026-11-29").toEpochDay() * 7_919L + level.ordinal
        val expected =
            mapOf(
                Level.EASY to "9 9 46 9.12.16.20.25.51.64.67.70.72",
                Level.MEDIUM to
                    "16 16 200 3.11.17.31.45.54.66.67.68.70.71.72.74.75.90.95.97.104.116.135.143.152.157.158.163.164.166.167.174.179.194.207.210.213.220.224.232.233.249.251",
                Level.HARD to
                    "16 30 222 12.28.33.37.45.47.53.58.59.60.69.71.72.74.79.82.85.86.102.105.113.118.120.121.124.125.130.131.134.139.146.155.176.186.188.197.210.211.214.219.231.233.236.242.246.251.252.253.254.255.256.265.269.281.285.287.291.292.293.295.303.305.314.315.316.317.320.326.330.331.343.349.357.358.364.371.378.383.392.397.398.405.406.407.409.416.419.422.424.428.431.440.445.449.454.463.469.471.474",
                Level.HEX to "7 13 84 2.5.6.15.35.44.45.47.49.51.59.63.65.66.70.76.82.88 h",
                Level.HEX_EASY to "7 9 51 5.6.8.11.16.19.38.54.56 h",
                Level.HEX_HARD to
                    "9 17 49 4.13.16.17.19.23.24.27.30.31.32.37.42.47.53.54.62.69.70.84.87.93.96.97.98.99.103.105.118.123.125.126.130.134.138.143 h",
            )

        // Act
        val board = Generator.generate(level, seed)

        // Assert
        assertEquals(expected[level], board.encode())
    }
}
