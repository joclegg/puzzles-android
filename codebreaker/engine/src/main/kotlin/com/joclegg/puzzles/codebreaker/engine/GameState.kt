package com.joclegg.puzzles.codebreaker.engine

data class Feedback(
    val exact: Int,
    val partial: Int,
)

data class Progress(
    val guesses: List<List<Int>>,
    val revealed: List<Int>,
)

object ProgressCodec {
    fun encode(progress: Progress) = progress.guesses.joinToString(",") { it.joinToString("") } + ";" + progress.revealed.joinToString(",")

    fun decode(text: String): Progress {
        val parts = text.split(';')
        val guesses = parts[0].split(',').filter { it.isNotEmpty() }.map { guess -> guess.map { it.digitToInt() } }
        val revealed =
            parts
                .getOrElse(1) { "" }
                .split(',')
                .filter { it.isNotEmpty() }
                .map { it.toInt() }
        return Progress(guesses, revealed)
    }
}

fun feedback(
    code: List<Int>,
    guess: List<Int>,
): Feedback {
    val exact = code.indices.count { code[it] == guess[it] }
    val shared = code.toSet().sumOf { colour -> minOf(code.count { it == colour }, guess.count { it == colour }) }
    return Feedback(exact, shared - exact)
}

data class GameState(
    val puzzle: Puzzle,
    val guesses: List<List<Int>> = emptyList(),
    val revealed: List<Int> = emptyList(),
    val draft: List<Int?> = List(puzzle.pegs) { null },
    val extraGuesses: Int = 0,
) {
    val guessLimit: Int get() = MAX_GUESSES + extraGuesses

    val progress: Progress get() = Progress(guesses, revealed)

    val isSolved: Boolean get() = guesses.lastOrNull() == puzzle.code

    val isLost: Boolean get() = !isSolved && guesses.size >= guessLimit

    val isOver: Boolean get() = isSolved || isLost

    val guessesLeft: Int get() = guessLimit - guesses.size

    fun shareText(
        title: String,
        duration: String,
    ): String {
        val score =
            if (isSolved) {
                guesses.size.toString()
            } else {
                "X"
            }
        return buildString {
            append("$title $score/$MAX_GUESSES · $duration")
            guesses.forEach { guess ->
                val marks = feedback(puzzle.code, guess)
                append('\n')
                append("🟩".repeat(marks.exact))
                append("🟨".repeat(marks.partial))
                append("⬛".repeat(puzzle.pegs - marks.exact - marks.partial))
            }
        }
    }

    fun placePeg(
        colour: Int,
        target: Int? = null,
    ): GameState {
        val slot = target ?: draft.indexOf(null)
        if (isOver || slot !in draft.indices || draft[slot] != null) {
            return this
        }
        return copy(draft = draft.toMutableList().also { it[slot] = colour })
    }

    fun clearPeg(slot: Int): GameState {
        if (isOver || slot in revealed) {
            return this
        }
        return copy(draft = draft.toMutableList().also { it[slot] = null })
    }

    fun submit(): GameState {
        if (isOver || null in draft) {
            return this
        }
        return copy(guesses = guesses + listOf(draft.map { it ?: 0 }), draft = List(puzzle.pegs) { null }).withRevealed()
    }

    fun withHint(): GameState {
        val slot = puzzle.code.indices.firstOrNull { it !in revealed && draft[it] != puzzle.code[it] }
        if (isOver || slot == null) {
            return this
        }
        return copy(revealed = revealed + slot).withRevealed()
    }

    fun restart(): GameState = GameState(puzzle, extraGuesses = extraGuesses)

    private fun withRevealed(): GameState =
        copy(
            draft =
                puzzle.code.indices.map {
                    if (it in revealed) {
                        puzzle.code[it]
                    } else {
                        draft[it]
                    }
                },
        )

    companion object {
        fun replay(
            puzzle: Puzzle,
            progress: Progress,
            extraGuesses: Int = 0,
        ): GameState = GameState(puzzle, progress.guesses, progress.revealed, extraGuesses = extraGuesses).withRevealed()
    }
}
