package com.joclegg.puzzles.chess.engine

enum class Level {
    BEGINNER,
    EASY,
    MEDIUM,
    HARD,
    EXPERT,
    ;

    companion object {
        fun named(name: String): Level = entries.find { it.name == name } ?: EXPERT

        fun atSize(size: Int): Level = entries[size.coerceIn(0, entries.lastIndex)]
    }
}

data class Puzzle(
    val line: String,
) {
    private val fields = line.split('|')

    val id: String get() = fields[0]

    val setup: String = fields[2].split(' ').first()

    val solution: List<String> = fields[2].split(' ').filter { it.isNotEmpty() }.drop(1)

    val rating: Int get() = fields.getOrNull(3)?.toIntOrNull() ?: 0

    val themes: List<String> get() =
        fields
            .getOrNull(4)
            ?.split(' ')
            ?.filter { it.isNotEmpty() }
            .orEmpty()

    val start: Position by lazy { Position.parse(fields[1]).play(Move.parse(setup)) }

    val player: Side get() = start.turn

    val mateIn: Int?
        get() =
            themes
                .firstOrNull { Regex("mateIn\\d").matches(it) }
                ?.removePrefix("mateIn")
                ?.toInt()

    fun encode(): String = line

    companion object {
        fun decode(line: String) = Puzzle(line)
    }
}
