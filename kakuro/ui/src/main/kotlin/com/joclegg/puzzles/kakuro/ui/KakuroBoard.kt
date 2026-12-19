package com.joclegg.puzzles.kakuro.ui

import com.joclegg.puzzles.core.ui.HexNotes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.joclegg.puzzles.core.data.Combinations
import com.joclegg.puzzles.kakuro.engine.GameState
import com.joclegg.puzzles.kakuro.engine.Puzzle

@Immutable
data class BoardUi(
    val puzzle: Puzzle,
    val values: List<Int>,
    val notes: List<Int>,
    val selected: Int?,
    val runCells: Set<Int>,
    val wrong: Set<Int>,
    val sameDigit: Set<Int> = emptySet(),
    val marked: Set<Int> = emptySet(),
)

fun GameState.toBoardUi(): BoardUi {
    val current = selected
    return BoardUi(
        puzzle = puzzle,
        values = values,
        notes = notes,
        selected = current,
        runCells =
            current
                ?.let { cell -> puzzle.runsOf[cell].orEmpty().flatMap { it.cells } }
                .orEmpty()
                .toSet(),
        wrong = shownWrongCells + setOfNotNull(rejected),
        sameDigit =
            activeDigit
                ?.let { digit -> values.indices.filter { values[it] == digit }.toSet() }
                .orEmpty(),
        marked = marked,
    )
}

