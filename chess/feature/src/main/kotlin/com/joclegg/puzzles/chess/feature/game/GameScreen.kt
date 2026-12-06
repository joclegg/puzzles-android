package com.joclegg.puzzles.chess.feature.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.chess.engine.Side
import com.joclegg.puzzles.chess.feature.R
import com.joclegg.puzzles.chess.ui.ChessBoard
import com.joclegg.puzzles.chess.ui.ChessIcons
import com.joclegg.puzzles.chess.ui.HowToPlayButton
import com.joclegg.puzzles.chess.ui.LocalChessColors
import com.joclegg.puzzles.chess.ui.ToolButton
import com.joclegg.puzzles.chess.ui.TourStep
import com.joclegg.puzzles.chess.ui.dialogTestTags
import com.joclegg.puzzles.chess.ui.pieceDrawable
import com.joclegg.puzzles.chess.ui.pieceName
import com.joclegg.puzzles.chess.ui.promotionTag
import com.joclegg.puzzles.chess.ui.rememberTourState
import com.joclegg.puzzles.chess.ui.tourTarget
import com.joclegg.puzzles.core.ui.BackButton
import com.joclegg.puzzles.core.ui.HelpersHint
import com.joclegg.puzzles.core.ui.WinDialog
import com.joclegg.puzzles.core.ui.WinStat
import com.joclegg.puzzles.core.ui.formatDuration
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
            onSquare = viewModel::onSquare,
            onPromote = viewModel::onPromote,
            onCancelPromotion = viewModel::onCancelPromotion,
            onUndo = viewModel::onUndo,
            onHint = viewModel::onHint,
            onRestart = viewModel::onRestart,
            onRevealSolution = viewModel::onRevealSolution,
            onNewPuzzle = { scope.launch { onOpenGame(viewModel.newPuzzle()) } },
            onSettings = onSettings,
            onHome = onHome,
            modifier = modifier,
        )
    }
}

@Composable
fun GameScreen(
    state: GameUiState,
    onSquare: (Int) -> Unit,
    onPromote: (Char) -> Unit,
    onCancelPromotion: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onRestart: () -> Unit,
    onRevealSolution: () -> Unit,
    onNewPuzzle: () -> Unit,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var revealing by remember { mutableStateOf(false) }
    val tour = rememberTourState()
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onHome)
            Column(Modifier.weight(1f)) {
                Text(state.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("game_title"))
                Row {
                    if (state.showTimer) {
                        Text(formatDuration(state.elapsedMs), modifier = Modifier.testTag("timer"))
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(stringResource(R.string.rated, state.rating), modifier = Modifier.testTag("rating"))
                }
            }
            ToolButton(ChessIcons.Undo, stringResource(R.string.undo_the_last_move), onUndo, tag = "undo", enabled = state.canUndo)
            if (state.showHints) {
                ToolButton(
                    ChessIcons.Hint,
                    stringResource(R.string.show_a_hint),
                    onHint,
                    tag = "hint",
                    modifier = Modifier.tourTarget(tour, "hint"),
                    enabled = !state.solved && state.board.hint?.to == null,
                )
            }
            if (state.showTutorial) {
                HowToPlayButton(RULES, TUTORIAL, tour)
            }
            Column {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("game_menu").tourTarget(tour, "menu")) {
                    Icon(ChessIcons.More, contentDescription = stringResource(R.string.more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.dialogTestTags()) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.restart_this_puzzle)) },
                        enabled = !state.solved,
                        onClick = {
                            menuOpen = false
                            onRestart()
                        },
                        modifier = Modifier.testTag("restart"),
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_puzzle)) },
                        onClick = {
                            menuOpen = false
                            onNewPuzzle()
                        },
                        modifier = Modifier.testTag("new_puzzle"),
                    )
                    if (state.allowReveal && !state.solved) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.show_solution)) },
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
        HelpersHint(onSettings)
        Spacer(Modifier.height(16.dp))
        Text(
            state.status,
            style = MaterialTheme.typography.titleMedium,
            modifier =
                Modifier
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("chess_status"),
        )
        Spacer(Modifier.height(12.dp))
        ChessBoard(state.board, onSquare, Modifier.tourTarget(tour, "board").fillMaxWidth().padding(horizontal = 16.dp))
    }
    if (revealing) {
        AlertDialog(
            onDismissRequest = { revealing = false },
            modifier = Modifier.dialogTestTags(),
            title = { Text(stringResource(R.string.show_the_solution)) },
            text = { Text(stringResource(R.string.this_ends_the_puzzle_it_won_t_count)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        revealing = false
                        onRevealSolution()
                    },
                    modifier = Modifier.testTag("confirm_reveal"),
                ) { Text(stringResource(R.string.show_solution)) }
            },
            dismissButton = { TextButton(onClick = { revealing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    state.promotion?.let {
        PromotionDialog(state.board.orientation, onPromote, onCancelPromotion)
    }
    if (state.solved && state.resultSaved) {
        SolvedDialog(state, onNewPuzzle, onHome)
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
        title = stringResource(R.string.solved),
        accent = LocalChessColors.current.accent,
        dailyGroup = "CHESS",
        newLabel = state.levelLabel,
        newTag = "solved_new_puzzle",
        onNew = onNewPuzzle,
        newBest = state.newBest,
        stats =
            buildList {
                add(
                    WinStat(
                        stringResource(R.string.mistakes),
                        if (state.mistakes == 0) {
                            stringResource(R.string.none_first_try)
                        } else {
                            "${state.mistakes}"
                        },
                        "solved_mistakes",
                    ),
                )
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

@Composable
private fun PromotionDialog(
    side: Side,
    onPromote: (Char) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = modifier.dialogTestTags().testTag("promotion_dialog"),
        title = { Text(stringResource(R.string.promote_to)) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (piece in listOf('q', 'r', 'b', 'n')) {
                    val shown =
                        if (side == Side.WHITE) {
                            piece.uppercaseChar()
                        } else {
                            piece
                        }
                    Image(
                        painterResource(pieceDrawable(shown)),
                        contentDescription = pieceName(piece).substringAfter(' '),
                        modifier =
                            Modifier
                                .size(56.dp)
                                .background(LocalChessColors.current.light, RoundedCornerShape(8.dp))
                                .clickable { onPromote(piece) }
                                .padding(4.dp)
                                .testTag(promotionTag(piece)),
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}

private val RULES =
    listOf(
        "Each puzzle is a position from a real game. Your opponent has just moved: find the best reply.",
        "Tap a piece, then the square to move it to. When you find the right move, your opponent answers, until the line is done.",
        "A wrong move is taken back and counted as a mistake. Any move that gives checkmate solves the puzzle.",
    )

private val TUTORIAL =
    listOf(
        TourStep("board", "Tap one of your pieces, then the square to move it to. Find the best move each turn."),
        TourStep("hint", "Stuck? The bulb shows the piece to move, then where it goes."),
        TourStep("menu", "Restart, new puzzle, show the solution and settings live in this menu."),
    )
