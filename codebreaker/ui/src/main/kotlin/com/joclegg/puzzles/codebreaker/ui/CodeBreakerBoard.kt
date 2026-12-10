package com.joclegg.puzzles.codebreaker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.joclegg.puzzles.codebreaker.engine.Feedback
import com.joclegg.puzzles.codebreaker.engine.GameState
import com.joclegg.puzzles.codebreaker.engine.MAX_GUESSES
import com.joclegg.puzzles.codebreaker.engine.feedback

@Immutable
data class GuessUi(
    val pegs: List<Int>,
    val score: Feedback,
)

@Immutable
data class BoardUi(
    val pegs: Int,
    val guesses: List<GuessUi>,
    val draft: List<Int?>,
    val revealed: Set<Int>,
    val over: Boolean,
    val selectedSlot: Int? = null,
    val rows: Int = MAX_GUESSES,
)

fun GameState.toBoardUi(
    over: Boolean,
    selectedSlot: Int? = null,
) = BoardUi(
    pegs = puzzle.pegs,
    guesses = guesses.map { GuessUi(it, feedback(puzzle.code, it)) },
    draft = draft,
    revealed = revealed.toSet(),
    over = over,
    selectedSlot = selectedSlot,
    rows = guessLimit,
)

@Composable
fun CodeBreakerBoard(
    board: BoardUi,
    showNumbers: Boolean,
    onSlotClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCodeBreakerColors.current
    val pegSize =
        when {
            board.pegs > 5 -> 32.dp
            board.pegs > 4 -> 36.dp
            else -> 40.dp
        }
    Column(
        modifier.background(colors.board, RoundedCornerShape(12.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (row in 0 until board.rows) {
            val guess = board.guesses.getOrNull(row)
            val current = !board.over && row == board.guesses.size
            Row(
                Modifier
                    .then(
                        if (current) {
                            Modifier.border(2.dp, colors.accent, RoundedCornerShape(10.dp))
                        } else {
                            Modifier
                        },
                    ).padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag(guessTag(row))
                    .semantics {
                        if (guess != null) {
                            contentDescription = "Guess ${row + 1}: ${guess.score.exact} right, ${guess.score.partial} wrong place"
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("${row + 1}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(18.dp))
                for (slot in 0 until board.pegs) {
                    when {
                        guess != null -> {
                            Peg(guess.pegs[slot], showNumbers, size = pegSize)
                        }

                        current -> {
                            Peg(
                                board.draft[slot],
                                showNumbers,
                                Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = slot !in board.revealed) { onSlotClick(slot) }
                                    .then(
                                        if (slot == board.selectedSlot) {
                                            Modifier.border(2.dp, colors.accent, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    ).semantics { selected = slot == board.selectedSlot }
                                    .testTag(slotTag(slot)),
                                size = pegSize,
                                highlighted = slot in board.revealed,
                            )
                        }

                        else -> {
                            Peg(null, false, size = pegSize)
                        }
                    }
                }
                Score(guess?.score ?: Feedback(0, 0), board.pegs)
            }
        }
    }
}

@Composable
private fun Score(
    score: Feedback,
    pegs: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCodeBreakerColors.current
    val columns =
        if (pegs > 4) {
            3
        } else {
            2
        }
    FlowRow(
        modifier.width((columns * 16).dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        maxItemsInEachRow = columns,
    ) {
        for (index in 0 until pegs) {
            val mark =
                when {
                    index < score.exact -> Modifier.background(colors.exact, CircleShape)
                    index < score.exact + score.partial -> Modifier.border(2.dp, colors.partial, CircleShape)
                    else -> Modifier.background(colors.slot, CircleShape)
                }
            Box(Modifier.size(12.dp).then(mark))
        }
    }
}

@Composable
fun Palette(
    colours: Int,
    showNumbers: Boolean,
    enabled: Boolean,
    onColourClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedColour: Int? = null,
) {
    val colors = LocalCodeBreakerColors.current
    Row(
        modifier.semantics { contentDescription = "Colours" },
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        for (colour in 0 until colours) {
            Peg(
                colour,
                showNumbers,
                Modifier
                    .clip(CircleShape)
                    .clickable(enabled = enabled) { onColourClick(colour) }
                    .then(
                        if (colour == selectedColour) {
                            Modifier.border(2.dp, colors.accent, CircleShape)
                        } else {
                            Modifier
                        },
                    ).semantics { selected = colour == selectedColour }
                    .testTag(colourTag(colour)),
                size =
                    if (colours > 7) {
                        36.dp
                    } else {
                        40.dp
                    },
            )
        }
    }
}
