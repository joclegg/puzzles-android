package com.joclegg.puzzles.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val RADIUS = 17f
private const val TILE_RADIUS = 13.8f
private const val LABEL_SIZE = 28f
private val CENTRES = listOf(Offset(28f, 15.25f), Offset(13.28f, 40.75f), Offset(42.72f, 40.75f))

@Composable
fun HexTileTrio(
    colours: List<Color>,
    modifier: Modifier = Modifier,
    label: @Composable (Int) -> Unit = {},
) {
    HexTrio(
        onDraw = {
            colours.forEachIndexed { index, colour ->
                val tile = path(corners(CENTRES[index], TILE_RADIUS))
                drawPath(tile, colour)
                drawPath(tile, colour, style = Stroke(3.2.dp.toPx(), join = StrokeJoin.Round))
            }
        },
        modifier = modifier,
        label = label,
    )
}

@Composable
fun HexGridTrio(
    fills: List<Color>,
    line: Color,
    modifier: Modifier = Modifier,
    outline: Color = Color.Unspecified,
    slashed: Boolean = false,
    label: @Composable (Int) -> Unit = {},
) {
    HexTrio(
        onDraw = {
            val cells = CENTRES.map { corners(it, RADIUS) }
            val (top, left, right) = cells
            fills.forEachIndexed { index, fill ->
                val cell = path(cells[index])
                drawPath(cell, fill)
                drawPath(cell, line, style = Stroke(1.dp.toPx()))
            }
            if (slashed) {
                drawLine(line, top[5] * density, top[2] * density, strokeWidth = 1.dp.toPx())
            }
            if (outline != Color.Unspecified) {
                val edge = listOf(top[4], top[5], top[0], top[1], top[2]) + right.subList(1, 5) + left.subList(3, 6)
                drawPath(path(edge), outline, style = Stroke(2.4.dp.toPx(), join = StrokeJoin.Round))
            }
        },
        modifier = modifier,
        label = label,
    )
}

@Composable
private fun HexTrio(
    onDraw: DrawScope.() -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (Int) -> Unit,
) {
    Box(modifier.size(56.dp)) {
        Canvas(Modifier.size(56.dp), onDraw)
        CENTRES.forEachIndexed { index, centre ->
            Box(
                Modifier.offset(x = (centre.x - LABEL_SIZE / 2).dp, y = (centre.y - LABEL_SIZE / 2).dp).size(LABEL_SIZE.dp),
                contentAlignment = Alignment.Center,
            ) { label(index) }
        }
    }
}

private fun corners(
    centre: Offset,
    radius: Float,
): List<Offset> =
    List(6) { corner ->
        val angle = (corner * PI / 3 - PI / 2).toFloat()
        Offset(centre.x + radius * cos(angle), centre.y + radius * sin(angle))
    }

private fun DrawScope.path(corners: List<Offset>): Path =
    Path().apply {
        corners.forEachIndexed { index, corner ->
            if (index == 0) {
                moveTo(corner.x * density, corner.y * density)
            } else {
                lineTo(corner.x * density, corner.y * density)
            }
        }
        close()
    }
