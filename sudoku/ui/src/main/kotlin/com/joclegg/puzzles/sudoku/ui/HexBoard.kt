package com.joclegg.puzzles.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

private const val HEX_WIDTH_RATIO = 0.866f
private const val HEX_OVERLAP = 0.25f
private const val HEX_GAP = 0.03f
private const val HEX_DIGIT_FRACTION = 0.5f

private val HexagonShape =
    GenericShape { size, _ ->
        moveTo(size.width / 2, 0f)
        lineTo(size.width, size.height / 4)
        lineTo(size.width, size.height * 3 / 4)
        lineTo(size.width / 2, size.height)
        lineTo(0f, size.height * 3 / 4)
        lineTo(0f, size.height / 4)
        close()
    }

@Composable
internal fun HexBoard(
    board: BoardUi,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalSudokuColors.current
    val grid = board.grid
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = grid.slots.first().size
        val tileWidth = maxWidth / (columns + 0.5f)
        val tileHeight = tileWidth / HEX_WIDTH_RATIO
        Column(verticalArrangement = Arrangement.spacedBy(-tileHeight * HEX_OVERLAP)) {
            grid.slots.forEachIndexed { row, slots ->
                Row(
                    Modifier.padding(
                        start =
                            if (row % 2 == 1) {
                                tileWidth / 2
                            } else {
                                0.dp
                            },
                    ),
                ) {
                    slots.forEach { cell ->
                        Box(Modifier.size(tileWidth, tileHeight).padding(tileWidth * HEX_GAP)) {
                            if (cell >= 0) {
                                SudokuCell(
                                    cell = board.cells[cell],
                                    highlightDigit = board.highlightDigit,
                                    cellSize = tileWidth,
                                    noteDigits = grid.digits,
                                    digitFraction = HEX_DIGIT_FRACTION,
                                    boldPlaced = board.boldPlacedDigits,
                                    greyGivenCells = false,
                                    inCage = false,
                                    hasCageSum = false,
                                    cageWrong = false,
                                    onClick = { onCellClick(cell) },
                                    modifier =
                                        Modifier
                                            .clip(HexagonShape)
                                            .background(
                                                if (grid.boxOf(cell) % 2 == 0) {
                                                    colors.background
                                                } else {
                                                    colors.givenCell
                                                },
                                            ).testTag(cellTag(cell, grid)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
