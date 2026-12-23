package com.joclegg.puzzles.sudoku.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.core.ui.BackButton
import com.joclegg.puzzles.core.ui.BoardText
import com.joclegg.puzzles.core.ui.WinDialog
import com.joclegg.puzzles.core.ui.WinStat
import com.joclegg.puzzles.core.ui.formatDuration
import com.joclegg.puzzles.sudoku.core.data.GameMode
import com.joclegg.puzzles.sudoku.core.data.isHex
import com.joclegg.puzzles.sudoku.core.data.isKiller
import com.joclegg.puzzles.sudoku.engine.Difficulty
import com.joclegg.puzzles.sudoku.engine.InputMode
import com.joclegg.puzzles.sudoku.feature.R
import com.joclegg.puzzles.sudoku.ui.HintButton
import com.joclegg.puzzles.sudoku.ui.HowToPlayButton
import com.joclegg.puzzles.sudoku.ui.KeypadTool
import com.joclegg.puzzles.sudoku.ui.LocalSudokuColors
import com.joclegg.puzzles.sudoku.ui.NumberPad
import com.joclegg.puzzles.sudoku.ui.SudokuBoard
import com.joclegg.puzzles.sudoku.ui.SudokuIcons
import com.joclegg.puzzles.sudoku.ui.TourState
import com.joclegg.puzzles.sudoku.ui.TourStep
import com.joclegg.puzzles.sudoku.ui.dialogTestTags
import com.joclegg.puzzles.sudoku.ui.gameTitle
import com.joclegg.puzzles.sudoku.ui.label
import com.joclegg.puzzles.sudoku.ui.rememberTourState
import com.joclegg.puzzles.sudoku.ui.tourTarget

@Composable
fun GameRoute(
    viewModel: GameViewModel,
    onSettings: (GameMode) -> Unit,
    onHome: () -> Unit,
    onNewPuzzle: (GameMode, Difficulty) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onVisible()
        onPauseOrDispose { viewModel.onHidden() }
    }
    val solved = state?.takeIf { it.resultSaved }
    state?.let {
        GameScreen(
            state = it,
            onCellClick = viewModel::onCellClick,
            onDigitClick = viewModel::onDigitClick,
            onUndo = viewModel::onUndo,
            onRedo = viewModel::onRedo,
            onErase = viewModel::onErase,
            onToggleNotes = viewModel::onToggleNotes,
            onMark = viewModel::onMark,
            onRestart = viewModel::onRestart,
            onRevealSolution = viewModel::onRevealSolution,
            onHint = viewModel::onHint,
            onSettings = { onSettings(it.mode) },
            onHome = onHome,
            modifier = modifier,
        )
    }
    solved?.let { SolvedScreen(it, onDismiss = onHome, onNewPuzzle = onNewPuzzle) }
}

@Composable
private fun SolvedScreen(
    state: GameUiState,
    onDismiss: () -> Unit,
    onNewPuzzle: (GameMode, Difficulty) -> Unit,
    modifier: Modifier = Modifier,
) {
    WinDialog(
        dailyDate = state.dailyDate,
        title = stringResource(R.string.solved),
        accent = LocalSudokuColors.current.accent,
        dailyGroup = "SUDOKU_${state.mode.name}",
        newLabel = state.difficulty?.label(),
        newTag = "solved_new_puzzle",
        onNew =
            state.difficulty?.takeUnless { state.custom }?.let { level ->
                { onNewPuzzle(state.mode, level) }
            },
        newBest = state.newBest,
        stats =
            buildList {
                add(WinStat(stringResource(R.string.time), formatDuration(state.elapsedMs), "final_time"))
                if (state.showMistakeCount) {
                    add(WinStat(stringResource(R.string.mistakes), "${state.mistakes}"))
                }
            },
        modifier = modifier.dialogTestTags().testTag("solved_screen"),
    ) {
        TextButton(onClick = onDismiss, modifier = Modifier.testTag("solved_home")) { Text(stringResource(R.string.home)) }
    }
}

