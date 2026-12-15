package com.joclegg.puzzles.mines.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.joclegg.puzzles.mines.engine.GameState
import kotlin.math.roundToInt

@Immutable
data class BoardUi(
    val columns: Int,
    val rows: Int,
    val opened: List<Boolean>,
    val flagged: List<Boolean>,
    val mines: List<Boolean>,
    val numbers: List<Int>,
    val exploded: Int?,
    val hinted: Set<Int>,
    val showMines: Boolean,
)

fun GameState.toBoardUi(
    showMines: Boolean,
    flagTargets: Set<Int> = emptySet(),
) =
    BoardUi(
        columns = board.columns,
        rows = board.rows,
        opened = opened,
        flagged = flagged,
        mines = board.mines,
        numbers = List(board.cells) { board.mineCount(it) },
        exploded = exploded,
        hinted = hint?.cells.orEmpty().toSet() + flagTargets,
        showMines = showMines,
    )

private val Gap = 1.dp
private val ZoomedCell = 40.dp
private val MaxCell = 44.dp

@Composable
fun MinesBoard(
    board: BoardUi,
    zoomed: Boolean,
    canZoom: Boolean,
    onZoom: (Boolean) -> Unit,
    focusCell: Int,
    onOpen: (Int) -> Unit,
    onFlag: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMinesColors.current
    val setZoom = rememberUpdatedState(onZoom)
    val pinch =
        if (canZoom) {
            Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var initialDistance: Float? = null
                    var scale = 1f
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val touches = event.changes.filter { it.pressed }
                        if (touches.size == 2) {
                            val distance = (touches[0].position - touches[1].position).getDistance()
                            val start = initialDistance
                            if (start == null) {
                                initialDistance = distance
                            } else if (start > 0f) {
                                scale = distance / start
                            }
                        }
                        if (touches.size > 1 || initialDistance != null) {
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    when {
                        scale >= 1.15f -> setZoom.value(true)
                        scale <= 0.85f -> setZoom.value(false)
                    }
                }
            }
        } else {
            Modifier
        }
    BoxWithConstraints(modifier) {
        val fitted = ((maxWidth - Gap * (board.columns + 1)) / board.columns).coerceAtMost(MaxCell)
        val cell =
            if (zoomed) {
                ZoomedCell
            } else {
                fitted
            }
        val grid =
            Modifier
                .background(colors.line, RoundedCornerShape(8.dp))
                .padding(Gap)
        val vertical = rememberScrollState()
        val horizontal = rememberScrollState()
        val fittedVertical = rememberScrollState()
        val density = LocalDensity.current
        val viewWidth = maxWidth
        val viewHeight = maxHeight
        LaunchedEffect(zoomed) {
            if (zoomed) {
                with(density) {
                    val step = (cell + Gap).toPx()
                    val x = step * (focusCell % board.columns) - (viewWidth.toPx() - step) / 2
                    val y = step * (focusCell / board.columns) - (viewHeight.toPx() - step) / 2
                    horizontal.scrollTo(x.roundToInt().coerceAtLeast(0))
                    vertical.scrollTo(y.roundToInt().coerceAtLeast(0))
                }
            }
        }
        val scrolling =
            if (zoomed) {
                Modifier
                    .heightIn(max = maxHeight)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            horizontal.dispatchRawDelta(-drag.x)
                            vertical.dispatchRawDelta(-drag.y)
                        }
                    }.verticalScroll(vertical, enabled = false)
                    .horizontalScroll(horizontal, enabled = false)
            } else {
                Modifier.verticalScroll(fittedVertical)
            }
        Box(Modifier.align(Alignment.TopCenter).then(pinch).then(scrolling)) {
            Column(grid.testTag("board"), verticalArrangement = Arrangement.spacedBy(Gap)) {
                for (row in 0 until board.rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
                        for (column in 0 until board.columns) {
                            CellView(board, row * board.columns + column, cell, onOpen, onFlag)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CellView(
    board: BoardUi,
    cell: Int,
    size: Dp,
    onOpen: (Int) -> Unit,
    onFlag: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMinesColors.current
    val opened = board.opened[cell]
    val flagged = board.flagged[cell]
    val mine = board.mines[cell]
    val number = board.numbers[cell]
    val state =
        when {
            opened && number > 0 -> "$number"
            opened -> "open"
            flagged -> "flagged"
            (board.showMines || cell == board.exploded) && mine -> "mine"
            else -> "hidden"
        }
    val background =
        when {
            cell == board.exploded -> colors.exploded
            opened -> colors.open
            flagged && board.showMines && !mine -> colors.wrong.copy(alpha = 0.4f)
            else -> colors.hidden
        }
    val fontSize = with(LocalDensity.current) { (size * TEXT_FRACTION).toSp() }
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(3.dp))
            .background(background)
            .then(
                if (cell in board.hinted) {
                    Modifier.border(3.dp, colors.hint, RoundedCornerShape(3.dp))
                } else {
                    Modifier
                },
            ).combinedClickable(onLongClick = { onFlag(cell) }, onClick = { onOpen(cell) })
            .testTag(cellTag(cell, board.columns))
            .semantics { contentDescription = "Row ${cell / board.columns + 1}, column ${cell % board.columns + 1}, $state" },
        contentAlignment = Alignment.Center,
    ) {
        when {
            opened && number > 0 -> {
                Text("$number", color = colors.numbers[number - 1], fontWeight = FontWeight.Bold, fontSize = fontSize)
            }

            !opened && flagged -> {
                Icon(MinesIcons.Flag, null, tint = colors.flag, modifier = Modifier.size(size * ICON_FRACTION))
            }

            !opened && (board.showMines || cell == board.exploded) && mine -> {
                Text("●", color = colors.mine, fontSize = fontSize)
            }
        }
    }
}

private const val TEXT_FRACTION = 0.55f
private const val ICON_FRACTION = 0.6f
