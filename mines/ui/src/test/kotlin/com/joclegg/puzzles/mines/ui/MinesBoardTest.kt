package com.joclegg.puzzles.mines.ui

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MinesBoardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `given a hard board taller than the screen when scrolling without zoom then the last clue is reachable`() {
        // Arrange
        val board =
            BoardUi(
                columns = 16,
                rows = 30,
                opened = List(480) { it == 479 },
                flagged = List(480) { false },
                mines = List(480) { it == 478 },
                numbers =
                    List(480) {
                        if (it == 479) {
                            1
                        } else {
                            0
                        }
                    },
                exploded = null,
                hinted = emptySet(),
                showMines = false,
            )
        compose.setContent {
            MinesBoard(board, false, 0, {}, {}, Modifier.size(width = 320.dp, height = 400.dp))
        }

        // Act
        val clue = compose.onNodeWithContentDescription("Row 30, column 16, 1").performScrollTo()

        // Assert
        clue.assertIsDisplayed()
    }
}
