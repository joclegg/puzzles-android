package com.joclegg.puzzles.fiveletters.engine

enum class Mark(
    val emoji: String,
) {
    CORRECT("🟩"),
    PRESENT("🟨"),
    ABSENT("⬜"),
}

enum class Rejection {
    TOO_SHORT,
    NOT_A_WORD,
    MUST_USE_HINTS,
}

fun score(
    guess: String,
    answer: String,
): List<Mark> {
    val marks = MutableList(WORD_LENGTH) { Mark.ABSENT }
    val unmatched = mutableMapOf<Char, Int>()
    for (i in 0 until WORD_LENGTH) {
        if (guess[i] == answer[i]) {
            marks[i] = Mark.CORRECT
        } else {
            unmatched[answer[i]] = (unmatched[answer[i]] ?: 0) + 1
        }
    }
    for (i in 0 until WORD_LENGTH) {
        val left = unmatched[guess[i]] ?: 0
        if (marks[i] != Mark.CORRECT && left > 0) {
            marks[i] = Mark.PRESENT
            unmatched[guess[i]] = left - 1
        }
    }
    return marks
}

data class GameState(
    val answer: String,
    val guesses: List<String> = emptyList(),
    val draft: List<Char?> = EMPTY_DRAFT,
    val hardMode: Boolean = false,
    val rejection: Rejection? = null,
    val revealed: Boolean = false,
    val extraGuesses: Int = 0,
) {
    val guessLimit: Int get() = MAX_GUESSES + extraGuesses

    val marks: List<List<Mark>> get() = guesses.map { score(it, answer) }

    val isWon: Boolean get() = answer in guesses

    val isLost: Boolean get() = !isWon && (revealed || guesses.size >= guessLimit)

    val isOver: Boolean get() = isWon || isLost

    val draftWord: String get() = draft.filterNotNull().joinToString("")

    val letterMarks: Map<Char, Mark>
        get() =
            guesses
                .zip(marks)
                .flatMap { (guess, marks) -> guess.toList().zip(marks) }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, marks) -> marks.minBy { it.ordinal } }

    fun hintLetter(): Pair<Int, Char>? {
        val index = answer.indices.firstOrNull { i -> guesses.none { it[i] == answer[i] } } ?: return null
        return index to answer[index]
    }

    fun revealWord(): GameState = copy(draft = EMPTY_DRAFT, rejection = null, revealed = true)

    fun type(
        letter: Char,
        slot: Int? = null,
    ): GameState {
        val target = slot ?: draft.indexOf(null)
        if (isOver || target !in draft.indices || draft[target] != null || !letter.isLetter()) {
            return this
        }
        return copy(draft = draft.toMutableList().also { it[target] = letter.uppercaseChar() }, rejection = null)
    }

    fun clear(slot: Int): GameState {
        if (isOver || draft.getOrNull(slot) == null) {
            return this
        }
        return copy(draft = draft.toMutableList().also { it[slot] = null }, rejection = null)
    }

    fun delete(): GameState {
        val slot = draft.indexOfLast { it != null }
        if (slot == -1) {
            return this
        }
        return clear(slot)
    }

    fun submit(words: Words): GameState {
        if (isOver) {
            return this
        }
        val word = draftWord
        val rejected =
            when {
                null in draft -> Rejection.TOO_SHORT
                word != answer && !words.isAllowed(word) -> Rejection.NOT_A_WORD
                hardMode && !usesHints(word) -> Rejection.MUST_USE_HINTS
                else -> null
            }
        if (rejected != null) {
            return copy(rejection = rejected)
        }
        return copy(guesses = guesses + word, draft = EMPTY_DRAFT, rejection = null)
    }

    fun shareText(title: String): String {
        val result =
            if (isWon) {
                guesses.size.toString()
            } else {
                "X"
            }
        val grid = marks.joinToString("\n") { row -> row.joinToString("") { it.emoji } }
        val mode =
            if (hardMode) {
                "*"
            } else {
                ""
            }
        return "$title $result/$MAX_GUESSES$mode\n\n$grid"
    }

    private fun usesHints(word: String): Boolean =
        guesses.zip(marks).all { (guess, marks) ->
            marks.indices.all { i ->
                when (marks[i]) {
                    Mark.CORRECT -> {
                        word[i] == guess[i]
                    }

                    Mark.PRESENT -> {
                        word.count { it == guess[i] } >=
                            guess.indices.count { guess[it] == guess[i] && marks[it] != Mark.ABSENT }
                    }

                    Mark.ABSENT -> {
                        true
                    }
                }
            }
        }
}

private val EMPTY_DRAFT: List<Char?> = List(WORD_LENGTH) { null }
