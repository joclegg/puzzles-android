package com.joclegg.puzzles.chess

import com.joclegg.puzzles.chess.core.data.PuzzleRef
import com.joclegg.puzzles.chess.engine.Level
import com.joclegg.puzzles.chess.engine.Puzzle

object ChessFixtures {
    private const val TACTIC = "000o3|8/2p1k3/6p1/1p1P1p2/1P3P2/3K2Pp/7P/8 b - - 1 43|e7d6 d3d4 g6g5 f4g5|959|crushing endgame|"
    private const val MATE_IN_ONE =
        "0000H|r4rk1/pp3ppp/8/2bqp2b/3N4/P2Bn2P/1PPN1P2/R1BQ1RK1 w - - 1 15|d1h5 d5g2|916|mate mateIn1 middlegame oneMove|"
    private const val PROMOTION = "promo|4k3/1P6/8/8/8/8/8/4K2r b - - 0 1|h1h2 b7b8q|900|mate|"

    fun puzzle(name: String?): PuzzleRef? =
        when (name) {
            "chess_tactic" -> PuzzleRef("fixture_$name", Level.BEGINNER, Puzzle.decode(TACTIC))
            "chess_mate_in_one" -> PuzzleRef("fixture_$name", Level.BEGINNER, Puzzle.decode(MATE_IN_ONE))
            "chess_promotion" -> PuzzleRef("fixture_$name", Level.BEGINNER, Puzzle.decode(PROMOTION))
            else -> null
        }
}
