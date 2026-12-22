package com.joclegg.puzzles.mines.feature.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.core.ui.BackButton
import com.joclegg.puzzles.core.ui.WinDialog
import com.joclegg.puzzles.core.ui.WinStat
import com.joclegg.puzzles.core.ui.formatDuration
import com.joclegg.puzzles.core.ui.minesText
import com.joclegg.puzzles.mines.feature.R
import com.joclegg.puzzles.mines.ui.HowToPlayButton
import com.joclegg.puzzles.mines.ui.LocalMinesColors
import com.joclegg.puzzles.mines.ui.MinesBoard
import com.joclegg.puzzles.mines.ui.MinesIcons
import com.joclegg.puzzles.mines.ui.ToolButton
import com.joclegg.puzzles.mines.ui.TourStep
import com.joclegg.puzzles.mines.ui.dialogTestTags
import com.joclegg.puzzles.mines.ui.rememberTourState
import com.joclegg.puzzles.mines.ui.tourTarget
import kotlinx.coroutines.launch

@Composable
fun GameRoute(
    viewModel: GameViewModel,
    onOpenGame: (Long) -> Unit,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(viewModel) {
        viewModel.onVisible()
        onPauseOrDispose { viewModel.onHidden() }
    }
    state?.let {
        GameScreen(
            state = it,
            onCellClick = viewModel::onCellClick,
            onCellLongClick = viewModel::onCellLongClick,
            onUndo = viewModel::onUndo,
            onFlagModeToggle = viewModel::onFlagModeToggle,
            onNotingToggle = viewModel::onNotingToggle,
            onNoteColour = viewModel::onNoteColour,
            onClearNotes = viewModel::onClearNotes,
            onZoom = viewModel::onZoom,
            onHint = viewModel::onHint,
            onRestart = viewModel::onRestart,
            onRevealSolution = viewModel::onRevealSolution,
            onNewPuzzle = { scope.launch { onOpenGame(viewModel.newPuzzle()) } },
            onTryAgain = { scope.launch { viewModel.retry()?.let(onOpenGame) } },
            onShowMines = viewModel::onShowMines,
            onSettings = onSettings,
            onHome = onHome,
            modifier = modifier,
        )
    }
}

