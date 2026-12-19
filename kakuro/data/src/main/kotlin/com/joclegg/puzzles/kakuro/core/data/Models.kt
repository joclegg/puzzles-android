package com.joclegg.puzzles.kakuro.core.data

import com.joclegg.puzzles.kakuro.engine.Change
import com.joclegg.puzzles.kakuro.engine.HEX_SIZE
import com.joclegg.puzzles.kakuro.engine.HEX_SIZES
import com.joclegg.puzzles.kakuro.engine.Hex
import com.joclegg.puzzles.kakuro.engine.Puzzle
import java.time.LocalDate
import kotlin.random.Random

enum class GameStatus { IN_PROGRESS, SOLVED, ABANDONED, REVEALED }

data class PuzzleRef(
    val id: String,
    val puzzle: Puzzle,
    val size: Int =
        if (puzzle.hex) {
            HEX_SIZE
        } else {
            puzzle.size
        },
) {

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
        private const val DAILY_SEED_SPREAD = 7919L
        private val FIRST_DAY: LocalDate = LocalDate.of(2026, 10, 25)

        fun random(
            bank: PuzzleBank,
            size: Int,
            seed: Long,
        ): PuzzleRef {
            if (size in HEX_SIZES) {
                return PuzzleRef("random_$seed", Hex.generate(size, seed), size)
            }
            val puzzles = bank.puzzles(size)
            val index = Random(seed).nextInt(puzzles.size)
            return PuzzleRef("bank_${size}_$index", puzzles[index])
        }

        fun dailyId(
            date: LocalDate,
            size: Int,
        ) = "$DAILY_PREFIX${date}_$size"

        fun daily(
            bank: PuzzleBank,
            date: LocalDate,
            size: Int,
        ): PuzzleRef {
            if (size in HEX_SIZES) {
                return PuzzleRef(dailyId(date, size), Hex.generate(size, date.toEpochDay() * DAILY_SEED_SPREAD + size), size)
            }
            val puzzles = bank.puzzles(size)
            val order = bank.shuffledOrder(size, size.toLong())
            val day = (date.toEpochDay() - FIRST_DAY.toEpochDay()).toInt()
            return PuzzleRef(dailyId(date, size), puzzles[order[day.mod(puzzles.size)]])
        }
    }
}

data class SavedGame(
    val id: Long,
    val ref: PuzzleRef,
    val changes: List<Change>,
    val elapsedMs: Long,
    val hints: Int,
    val mistakes: Int = 0,
    val status: GameStatus,
    val startedAt: Long,
    val finishedAt: Long?,
)

data class SizeStats(
    val size: Int,
    val played: Int,
    val solved: Int,
    val bestMs: Long?,
    val averageMs: Long?,
)
