package com.joclegg.puzzles.twotone.engine

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDate
import kotlin.test.assertEquals

class GeneratorTest {
    @Test
    fun `given the hex size and a seed when a puzzle is generated then it matches the web board and breaks no rule`() {
        // Act
        val puzzle = Generator.generate(HEX_SIZE, seed = 1)

        // Assert
        assertEquals(
            "..YRRB..YY..B....BBY..R....RB.R.BY....R.B.....R....R.........Y.Y..B......B.Y.B....Y.",
            puzzle.givens.encode(),
        )
        assertEquals(emptySet(), puzzle.solution.brokenCells())
        assertEquals(puzzle, Puzzle.decode(puzzle.encode()))
    }

    @ParameterizedTest
    @ValueSource(ints = [4, 6, 8, 10, 12])
    fun `given a size when a puzzle is generated then its solution follows every rule and logic alone solves it`(size: Int) {
        // Act
        val puzzle = Generator.generate(size, seed = size.toLong())

        // Assert
        assertEquals(emptySet(), puzzle.solution.brokenCells())
        assertEquals(true, puzzle.solution.isFull)
        assertEquals(puzzle.solution, Solver.solveLogically(puzzle.givens))
    }

    @ParameterizedTest
    @ValueSource(longs = [1, 2, 3])
    fun `given a seed when two puzzles are generated then they match`(seed: Long) {
        // Act
        val puzzles = List(2) { Generator.generate(6, seed) }

        // Assert
        assertEquals(puzzles[0], puzzles[1])
    }

    @ParameterizedTest
    @ValueSource(ints = [4, 6, 8, 10, 12])
    fun `given a size when a puzzle is generated from its seed then it matches the other apps`(size: Int) {
        // Act
        val puzzle = Generator.generate(size, seed = size.toLong())

        // Assert
        assertEquals(EXPECTED.getValue(size), puzzle.encode())
    }

    @ParameterizedTest
    @ValueSource(ints = [4, 6, 8, 10, 12])
    fun `given a size when a legacy puzzle is generated from its seed then it matches the other apps`(size: Int) {
        // Act
        val puzzle = Generator.generate(size, seed = size.toLong(), legacy = true)

        // Assert
        assertEquals(EXPECTED_LEGACY.getValue(size), puzzle.encode())
    }

    @Test
    fun `given a date when its daily is generated then it matches the other apps`() {
        // Act
        val puzzle = Generator.generate(12, LocalDate.of(2026, 12, 12).toEpochDay() * 7_919L + 12)

        // Assert
        assertEquals(
            "12;.BB..BB.....RB.....R.R.......B...R...B..R...............R.B....R.B.....R..R.B...B.B..B...R.....R.....R.R.....BB.......BB..............R....RR.B.;RBBRRBBRBBRRRBRBRRBRBRBBBRBRBBRBRRBRRBRBRBRRBBRBRRBBRRBBRRBBBRBRBBRBRBRRRBRRBBRRBRBBBBRBRRBBRBRRBRBRBRBRBBRRRBBRRBRBRRBBBRRBBRRBBRRBBRRBBRBRRBBR",
            puzzle.encode(),
        )
    }

    @Test
    fun `given a date when its legacy daily is generated then it matches the other apps`() {
        // Act
        val puzzle = Generator.generate(6, LocalDate.of(2026, 10, 25).toEpochDay() * 7_919L + 6, legacy = true)

        // Assert
        assertEquals("6;...R....B....R.........BBR.....R..RR;RBRRBBRBBRBRBRRBRBRBRBRBBRBRBRBRBBRR", puzzle.encode())
    }

    private companion object {
        val EXPECTED =
            mapOf(
                4 to "4;B.........BB.R.B;BBRRRBBRRRBBBRRB",
                6 to "6;B...RRB.R......R....B..R....BB......;BBRBRRBBRRBRRRBRBBBRBBRRRBRRBBRRBBRB",
                8 to
                    "8;...RR....R..B.RRB.....R..............B...R....R......BB.R.R.....;RBBRRBBRBRBRBBRRBRRBBRRBRBRBRRBBBRBRRBBRBRBRBRRBRBRBRBBRRBRBBRRB",
                10 to
                    "10;..........RR....B..B...B....R.B...B.R....R.R..B........R.......B.R..RR..R.R....R..R.....R.........R.;RBBRBBRRBRRRBRBRBRBBBBRBRBRBRRBRRBBRRBBRRRBRRBBRBBBBRRBRRBRBBRBBRRBBRRRBRBRBBRBRRBRRBBRBRBBRBBRRBRRB",
                12 to
                    "12;..........R.R...R.R.......B.R..B......R....RR.R.....B......B.....R.....BBB........B.B..R.B.B.....B..BB....R..B......B.........R..R....R.B..BB.R.;BBRRBRBRRBRBRRBRRBRBBRBBRRBBRRBBRBBRBBRBBRBRRBRRRRBRBBRRBRBBRRBBRRBBRBRBBBRBRRBRBRBRBRBRBBRBRRBRRBRRBBRRBBRBBBRBRRBRBBRRBRBBRBRBRRBRRBRRBBRBBRRB",
            )

        val EXPECTED_LEGACY =
            mapOf(
                4 to "4;B.........BB.R.B;BBRRRBBRRRBBBRRB",
                6 to "6;B...RRB.R......R....B..R....BB......;BBRBRRBBRRBRRRBRBBBRBBRRRBRRBBRRBBRB",
                8 to
                    "8;....R..RBR......B..B..R....BR..........BR.B.R.......R.R...R...B.;RBBRRBBRBRBRBBRRBRRBBRRBRBRBRBBRBRBRBRRBRRBBRRBBBBRBRBRRRBRRBRBB",
                10 to
                    "10;.BB....R.R...R......BB....RR......B.......R.B...R.B.....R.R....RR.R...R..R...R.R.B.......R....R.....;RBBRBBRRBRRRBRBRBBRBBBRBRBRRBRRRBRBRBRBBRBRBBRBBRRBRRBRBRBRBBRBRRBRRBBRBBRBRBRBRBBRBRBRBRRBRRBRRBBRB",
                12 to
                    "12;...........B...RR..B..B.........RB.R....B..RR..R..B.B.....B......R......B........B..B.R....B.B.B....R...........R...B.R..BB..B......R.BB.B.B.R.R;BBRRBRBRRBRBRRBRRBRBBRBBBRRBRRBBRBBRBBRBBRBRRBRRRRBRBBRRBRBBRRBBRRBBRRBBBBRRBBRRBBRRBBRRBRRBRBRBRRBBRBBRBRBRBBRBRRBRBRRBRBBRBBRBRBRRRRBBRBRBBRBR",
            )
    }
}