@Composable
fun GameScreen(
    state: GameUiState,
    onCellClick: (Int) -> Unit,
    onCellLongClick: (Int) -> Unit,
    onUndo: () -> Unit,
    onFlagModeToggle: () -> Unit,
    onNotingToggle: () -> Unit,
    onNoteColour: (Int) -> Unit,
    onClearNotes: () -> Unit,
    onZoom: (Boolean) -> Unit,
    onHint: () -> Unit,
    onRestart: () -> Unit,
    onRevealSolution: () -> Unit,
    onNewPuzzle: () -> Unit,
    onTryAgain: () -> Unit,
    onShowMines: () -> Unit,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var revealing by remember { mutableStateOf(false) }
    val tour = rememberTourState()
    val colors = LocalMinesColors.current
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onHome)
            Column(Modifier.weight(1f)) {
                Text(state.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, modifier = Modifier.testTag("game_title"))
                val minesLeft =
                    minesText(
                        if (state.flagsLeft == 1) {
                            "1 mine left"
                        } else {
                            "${state.flagsLeft} mines left"
                        },
                    )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(MinesIcons.Flag, null, tint = colors.flag, modifier = Modifier.size(14.dp))
                    Text(
                        "${state.flagsLeft}",
                        modifier =
                            Modifier.padding(start = 2.dp).testTag("flags_left").semantics {
                                contentDescription =
                                    minesLeft
                            },
                    )
                    if (state.showTimer) {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            formatDuration(state.elapsedMs),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("timer"),
                        )
                    }
                }
            }
            ToolButton(MinesIcons.Undo, stringResource(R.string.undo_the_last_move), onUndo, tag = "undo", enabled = state.canUndo)
            if (state.showFlagButton) {
                ToolButton(
                    MinesIcons.Flag,
                    minesText(stringResource(R.string.flag_mode)),
                    onFlagModeToggle,
                    tag = "flag_mode",
                    modifier = Modifier.tourTarget(tour, "flag_mode"),
                    colors =
                        if (state.flagMode) {
                            IconButtonDefaults.filledTonalIconButtonColors()
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        },
                )
            }
            if (state.canZoom) {
                ToolButton(
                    if (state.zoomed) {
                        MinesIcons.ZoomOut
                    } else {
                        MinesIcons.ZoomIn
                    },
                    if (state.zoomed) {
                        stringResource(R.string.zoom_out)
                    } else {
                        stringResource(R.string.zoom_in)
                    },
                    { onZoom(!state.zoomed) },
                    tag = "zoom",
                )
            }
            if (state.showHints) {
                ToolButton(MinesIcons.Hint, stringResource(R.string.show_a_hint), onHint, tag = "hint", enabled = !state.over)
            }
            if (state.showTutorial) {
                HowToPlayButton(
                    rules(state.board.hex).map { minesText(it) },
                    tutorial(state.board.hex)
                        .filter { state.showFlagButton || it.target != "flag_mode" }
                        .map { it.copy(text = minesText(it.text)) },
                    tour,
                )
            }
            Column {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("game_menu").tourTarget(tour, "menu")) {
                    Icon(MinesIcons.More, contentDescription = stringResource(R.string.more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.dialogTestTags()) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.restart_this_board)) },
                        enabled = !state.over,
                        onClick = {
                            menuOpen = false
                            onRestart()
                        },
                        modifier = Modifier.testTag("restart"),
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_board)) },
                        onClick = {
                            menuOpen = false
                            onNewPuzzle()
                        },
                        modifier = Modifier.testTag("new_puzzle"),
                    )
                    if (state.allowReveal && !state.over) {
                        DropdownMenuItem(
                            text = { Text(minesText(stringResource(R.string.show_the_mines))) },
                            onClick = {
                                menuOpen = false
                                revealing = true
                            },
                            modifier = Modifier.testTag("menu_solution"),
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings)) },
                        onClick = {
                            menuOpen = false
                            onSettings()
                        },
                        modifier = Modifier.testTag("menu_settings"),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        state.hintMessage?.let {
            Text(
                minesText(it),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 24.dp).testTag("hint_message"),
            )
            Spacer(Modifier.height(8.dp))
        }
        if (state.lost) {
            Lost(onNewPuzzle, onTryAgain.takeIf { state.canRetry }, onShowMines.takeIf { state.minesHidden }, onHome)
        }
        MinesBoard(
            state.board,
            zoomed = state.zoomed,
            canZoom = state.canZoom,
            onZoom = onZoom,
            focusCell = state.focusCell,
            onOpen = onCellClick,
            onFlag = onCellLongClick,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .tourTarget(tour, "board"),
        )
        if (state.showNotes && !state.over) {
            NotesBar(state.noting, state.noteColour, onNotingToggle, onNoteColour, onClearNotes)
        }
        if (state.showFlagButton) {
            FlagModeButton(state.flagMode, state.tapToFlag, onFlagModeToggle)
        }
        Spacer(Modifier.height(12.dp))
    }
    if (revealing) {
        AlertDialog(
            onDismissRequest = { revealing = false },
            modifier = Modifier.dialogTestTags(),
            title = { Text(minesText(stringResource(R.string.show_the_mines_question))) },
            text = { Text(stringResource(R.string.this_ends_the_game_it_won_t_count)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        revealing = false
                        onRevealSolution()
                    },
                    modifier = Modifier.testTag("confirm_reveal"),
                ) { Text(minesText(stringResource(R.string.show_the_mines))) }
            },
            dismissButton = { TextButton(onClick = { revealing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (state.solved && state.resultSaved) {
        SolvedDialog(state, onNewPuzzle, onHome)
    }
}

@Composable
private fun FlagModeButton(
    on: Boolean,
    tapToFlag: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onToggle,
        colors =
            if (on) {
                ButtonDefaults.buttonColors()
            } else {
                ButtonDefaults.outlinedButtonColors()
            },
        modifier = modifier.padding(top = 8.dp).testTag("flag_mode_bottom"),
    ) {
        Icon(MinesIcons.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            if (tapToFlag) {
                stringResource(R.string.open_mode)
            } else {
                minesText(stringResource(R.string.flag_mode))
            },
        )
    }
}

@Composable
private fun NotesBar(
    noting: Boolean,
    colour: Int,
    onNotingToggle: () -> Unit,
    onNoteColour: (Int) -> Unit,
    onClearNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMinesColors.current.notes
    val names =
        listOf(
            stringResource(R.string.note_red),
            stringResource(R.string.note_blue),
            stringResource(R.string.note_green),
            stringResource(R.string.note_amber),
            stringResource(R.string.note_purple),
        )
    Row(
        modifier.padding(top = 8.dp).testTag("notes_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onNotingToggle,
            colors =
                if (noting) {
                    ButtonDefaults.buttonColors()
                } else {
                    ButtonDefaults.outlinedButtonColors()
                },
            modifier = Modifier.testTag("notes_toggle"),
        ) {
            Text(stringResource(R.string.notes))
        }
        colors.forEachIndexed { index, color ->
            val selected = noting && colour == index
            val label = stringResource(R.string.note_colour, names[index])
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        color.copy(
                            alpha =
                                if (selected) {
                                    1f
                                } else {
                                    UNSELECTED_ALPHA
                                },
                        ),
                    ).then(
                        if (selected) {
                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier
                        },
                    ).clickable { onNoteColour(index) }
                    .testTag("note_colour_$index")
                    .semantics { contentDescription = label },
            )
        }
        TextButton(onClick = onClearNotes, modifier = Modifier.testTag("notes_clear")) {
            Text(stringResource(R.string.clear_notes))
        }
    }
}

