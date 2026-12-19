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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.joclegg.puzzles.mines.engine.Note
import com.joclegg.puzzles.mines.engine.Notes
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
    val marks: Set<Note> = emptySet(),
    val cages: Set<Note> = emptySet(),
    val hex: Boolean = false,
    val selected: Int? = null,
)

fun GameState.toBoardUi(
    showMines: Boolean,
    flagTargets: Set<Int> = emptySet(),
    notes: Notes = Notes(),
    selected: Int? = null,
) = BoardUi(
    columns = board.columns,
    rows = board.rows,
    opened = opened,
    flagged = flagged,
    mines = board.mines,
    numbers = List(board.cells) { board.mineCount(it) },
    exploded = exploded,
    hinted = hint?.cells.orEmpty().toSet() + flagTargets,
    showMines = showMines,
    marks = notes.marks,
    cages = notes.cages,
    hex = board.hex,
    selected = selected,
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
        val across =
            if (board.hex) {
                board.columns + 0.5f
            } else {
                board.columns.toFloat()
            }
        val fitted = ((maxWidth - Gap * (board.columns + 1)) / across).coerceAtMost(MaxCell)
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
            val overlap =
                if (board.hex) {
                    Gap - cell * HEX_OVERLAP
                } else {
                    Gap
                }
            Column(grid.testTag("board"), verticalArrangement = Arrangement.spacedBy(overlap)) {
                for (row in 0 until board.rows) {
                    val shift =
                        if (board.hex && row % 2 == 1) {
                            Modifier.padding(start = cell / 2)
                        } else {
                            Modifier
                        }
                    Row(shift, horizontalArrangement = Arrangement.spacedBy(Gap)) {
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
    val shape =
        if (board.hex) {
            HexagonShape
        } else {
            RoundedCornerShape(3.dp)
        }
    val height =
        if (board.hex) {
            size * HEX_HEIGHT
        } else {
            size
        }
    Box(
        modifier
            .size(size, height)
            .clip(shape)
            .background(background)
            .then(
                if (cell in board.hinted) {
                    Modifier.border(3.dp, colors.hint, shape)
                } else if (cell == board.selected) {
                    Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, shape)
                } else {
                    Modifier
                },
            ).notes(board, cell)
            .combinedClickable(onLongClick = { onFlag(cell) }, onClick = { onOpen(cell) })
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

@Composable
private fun Modifier.notes(
    board: BoardUi,
    cell: Int,
): Modifier {
    if (board.marks.none { it.cell == cell } && board.cages.none { it.cell == cell }) {
        return this
    }
    val colors = LocalMinesColors.current.notes
    val column = cell % board.columns
    return drawWithContent {
        val stroke = 3.dp.toPx()
        val dash = PathEffect.dashPathEffect(floatArrayOf(stroke * 1.5f, stroke))
        val firstMark = colors.indices.firstOrNull { Note(it, cell) in board.marks }
        if (firstMark != null) {
            drawRect(colors[firstMark].copy(alpha = MARK_ALPHA))
        }
        drawContent()
        val present = colors.indices.filter { Note(it, cell) in board.marks || Note(it, cell) in board.cages }
        present.forEach { colour ->
            val color = colors[colour]
            val depth = present.indexOf(colour)
            if (board.hex) {
                drawHexNote(board, cell, colour, color, depth, stroke, dash)
                return@forEach
            }
            val inset = stroke * depth + stroke / 2
            val left = inset
            val top = inset
            val right = size.width - inset
            val bottom = size.height - inset
            if (Note(colour, cell) in board.marks) {
                drawRect(color, Offset(left, top), Size(right - left, bottom - top), style = Stroke(stroke))
            } else if (Note(colour, cell) in board.cages) {
                fun caged(other: Int) = Note(colour, other) in board.cages

                if (!caged(cell - board.columns)) {
                    drawLine(color, Offset(left, top), Offset(right, top), stroke, pathEffect = dash)
                }
                if (!caged(cell + board.columns)) {
                    drawLine(color, Offset(left, bottom), Offset(right, bottom), stroke, pathEffect = dash)
                }
                if (column == 0 || !caged(cell - 1)) {
                    drawLine(color, Offset(left, top), Offset(left, bottom), stroke, pathEffect = dash)
                }
                if (column == board.columns - 1 || !caged(cell + 1)) {
                    drawLine(color, Offset(right, top), Offset(right, bottom), stroke, pathEffect = dash)
                }
            }
        }
    }
}

private fun DrawScope.drawHexNote(
    board: BoardUi,
    cell: Int,
    colour: Int,
    color: Color,
    depth: Int,
    stroke: Float,
    dash: PathEffect,
) {
    val scale = 1f - (stroke * (depth + 0.5f) * 2f) / size.width
    val cx = size.width / 2
    val cy = size.height / 2
    val points =
        listOf(
            0.5f to 0f,
            1f to 0.25f,
            1f to 0.75f,
            0.5f to 1f,
            0f to 0.75f,
            0f to 0.25f,
        ).map { (x, y) -> Offset(cx + (x * size.width - cx) * scale, cy + (y * size.height - cy) * scale) }
    if (Note(colour, cell) in board.marks) {
        val path = Path()
        path.moveTo(points[0].x, points[0].y)
        points.drop(1).forEach { path.lineTo(it.x, it.y) }
        path.close()
        drawPath(path, color, style = Stroke(stroke))
        return
    }
    val row = cell / board.columns
    val column = cell % board.columns
    val shift = row % 2
    listOf(
        row - 1 to column + shift,
        row to column + 1,
        row + 1 to column + shift,
        row + 1 to column + shift - 1,
        row to column - 1,
        row - 1 to column + shift - 1,
    ).forEachIndexed { index, (r, c) ->
        val open = r < 0 || r >= board.rows || c < 0 || c >= board.columns || Note(colour, r * board.columns + c) !in board.cages
        if (open) {
            drawLine(color, points[index], points[(index + 1) % 6], stroke, pathEffect = dash)
        }
    }
}

private const val MARK_ALPHA = 0.35f
private const val TEXT_FRACTION = 0.55f
private const val HEX_HEIGHT = 1.1547f
private const val HEX_OVERLAP = 0.2887f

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
private const val ICON_FRACTION = 0.6f
