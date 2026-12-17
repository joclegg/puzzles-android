package com.joclegg.puzzles.mines.engine

data class Note(
    val colour: Int,
    val cell: Int,
)

data class Notes(
    val marks: Set<Note> = emptySet(),
    val cages: Set<Note> = emptySet(),
) {
    fun toggle(
        game: GameState,
        colour: Int,
        cell: Int,
    ): Notes {
        val note = Note(colour, cell)
        if (game.opened[cell] && game.board.mineCount(cell) > 0) {
            if (note !in marks) {
                return copy(marks = marks + note)
            }
            val left = marks - note
            if (left.any { it.colour == colour }) {
                return copy(marks = left)
            }
            return Notes(left, cages.filterTo(mutableSetOf()) { it.colour != colour })
        }
        if (game.opened[cell]) {
            return this
        }
        if (note in cages) {
            return copy(cages = cages - note)
        }
        return copy(cages = cages + note)
    }
}