@Composable
fun KakuroBoard(
    board: BoardUi,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (board.puzzle.hex) {
        HexBoard(board, onCellClick, modifier)
        return
    }
    val colors = LocalKakuroColors.current
    val size = board.puzzle.size
    Column(modifier.aspectRatio(1f).background(colors.line).border(1.dp, colors.line)) {
        for (row in 0 until size) {
            Row(Modifier.fillMaxWidth().weight(1f)) {
                for (col in 0 until size) {
                    val cell = row * size + col
                    val cellModifier = Modifier.weight(1f).fillMaxSize().padding(0.5.dp)
                    if (board.puzzle.isWhite[cell]) {
                        WhiteCell(board, cell, onCellClick, cellModifier)
                    } else {
                        BlockCell(board.puzzle.acrossClues[cell], board.puzzle.downClues[cell], cellModifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun HexBoard(
    board: BoardUi,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKakuroColors.current
    val columns = board.puzzle.size
    val rows = board.puzzle.solution.size / columns
    val across = columns + HALF
    val down = rows * HEX_HEIGHT - (rows - 1) * HEX_OVERLAP
    BoxWithConstraints(modifier.aspectRatio(across / down)) {
        val width = maxWidth / across
        Column(verticalArrangement = Arrangement.spacedBy(-width * HEX_OVERLAP)) {
            for (row in 0 until rows) {
                val shift =
                    if (row % 2 == 1) {
                        width * HALF
                    } else {
                        0.dp
                    }
                Row(Modifier.padding(start = shift)) {
                    for (col in 0 until columns) {
                        val cell = row * columns + col
                        val cellModifier =
                            Modifier
                                .size(width, width * HEX_HEIGHT)
                                .clip(HexagonShape)
                                .background(colors.line)
                                .padding(1.dp)
                                .clip(HexagonShape)
                        if (board.puzzle.isWhite[cell]) {
                            WhiteCell(board, cell, onCellClick, cellModifier)
                        } else {
                            HexBlockCell(board.puzzle, cell, cellModifier)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HexBlockCell(
    puzzle: Puzzle,
    cell: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKakuroColors.current
    BoxWithConstraints(modifier.background(colors.block)) {
        val clueSize = with(LocalDensity.current) { (maxWidth * HEX_CLUE_FRACTION).toSp() }
        listOf(
            puzzle.acrossClues[cell] to Modifier.align(Alignment.CenterEnd).padding(end = maxWidth * EDGE),
            puzzle.downClues[cell] to Modifier.align(Alignment.BottomEnd).padding(end = maxWidth * SIDE, bottom = maxHeight * EDGE),
            puzzle.slantClues[cell] to Modifier.align(Alignment.BottomStart).padding(start = maxWidth * SIDE, bottom = maxHeight * EDGE),
        ).forEach { (clue, place) ->
            if (clue != null) {
                Text(clue.toString(), fontSize = clueSize, fontWeight = FontWeight.SemiBold, color = colors.clue, modifier = place)
            }
        }
    }
}

private val HexagonShape =
    GenericShape { size, _ ->
        moveTo(size.width / 2, 0f)
        lineTo(size.width, size.height * QUARTER)
        lineTo(size.width, size.height * (1 - QUARTER))
        lineTo(size.width / 2, size.height)
        lineTo(0f, size.height * (1 - QUARTER))
        lineTo(0f, size.height * QUARTER)
        close()
    }

@Composable
private fun WhiteCell(
    board: BoardUi,
    cell: Int,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKakuroColors.current
    val given = cell in board.puzzle.givens
    val wrong = cell in board.wrong
    val background =
        when {
            cell == board.selected -> colors.selected
            cell in board.sameDigit -> colors.sameDigit
            given -> colors.givenCell
            cell in board.runCells -> colors.run
            else -> colors.background
        }
    BoxWithConstraints(
        modifier
            .background(background)
            .then(
                if (cell in board.marked) {
                    Modifier.padding(1.dp).border(2.5.dp, colors.trialMark, RoundedCornerShape(3.dp))
                } else {
                    Modifier
                },
            ).clickable { onCellClick(cell) }
            .testTag(cellTag(cell, board.puzzle.size))
            .semantics {
                cellWrong = wrong
                cellGiven = given
                cellMarked = cell in board.marked
            },
        contentAlignment = Alignment.Center,
    ) {
        val textSize = with(LocalDensity.current) { (maxHeight * DIGIT_FRACTION).toSp() }
        val value = board.values[cell]
        if (value != 0) {
            Text(
                value.toString(),
                fontSize = textSize,
                color =
                    if (wrong) {
                        colors.wrong
                    } else {
                        colors.digit
                    },
            )
        } else if (board.notes[cell] != 0) {
            val noteSize = with(LocalDensity.current) { (maxHeight * NOTE_FRACTION).toSp() }
            val noteStyle =
                TextStyle(
                    fontSize = noteSize,
                    lineHeight = noteSize,
                    textAlign = TextAlign.Center,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                )
            if (board.puzzle.hex) {
                HexNotes(MAX_NOTE) { digit ->
                    if (board.notes[cell] and Combinations.bit(digit) != 0) {
                        Text(digit.toString(), style = noteStyle, color = colors.note)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(1.dp)) {
                    for (noteRow in 0 until NOTE_GRID) {
                        Row(Modifier.weight(1f)) {
                            for (noteCol in 0 until NOTE_GRID) {
                                val digit = noteRow * NOTE_GRID + noteCol + 1
                                Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                                    if (board.notes[cell] and Combinations.bit(digit) != 0) {
                                        Text(digit.toString(), style = noteStyle, color = colors.note)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockCell(
    across: Int?,
    down: Int?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKakuroColors.current
    BoxWithConstraints(modifier.background(colors.block)) {
        val clueSize = with(LocalDensity.current) { (maxHeight * CLUE_FRACTION).toSp() }
        if (across != null || down != null) {
            Canvas(Modifier.fillMaxSize()) {
                drawLine(colors.line, Offset.Zero, Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            }
        }
        if (across != null) {
            Text(
                across.toString(),
                fontSize = clueSize,
                fontWeight = FontWeight.SemiBold,
                color = colors.clue,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 3.dp, top = 1.dp),
            )
        }
        if (down != null) {
            Text(
                down.toString(),
                fontSize = clueSize,
                fontWeight = FontWeight.SemiBold,
                color = colors.clue,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 3.dp, bottom = 1.dp),
            )
        }
    }
}

private const val DIGIT_FRACTION = 0.55f
private const val NOTE_FRACTION = 0.2f
private const val CLUE_FRACTION = 0.3f
private const val NOTE_GRID = 3
private const val MAX_NOTE = NOTE_GRID * NOTE_GRID
private const val HALF = 0.5f
private const val QUARTER = 0.25f
private const val HEX_HEIGHT = 1.1547f
private const val HEX_OVERLAP = 0.2887f
private const val HEX_CLUE_FRACTION = 0.22f
private const val EDGE = 0.08f
private const val SIDE = 0.12f
