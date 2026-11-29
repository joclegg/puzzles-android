package com.joclegg.puzzles.mines.core.data

import com.joclegg.puzzles.mines.engine.Board
import com.joclegg.puzzles.mines.engine.Generator
import com.joclegg.puzzles.mines.engine.Level
import com.joclegg.puzzles.mines.engine.Move
import com.joclegg.puzzles.mines.engine.MoveCodec
import java.time.LocalDate

enum class GameStatus { IN_PROGRESS, SOLVED, ABANDONED, REVEALED, LOST }

data class PuzzleRef(
    val id: String,
    val level: Level,
    val puzzle: Board,
) {
    val size: Int get() = level.ordinal

    val isDaily: Boolean get() = id.startsWith(DAILY_PREFIX)

    val slot: String
        get() =
            if (isDaily) {
                id
            } else {
                "size_$size"
            }

    companion object {
        const val DAILY_PREFIX = "daily_"
        private const val DAILY_SEED_SPREAD = 7_919L

        fun random(
            seed: Long,
            level: Level,
        ) = PuzzleRef("random_$seed", level, Generator.generate(level, seed))

        fun dailyId(
            date: LocalDate,
            level: Level,
        ) = "$DAILY_PREFIX${date}_${level.id}"

        fun daily(
            date: LocalDate,
            level: Level,
        ) = PuzzleRef(dailyId(date, level), level, Generator.generate(level, date.toEpochDay() * DAILY_SEED_SPREAD + level.ordinal))
    }
}

data class SavedGame(
    val id: Long,
    val ref: PuzzleRef,
    val moves: List<Move>,
    val elapsedMs: Long,
    val hints: Int,
    val status: GameStatus,
    val startedAt: Long,
    val finishedAt: Long?,
)

data class LevelStats(
    val level: Level,
    val played: Int,
    val solved: Int,
    val bestMs: Long?,
    val averageMs: Long?,
)