@Composable
fun GameScreen(
    state: GameUiState,
    onCellClick: (Int) -> Unit,
    onDigitClick: (Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onErase: () -> Unit,
    onToggleNotes: () -> Unit,
    onMark: () -> Unit,
    onRestart: () -> Unit,
    onRevealSolution: () -> Unit,
    onHint: () -> Unit,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tour = rememberTourState()
    Column(
        modifier.fillMaxSize().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GameHeader(
            state,
            tour = tour,
            onBack = onHome,
            onRestart = onRestart,
            onRevealSolution = onRevealSolution,
            onHint = onHint,
            onUndo = onUndo,
            onRedo = onRedo,
            onSettings = onSettings,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        BoardText {
            SudokuBoard(board = state.board, onCellClick = onCellClick, modifier = Modifier.tourTarget(tour, "board"))
        }
        Text(
            state.hintMessage.orEmpty(),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = 16.dp).testTag("hint_message"),
        )
        state.combinations?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp).testTag("combinations"))
        }
        BoardText {
            NumberPad(
                onDigit = onDigitClick,
                activeDigit = state.activeDigit.takeIf { state.inputMode == InputMode.DIGIT_FIRST },
                doneDigits = state.doneDigits,
                counts =
                    if (state.showDigitCounts) {
                        state.digitCounts
                    } else {
                        emptyList()
                    },
                digits = state.board.grid.digits,
                tools =
                    listOf(
                        KeypadTool(
                            icon = SudokuIcons.Eraser,
                            description =
                                if (state.inputMode == InputMode.DIGIT_FIRST) {
                                    stringResource(R.string.eraser_tap_cells_to_clear_them_tap)
                                } else {
                                    stringResource(R.string.erase_the_selected_cell)
                                },
                            onClick = onErase,
                            tag = "erase",
                            on = state.eraserActive,
                        ),
                        KeypadTool(
                            icon = SudokuIcons.Pencil,
                            description =
                                if (state.notesMode) {
                                    stringResource(R.string.notes_on_numbers_go_in_as_pencil)
                                } else {
                                    stringResource(R.string.notes_off_tap_to_add_pencil_marks)
                                },
                            onClick = onToggleNotes,
                            tag = "notes",
                            on = state.notesMode,
                        ),
                        KeypadTool(
                            icon = SudokuIcons.Mark,
                            description =
                                if (state.inputMode == InputMode.DIGIT_FIRST) {
                                    stringResource(R.string.mark_tap_cells_to_box_them_in_red_tap)
                                } else {
                                    stringResource(R.string.box_the_selected_cell_in_red_to)
                                },
                            onClick = onMark,
                            tag = "mark",
                            on = state.markActive,
                        ),
                    ),
                modifier = Modifier.padding(horizontal = 8.dp).tourTarget(tour, "pad"),
            )
        }
    }
}

@Composable
private fun GameHeader(
    state: GameUiState,
    tour: TourState,
    onBack: () -> Unit,
    onRestart: () -> Unit,
    onRevealSolution: () -> Unit,
    onHint: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title =
        gameTitle(
            killer = state.mode.isKiller,
            custom = state.custom,
            difficulty = state.difficulty,
            answerKnown = state.answerKnown,
        )
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).testTag("game_title"),
            )
            PuzzleMenu(state, onRestart, onRevealSolution, onSettings, Modifier.tourTarget(tour, "menu"))
        }
        Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            FlowRow(Modifier.weight(1f), itemVerticalAlignment = Alignment.CenterVertically) {
                if (state.checking && state.showMistakeCount) {
                    Text(
                        "Mistakes: ${state.mistakes}",
                        color =
                            if (state.mistakes > 0) {
                                LocalSudokuColors.current.wrong
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        modifier = Modifier.padding(end = 12.dp).testTag("mistakes"),
                    )
                }
                if (state.revealed) {
                    Text(
                        stringResource(R.string.solution_shown),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("solution_shown"),
                    )
                } else if (state.showTimer) {
                    Text(
                        formatDuration(state.elapsedMs),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("timer"),
                    )
                }
            }
            IconButton(onClick = onUndo, enabled = state.canUndo, modifier = Modifier.testTag("undo")) {
                Icon(SudokuIcons.Undo, contentDescription = stringResource(R.string.undo_the_last_move))
            }
            IconButton(onClick = onRedo, enabled = state.canRedo, modifier = Modifier.testTag("redo")) {
                Icon(SudokuIcons.Redo, contentDescription = stringResource(R.string.redo_the_move_you_undid))
            }
            if (state.showHints) {
                HintButton(onHint, enabled = !state.completed && !state.revealed, modifier = Modifier.tourTarget(tour, "hint"))
            }
            if (state.showTutorial) {
                HowToPlayButton(rules(state.mode.isHex), tutorial(state.inputMode == InputMode.DIGIT_FIRST), tour)
            }
        }
    }
}

