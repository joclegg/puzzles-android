package com.joclegg.puzzles.codebreaker

import com.joclegg.puzzles.codebreaker.core.data.PuzzleRef
import com.joclegg.puzzles.codebreaker.engine.Level
import com.joclegg.puzzles.codebreaker.engine.Puzzle

object CodeBreakerFixtures {
    fun puzzle(name: String?): PuzzleRef? =
        when (name) {
            "code_breaker_known" -> PuzzleRef("fixture_$name", Level.EASY, Puzzle.decode("4 6 0 0123"))
            else -> null
        }
}
