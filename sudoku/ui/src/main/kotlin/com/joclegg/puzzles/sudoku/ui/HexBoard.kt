package com.joclegg.puzzles.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.joclegg.puzzles.sudoku.engine.Grid

private const val HEX_WIDTH_RATIO = 0.866f
private const val HEX_OVERLAP = 0.25f
private const val HEX_DIGIT_FRACTION = 0.5f
private const val HEX_SUM_FRACTION = 0.18f
private const val HEX_CAGE_INSET = 0.2f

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
        val cageOf = IntArray(grid.cells) { -1 }
        board.cages.forEachIndexed { index, cage -> cage.cells.forEach { cageOf[it] = index } }
        val sumAt = board.cages.associate { it.cells.min() to it.sum }
        val tileWidth = maxWidth / (columns + 0.5f)
        val sumInset = PaddingValues(start = tileWidth * 0.26f, top = tileWidth * 0.28f)
        val tileHeight = tileWidth / HEX_WIDTH_RATIO
        Column(
            verticalArrangement = Arrangement.spacedBy(-tileHeight * HEX_OVERLAP),
            modifier =
                Modifier.drawWithContent {
                    drawContent()
                    drawHexEdges(grid, cageOf, tileWidth.toPx(), colors.thinLine, colors.thickLine, colors.cageLine)
                },
        ) {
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
                        Box(Modifier.size(tileWidth, tileHeight)) {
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
                                    hexNotes = true,
                                    markShape = HexagonShape,
                                    modifier =
                                        Modifier
                                            .clip(HexagonShape)
                                            .background(colors.background)
                                            .testTag(cellTag(cell, grid)),
                                )
                                sumAt[cell]?.let { sum ->
                                    Text(
                                        "$sum",
                                        color = colors.cageSum,
                                        fontSize = with(LocalDensity.current) { (tileWidth * HEX_SUM_FRACTION).toSp() },
                                        modifier = Modifier.align(Alignment.TopStart).padding(sumInset),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawHexEdges(
    grid: Grid,
    cageOf: IntArray,
    tileWidth: Float,
    thin: Color,
    thick: Color,
    cage: Color,
) {
    val dashes = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
    val tileHeight = tileWidth / HEX_WIDTH_RATIO
    val flowerEdges = mutableListOf<Pair<Offset, Offset>>()
    grid.slots.forEachIndexed { row, slots ->
        val shift = row % 2
        slots.forEachIndexed { col, cell ->
            if (cell < 0) {
                return@forEachIndexed
            }
            val x = (col + shift * 0.5f + 0.5f) * tileWidth
            val y = row * (1 - HEX_OVERLAP) * tileHeight + tileHeight / 2
            val corners =
                listOf(
                    Offset(x, y - tileHeight / 2),
                    Offset(x + tileWidth / 2, y - tileHeight / 4),
                    Offset(x + tileWidth / 2, y + tileHeight / 4),
                    Offset(x, y + tileHeight / 2),
                    Offset(x - tileWidth / 2, y + tileHeight / 4),
                    Offset(x - tileWidth / 2, y - tileHeight / 4),
                )
            val across =
                listOf(
                    slotAt(grid, row - 1, col + shift),
                    slotAt(grid, row, col + 1),
                    slotAt(grid, row + 1, col + shift),
                    slotAt(grid, row + 1, col + shift - 1),
                    slotAt(grid, row, col - 1),
                    slotAt(grid, row - 1, col + shift - 1),
                )
            val ownCage = cageOf[cell]
            across.forEachIndexed { side, other ->
                if (ownCage != -1 && (other == -1 || cageOf[other] != ownCage)) {
                    val centre = Offset(x, y)
                    val from = corners[side] + (centre - corners[side]) * HEX_CAGE_INSET
                    val to = corners[(side + 1) % 6] + (centre - corners[(side + 1) % 6]) * HEX_CAGE_INSET
                    drawLine(cage, from, to, strokeWidth = 1.dp.toPx(), pathEffect = dashes)
                }
                if (other != -1 && other < cell) {
                    return@forEachIndexed
                }
                val edge = corners[side] to corners[(side + 1) % 6]
                if (other == -1 || grid.boxOf(other) != grid.boxOf(cell)) {
                    flowerEdges.add(edge)
                } else {
                    drawLine(thin, edge.first, edge.second, strokeWidth = 1.dp.toPx())
                }
            }
        }
    }
    flowerEdges.forEach { (from, to) ->
        drawLine(thick, from, to, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

private fun slotAt(
    grid: Grid,
    row: Int,
    col: Int,
): Int = grid.slots.getOrNull(row)?.getOrNull(col) ?: -1
