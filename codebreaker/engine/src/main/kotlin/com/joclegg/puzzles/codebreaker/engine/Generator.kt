package com.joclegg.puzzles.codebreaker.engine

import kotlin.random.Random

const val MAX_GUESSES = 10

enum class Level(
    val pegs: Int,
    val colours: Int,
    val repeats: Boolean,
) {
    EASY(4, 6, false),
    MEDIUM(5, 7, true),
    HARD(6, 8, true),
    ;

    val id: String get() = name.lowercase()

    companion object {
        fun at(index: Int): Level = entries[index.coerceIn(0, entries.lastIndex)]
    }
}

data class Puzzle(
    val pegs: Int,
    val colours: Int,
    val repeats: Boolean,
    val code: List<Int>,
) {
    fun encode() =
        listOf(
            pegs,
            colours,
            if (repeats) {
                1
            } else {
                0
            },
            code.joinToString(""),
        ).joinToString(" ")

    companion object {
        fun decode(text: String): Puzzle {
            val (pegs, colours, repeats, code) = text.split(' ')
            return Puzzle(pegs.toInt(), colours.toInt(), repeats == "1", code.map { it.digitToInt() })
        }
    }
}

object Generator {
    fun generate(
        level: Level,
        seed: Long,
    ): Puzzle {
        val random = Random(seed)
        val code =
            if (level.repeats) {
                List(level.pegs) { random.nextInt(level.colours) }
            } else {
                (0 until level.colours).toList().shuffled(random).take(level.pegs)
            }
        return Puzzle(level.pegs, level.colours, level.repeats, code)
    }
}
