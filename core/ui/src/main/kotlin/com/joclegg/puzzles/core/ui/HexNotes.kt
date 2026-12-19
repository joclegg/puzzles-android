package com.joclegg.puzzles.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** Where a note digit sits in a pointy-top hexagonal cell, as fractions of the cell's width and height. */
data class HexNoteSpot(
    val digit: Int,
    val x: Float,
    val y: Float,
)

private val ROW_Y = listOf(0.29f, 0.5f, 0.71f)
private const val PITCH = 0.25f
private const val NARROW_PITCH = 0.18f

/**
 * Lays note digits out in three rows that follow the hexagon, so none sit in the clipped corners:
 * seven digits as a honeycomb (2, 3, 2), nine as three rows of three with the outer rows drawn in.
 */
fun hexNoteSpots(count: Int): List<HexNoteSpot> {
    val rows =
        if (count <= 7) {
            val top = (count - 3).coerceAtLeast(0) / 2
            listOf(top, minOf(3, count), count - top - minOf(3, count))
        } else {
            val top = (count - 3) / 2
            listOf(top, 3, count - top - 3)
        }
    var digit = 1
    return rows.flatMapIndexed { row, size ->
        val pitch = if (row != 1 && size >= 3) NARROW_PITCH else PITCH
        List(size) { i -> HexNoteSpot(digit++, 0.5f + (i - (size - 1) / 2f) * pitch, ROW_Y[row]) }
    }
}

/** Draws [note] for each digit at its [hexNoteSpots] place inside a hexagonal cell. */
@Composable
fun HexNotes(
    count: Int,
    modifier: Modifier = Modifier,
    note: @Composable (Int) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val box = minOf(maxWidth * PITCH, maxHeight * 0.21f)
        hexNoteSpots(count).forEach { spot ->
            Box(
                Modifier
                    .size(box)
                    .offset(x = maxWidth * spot.x - box / 2, y = maxHeight * spot.y - box / 2),
                contentAlignment = Alignment.Center,
            ) { note(spot.digit) }
        }
    }
}