private fun rules(hex: Boolean): List<String> =
    if (hex) {
        listOf(
            "Fill the grid so every flower of seven cells has each number from 1 to 7 once.",
            "No number repeats along a straight line of cells, in any of the three directions.",
            KILLER_RULE,
        )
    } else {
        listOf("Fill the grid so every row, column and box has each number once.", KILLER_RULE)
    }

private const val KILLER_RULE =
    "In killer sudoku the numbers in each dashed cage also add up to its total, with no number repeated in a cage."

private fun tutorial(digitFirst: Boolean): List<TourStep> =
    listOf(
        if (digitFirst) {
            TourStep("board", "Shaded cells are givens and can't change.")
        } else {
            TourStep("board", "Tap a cell to select it. Shaded cells are givens and can't change.")
        },
        if (digitFirst) {
            TourStep(
                "pad",
                "Pick a number, then tap cells to place it. The pencil puts numbers in as notes. " +
                    "The eraser and Mark are modes: tap cells to clear them or box them in red, tap the tool again to stop.",
            )
        } else {
            TourStep(
                "pad",
                "Tap a cell, then a number to place it. The pencil puts numbers in as notes, the eraser clears a cell and Mark boxes it in red.",
            )
        },
        TourStep("hint", "Stuck? The bulb points at a cell you can fill next and says why."),
        TourStep("menu", "Restart, show the solution and settings live in this menu."),
    )

private enum class PuzzleAction { RESTART, REVEAL }

@Composable
private fun PuzzleMenu(
    state: GameUiState,
    onRestart: () -> Unit,
    onRevealSolution: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<PuzzleAction?>(null) }
    val playing = !state.completed
    Box(modifier) {
        IconButton(onClick = { open = true }, modifier = Modifier.testTag("puzzle_menu")) {
            Icon(SudokuIcons.More, contentDescription = stringResource(R.string.puzzle_options))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.dialogTestTags()) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.restart_puzzle)) },
                enabled = playing,
                onClick = {
                    open = false
                    confirming = PuzzleAction.RESTART
                },
                modifier = Modifier.testTag("menu_restart"),
            )
            if (state.allowReveal) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.show_solution)) },
                    enabled = playing && state.answerKnown,
                    onClick = {
                        open = false
                        confirming = PuzzleAction.REVEAL
                    },
                    modifier = Modifier.testTag("menu_solution"),
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.settings)) },
                onClick = {
                    open = false
                    onSettings()
                },
                modifier = Modifier.testTag("menu_settings"),
            )
        }
    }
    confirming?.let { action ->
        AlertDialog(
            onDismissRequest = { confirming = null },
            modifier = Modifier.dialogTestTags().testTag("puzzle_confirm"),
            title = {
                Text(
                    when (action) {
                        PuzzleAction.RESTART -> stringResource(R.string.restart_this_puzzle)
                        PuzzleAction.REVEAL -> stringResource(R.string.show_the_solution)
                    },
                )
            },
            text = {
                Text(
                    when (action) {
                        PuzzleAction.RESTART -> stringResource(R.string.your_numbers_pencil_marks_mistakes_and)
                        PuzzleAction.REVEAL -> stringResource(R.string.this_ends_the_game_it_won_t_count)
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = null
                        when (action) {
                            PuzzleAction.RESTART -> onRestart()
                            PuzzleAction.REVEAL -> onRevealSolution()
                        }
                    },
                    modifier = Modifier.testTag("confirm_action"),
                ) {
                    Text(
                        when (action) {
                            PuzzleAction.RESTART -> stringResource(R.string.restart)
                            PuzzleAction.REVEAL -> stringResource(R.string.show_solution)
                        },
                    )
                }
            },
            dismissButton = { TextButton(onClick = { confirming = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
