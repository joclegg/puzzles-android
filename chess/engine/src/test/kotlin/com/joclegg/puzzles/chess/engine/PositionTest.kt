package com.joclegg.puzzles.chess.engine

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PositionTest {
    @ParameterizedTest
    @CsvSource(
        delimiter = ';',
        value = [
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1; 3; 8902",
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1; 2; 2039",
            "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1; 3; 2812",
            "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1; 3; 9467",
        ],
    )
    fun `given a standard position when every line is counted to a depth then it matches the known perft count`(
        fen: String,
        depth: Int,
        count: Long,
    ) {
        // Act
        val total = perft(Position.parse(fen), depth)

        // Assert
        assertEquals(count, total)
    }

    @Test
    fun `given a clear way when the king castles then the rook jumps over it`() {
        // Arrange
        val position = Position.parse("4k3/8/8/8/8/8/8/4K2R w K - 0 1")

        // Act
        val after = position.play(Move.parse("e1g1"))

        // Assert
        assertEquals('R', after.board[squareOf("f1")])
        assertNull(after.board[squareOf("h1")])
        assertEquals("", after.castling)
    }

    @Test
    fun `given an attacked square on the way when the king looks to castle then it may not`() {
        // Arrange
        val position = Position.parse("4k3/8/8/8/8/8/5r2/R3K2R w KQ - 0 1")

        // Act
        val moves = position.legalMoves().map { it.uci() }

        // Assert
        assertFalse("e1g1" in moves)
    }

    @Test
    fun `given a double step when the pawn beside it takes en passant then the passed pawn goes`() {
        // Arrange
        val position = Position.parse("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1")

        // Act
        val after = position.play(Move.parse("e5d6"))

        // Assert
        assertNull(after.board[squareOf("d5")])
    }

    @Test
    fun `given a pawn on the seventh when its moves are listed then it offers every promotion`() {
        // Arrange
        val position = Position.parse("4k3/1P6/8/8/8/8/8/4K3 w - - 0 1")

        // Act
        val moves =
            position
                .legalMoves()
                .filter { it.from == squareOf("b7") }
                .map { it.uci() }
                .sorted()

        // Assert
        assertEquals(listOf("b7b8b", "b7b8n", "b7b8q", "b7b8r"), moves)
    }

    @Test
    fun `given a pinned piece when its moves are listed then it has none`() {
        // Arrange
        val position = Position.parse("4r1k1/8/8/8/8/8/4B3/4K3 w - - 0 1")

        // Act
        val moves = position.legalMoves().filter { it.from == squareOf("e2") }

        // Assert
        assertTrue(moves.isEmpty())
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = ';',
        value = [
            "rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3; true",
            "6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1; false",
            "R5k1/5ppp/8/8/8/8/8/6K1 b - - 0 1; true",
            "7k/5Q2/6K1/8/8/8/8/8 b - - 0 1; false",
        ],
    )
    fun `given a position when it is checked for mate then stalemate does not count`(
        fen: String,
        mate: Boolean,
    ) {
        // Act
        val result = Position.parse(fen).isCheckmate

        // Assert
        assertEquals(mate, result)
    }

    @ParameterizedTest
    @CsvSource("a1, 0", "h1, 7", "e4, 28", "h8, 63")
    fun `given a square name when it is read then it round trips`(
        name: String,
        square: Int,
    ) {
        // Act
        val read = squareOf(name)

        // Assert
        assertEquals(square, read)
        assertEquals(name, squareName(square))
    }

    private fun perft(
        position: Position,
        depth: Int,
    ): Long =
        if (depth == 0) {
            1
        } else {
            position.legalMoves().sumOf { perft(position.play(it), depth - 1) }
        }
}
