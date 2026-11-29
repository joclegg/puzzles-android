package com.joclegg.puzzles.mines

import com.joclegg.puzzles.mines.core.data.PuzzleRef
import com.joclegg.puzzles.mines.engine.Board
import com.joclegg.puzzles.mines.engine.Level

object MinesFixtures {
    fun puzzle(name: String?): PuzzleRef? =
        when (name) {
            "mines_small" -> PuzzleRef("fixture_$name", Level.EASY, Board.decode("4 3 0 3.11"))
            else -> null
        }
}