private const val UNSELECTED_ALPHA = 0.6f

@Composable
private fun Lost(
    onNewPuzzle: () -> Unit,
    onTryAgain: (() -> Unit)?,
    onShowMines: (() -> Unit)?,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier.padding(horizontal = 16.dp, vertical = 8.dp).testTag("lost")) {
        onShowMines?.let {
            TextButton(onClick = it, modifier = Modifier.padding(horizontal = 8.dp).testTag("lost_show_mines")) {
                Text(minesText(stringResource(R.string.show_mines)))
            }
        }
        Text(
            minesText(stringResource(R.string.boom)),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        FlowRow(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            onTryAgain?.let {
                Button(onClick = it, modifier = Modifier.testTag("lost_try_again")) { Text(minesText(stringResource(R.string.try_again))) }
            }
            Button(
                onClick = onNewPuzzle,
                modifier = Modifier.testTag("lost_new_board"),
            ) { Text(minesText(stringResource(R.string.new_board))) }
            TextButton(onClick = onHome, modifier = Modifier.testTag("lost_home")) { Text(minesText(stringResource(R.string.home))) }
        }
    }
}

@Composable
private fun SolvedDialog(
    state: GameUiState,
    onNewPuzzle: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WinDialog(
        dailyDate = state.dailyDate,
        title = stringResource(R.string.cleared),
        accent = LocalMinesColors.current.accent,
        dailyGroup = "MINES",
        newLabel = state.levelLabel,
        newTag = "solved_new_puzzle",
        onNew = onNewPuzzle,
        newBest = state.newBest,
        stats =
            buildList {
                add(WinStat(stringResource(R.string.time), formatDuration(state.elapsedMs), "solved_time"))
                if (state.hints > 0) {
                    add(WinStat(stringResource(R.string.hints), "${state.hints}"))
                }
            },
        modifier = modifier.dialogTestTags().testTag("solved_dialog"),
    ) {
        TextButton(onClick = onHome, modifier = Modifier.testTag("solved_home")) { Text(stringResource(R.string.home)) }
    }
}

private fun rules(hex: Boolean): List<String> =
    listOf(
        "Open every cell that is not a mine.",
        "A number tells you how many of the ${if (hex) "six" else "eight"} cells around it hide a mine. Flag the cells you know are mines.",
        "Every board can be cleared by reasoning alone, starting from the open area. You never have to guess.",
    )

private fun tutorial(hex: Boolean): List<TourStep> =
    listOf(
        TourStep(
            "board",
            if (hex) {
                "Tap a cell to open it. Each number counts the mines in the six cells around it. Long press to flag a mine, " +
                    "or tap a number and then a cell next to it."
            } else {
                "Tap a cell to open it. Each number counts the mines in the eight cells around it. Long press to flag a mine, " +
                    "or tap a number and then a square next to it."
            },
        ),
        TourStep("flag_mode", "Or turn on flag mode, and taps place flags instead."),
        TourStep("menu", "Restart, a new board and settings live in this menu."),
    )
