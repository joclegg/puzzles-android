package com.joclegg.puzzles.crossword.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.joclegg.puzzles.crossword.engine.EMPTY
import kotlin.math.sqrt

val HexShape =
    GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        moveTo(w / 2, 0f)
        lineTo(w, h / 4)
        lineTo(w, h * 3 / 4)
        lineTo(w / 2, h)
        lineTo(0f, h * 3 / 4)
        lineTo(0f, h / 4)
        close()
    }

@Composable
fun HexBoard(
    board: BoardUi,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val radius = board.puzzle.size
    BoxWithConstraints(modifier.testTag("board"), contentAlignment = Alignment.Center) {
        val byWidth = maxWidth / (2 * radius + 1)
        val byHeight = maxHeight / ((3 * radius + 2) / sqrt(3f))
        val hexWidth = min(byWidth, byHeight)
        val side = hexWidth / sqrt(3f)
        Box(Modifier.size(hexWidth * (2 * radius + 1), side * (3 * radius + 2))) {
            board.puzzle.coords.forEachIndexed { cell, coord ->
                val cellModifier =
                    Modifier
                        .offset(x = hexWidth * coord.column / 2, y = side * 1.5f * coord.row)
                        .size(hexWidth, side * 2)
                if (board.puzzle.isWhite[cell]) {
                    HexCell(board, cell, onCellClick, cellModifier)
                }
            }
        }
    }
}

@Composable
private fun HexCell(
    board: BoardUi,
    cell: Int,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCrosswordColors.current
    val wrong = cell in board.wrong
    val isSelected = cell == board.selected
    val inWord = cell in board.wordCells
    val background =
        when {
            isSelected -> colors.selected
            inWord -> colors.word
            else -> colors.background
        }
    val letter = board.entries[cell]
    BoxWithConstraints(
        modifier
            .padding(0.5.dp)
            .clip(HexShape)
            .background(background)
            .border(1.dp, colors.line, HexShape)
            .clickable { onCellClick(cell) }
            .testTag(hexCellTag(board.puzzle.coords[cell]))
            .semantics {
                cellWrong = wrong
                cellSelected = isSelected
                cellInWord = inWord
                contentDescription =
                    if (letter == EMPTY) {
                        ""
                    } else {
                        letter.toString()
                    }
            },
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        board.puzzle.numbers[cell]?.let { number ->
            Text(
                number.toString(),
                fontSize = with(density) { (maxWidth * NUMBER_FRACTION).toSp() },
                color = colors.number,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = maxHeight * 0.12f),
            )
        }
        if (letter != EMPTY) {
            Text(
                letter.toString(),
                fontSize = with(density) { (maxWidth * LETTER_FRACTION).toSp() },
                fontWeight = FontWeight.Medium,
                color =
                    if (wrong) {
                        colors.wrong
                    } else {
                        colors.letter
                    },
                modifier = Modifier.padding(top = maxHeight * 0.1f),
            )
        }
    }
}

private const val LETTER_FRACTION = 0.5f
private const val NUMBER_FRACTION = 0.22f
