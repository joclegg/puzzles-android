package com.joclegg.puzzles.twotone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.joclegg.puzzles.twotone.core.data.MistakeCheck
import com.joclegg.puzzles.twotone.engine.GameState
import com.joclegg.puzzles.twotone.engine.Grid
import com.joclegg.puzzles.twotone.engine.Hint
import com.joclegg.puzzles.twotone.engine.Tile

@Immutable
data class BoardUi(
    val grid: Grid,
    val givens: Set<Int>,
    val broken: Set<Int> = emptySet(),
    val wrong: Set<Int> = emptySet(),
    val hintLine: Set<Int> = emptySet(),
    val hintTargets: Set<Int> = emptySet(),
    val hintTwin: Set<Int> = emptySet(),
    val showGivens: Boolean = false,
)

fun GameState.toBoardUi(mistakeCheck: MistakeCheck): BoardUi {
    val currentHint = hint
    return BoardUi(
        grid = grid,
        givens =
            grid.tiles.indices
                .filter(puzzle::isGiven)
                .toSet(),
        broken =
            if (mistakeCheck == MistakeCheck.BROKEN_RULES) {
                brokenCells
            } else {
                emptySet()
            },
        wrong =
            if (mistakeCheck == MistakeCheck.AFTER_NEXT_MOVE) {
                settledMistakes.toSet()
            } else {
                emptySet()
            },
        hintLine =
            if (currentHint is Hint.Next) {
                currentHint.cells.toSet()
            } else {
                emptySet()
            },
        hintTargets =
            when (currentHint) {
                is Hint.Next -> currentHint.deduction.cells.toSet()
                is Hint.Mistake -> currentHint.cells.toSet()
                null -> emptySet()
            },
        hintTwin =
            (currentHint as? Hint.Next)
                ?.deduction
                ?.let { deduction -> deduction.twin?.let { twin -> (grid.cellsOf(deduction.line) + grid.cellsOf(twin)).toSet() } }
                .orEmpty(),
    )
}

private val TileGap = 5.dp
private val TileShape = RoundedCornerShape(6.dp)

@Composable
fun TwoToneBoard(
    board: BoardUi,
    onTileClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (board.grid.hex) {
        HexBoard(board, onTileClick, modifier)
        return
    }
    val size = board.grid.size
    Column(modifier.aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(TileGap)) {
        for (row in 0 until size) {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                for (col in 0 until size) {
                    val cell = row * size + col
                    TileView(board, cell, onTileClick, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun HexBoard(
    board: BoardUi,
    onTileClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = board.grid.size
    val rows = board.grid.tiles.size / columns
    val across = columns + HALF
    val down = rows * HEX_HEIGHT - (rows - 1) * HEX_OVERLAP
    BoxWithConstraints(modifier.aspectRatio(across / down)) {
        val cell = maxWidth / across
        Column(verticalArrangement = Arrangement.spacedBy(-cell * HEX_OVERLAP)) {
            for (row in 0 until rows) {
                val shift =
                    if (row % 2 == 1) {
                        cell * HALF
                    } else {
                        0.dp
                    }
                Row(Modifier.padding(start = shift)) {
                    for (col in 0 until columns) {
                        TileView(
                            board,
                            row * columns + col,
                            onTileClick,
                            Modifier.size(cell, cell * HEX_HEIGHT).padding(horizontal = TileGap / 4),
                            HexagonShape,
                        )
                    }
                }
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
private fun TileView(
    board: BoardUi,
    cell: Int,
    onTileClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = TileShape,
) {
    val colors = LocalTwoToneColors.current
    val tile = board.grid.tiles[cell]
    val given = cell in board.givens
    val broken = cell in board.broken
    val wrong = cell in board.wrong
    val hinted = cell in board.hintTargets
    val (face, edge) =
        when (tile) {
            Tile.RED -> {
                colors.red to colors.redEdge
            }

            Tile.BLUE -> {
                colors.blue to colors.blueEdge
            }

            Tile.YELLOW -> {
                colors.yellow to colors.yellowEdge
            }

            Tile.EMPTY -> {
                if (cell in board.hintLine) {
                    colors.hintLine to colors.hintLine
                } else {
                    colors.emptyTile to colors.emptyTile
                }
            }
        }
    Box(
        modifier
            .clip(shape)
            .background(edge)
            .then(
                when {
                    hinted -> Modifier.border(3.dp, colors.hintTarget, shape)
                    cell in board.hintTwin -> Modifier.border(3.dp, colors.hintTarget, shape)
                    broken || wrong -> Modifier.border(3.dp, colors.broken, shape)
                    else -> Modifier
                },
            ).clickable { onTileClick(cell) }
            .testTag(tileTag(cell, board.grid.size))
            .semantics {
                this.tile = tile
                tileGiven = given
                tileBroken = broken
                tileWrong = wrong
                tileHint = hinted
            },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(EDGE_FACE_FRACTION)
                .align(Alignment.TopCenter)
                .clip(shape)
                .background(face),
        ) {
            if (given && board.showGivens) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.6f))
                        .testTag("given_marker"),
                )
            }
        }
    }
}

private const val EDGE_FACE_FRACTION = 0.9f
private const val HALF = 0.5f
private const val QUARTER = 0.25f
private const val HEX_HEIGHT = 1.1547f
private const val HEX_OVERLAP = 0.2887f
