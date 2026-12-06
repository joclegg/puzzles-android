package com.joclegg.puzzles.mines.feature.game

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.joclegg.puzzles.mines.ui.BoardUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `given a narrow screen with all tools when the timer is shown then the full time fits on one line`() {
        // Arrange
        val board =
            BoardUi(
                columns = 16,
                rows = 30,
                opened = List(480) { false },
                flagged = List(480) { false },
                mines = List(480) { false },
                numbers = List(480) { 0 },
                exploded = null,
                hinted = emptySet(),
                showMines = false,
            )
        val state =
            GameUiState(
                title = "Daily · 6",
                levelLabel = "Hard",
                canZoom = true,
                board = board,
                focusCell = 0,
                flagsLeft = 99,
                elapsedMs = 45_296_000,
                hintMessage = null,
                hints = 0,
                showTimer = true,
                flagMode = false,
                zoomed = false,
                canUndo = true,
                solved = false,
                lost = false,
                newBest = false,
                resultSaved = false,
            )

        // Act
        compose.setContent {
            GameScreen(
                state = state,
                onCellClick = {},
                onCellLongClick = {},
                onUndo = {},
                onFlagModeToggle = {},
                onZoomToggle = {},
                onHint = {},
                onRestart = {},
                onRevealSolution = {},
                onNewPuzzle = {},
                onSettings = {},
                onHome = {},
                modifier = Modifier.size(width = 320.dp, height = 480.dp),
            )
        }

        // Assert
        val timer = compose.onNodeWithTag("timer").assertIsDisplayed().assertTextEquals("12:34:56")
        val layouts = mutableListOf<TextLayoutResult>()
        timer.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(1, layouts.single().lineCount)
        assertFalse(layouts.single().hasVisualOverflow)
    }
}
