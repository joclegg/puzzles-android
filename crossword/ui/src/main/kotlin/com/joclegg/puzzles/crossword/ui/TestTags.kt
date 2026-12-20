package com.joclegg.puzzles.crossword.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.joclegg.puzzles.crossword.engine.Coord
import com.joclegg.puzzles.crossword.engine.Direction

@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.dialogTestTags(): Modifier = semantics { testTagsAsResourceId = true }

val CellWrongKey = SemanticsPropertyKey<Boolean>("CellWrong")
var SemanticsPropertyReceiver.cellWrong by CellWrongKey

val CellSelectedKey = SemanticsPropertyKey<Boolean>("CellSelected")
var SemanticsPropertyReceiver.cellSelected by CellSelectedKey

val CellInWordKey = SemanticsPropertyKey<Boolean>("CellInWord")
var SemanticsPropertyReceiver.cellInWord by CellInWordKey

fun cellTag(
    cell: Int,
    size: Int,
) = "cell_r${cell / size + 1}c${cell % size + 1}"

fun clueTag(
    number: Int,
    direction: Direction,
) = when (direction) {
    Direction.ACROSS -> "clue_${number}_across"
    Direction.DOWN -> "clue_${number}_down"
    Direction.DOWN_LEFT -> "clue_${number}_downleft"
}

fun hexCellTag(coord: Coord) = "cell_r${coord.row + 1}c${coord.column + 1}"

const val INPUT_TAG = "crossword_keyboard"
