package com.joclegg.puzzles.codebreaker.engine

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class GeneratorTest {
    @ParameterizedTest
    @EnumSource(Level::class)
    fun `given a level when a code is generated then it follows the level rules`(level: Level) {
        // Act
        val puzzle = Generator.generate(level, seed = 9)

        // Assert
        assertEquals(level.pegs, puzzle.code.size)
        assertEquals(true, puzzle.code.all { it in 0 until level.colours })
    }

    @Test
    fun `given easy codes when generated then no colour repeats`() {
        // Act
        val codes = (0L until 50L).map { Generator.generate(Level.EASY, it).code }

        // Assert
        assertEquals(true, codes.all { it.toSet().size == it.size })
    }

    @ParameterizedTest
    @CsvSource("EASY,4 6 0 3251", "MEDIUM,5 7 1 54114", "HARD,6 8 1 536421")
    fun `given the daily seed for 29 November 2026 when generated then it matches the web app`(
        level: Level,
        expected: String,
    ) {
        // Arrange
        val seed = LocalDate.parse("2026-11-29").toEpochDay() * 7_919L + level.ordinal

        // Act
        val puzzle = Generator.generate(level, seed)

        // Assert
        assertEquals(expected, puzzle.encode())
    }
}
