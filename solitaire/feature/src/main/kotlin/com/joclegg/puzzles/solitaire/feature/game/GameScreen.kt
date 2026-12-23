package com.joclegg.puzzles.solitaire.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.core.ui.BoardText
import com.joclegg.puzzles.core.ui.GameTopBar
import com.joclegg.puzzles.core.ui.WinDialog
import com.joclegg.puzzles.core.ui.WinStat
import com.joclegg.puzzles.core.ui.formatDuration
import com.joclegg.puzzles.solitaire.engine.Pile
import com.joclegg.puzzles.solitaire.feature.R
import com.joclegg.puzzles.solitaire.ui.HintButton
import com.joclegg.puzzles.solitaire.ui.HowToPlayButton
import com.joclegg.puzzles.solitaire.ui.LocalSolitaireColors
import com.joclegg.puzzles.solitaire.ui.SolitaireIcons
import com.joclegg.puzzles.solitaire.ui.SolitaireTable
import com.joclegg.puzzles.solitaire.ui.ToolButton
import com.joclegg.puzzles.solitaire.ui.TourStep
import com.joclegg.puzzles.solitaire.ui.dialogTestTags
import com.joclegg.puzzles.solitaire.ui.rememberTourState
import com.joclegg.puzzles.solitaire.ui.tourTarget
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
            onStockClick = viewModel::onStockClick,
            onCardClick = viewModel::onCardClick,
            onEmptyPileClick = viewModel::onEmptyPileClick,
            onCardDrop = viewModel::onCardDrop,
            onUndoToWinnable = viewModel::onUndoToWinnable,
            onDismissUnwinnable = viewModel::onDismissUnwinnable,
            onGiveUp = {
                scope.launch {
                    viewModel.giveUp()
                    onHome()
                }
            },
            onUndo = viewModel::onUndo,
            onFinish = viewModel::onFinish,
            onHint = viewModel::onHint,
            onRestart = viewModel::onRestart,
            onNewDeal = { scope.launch { onOpenGame(viewModel.newDeal()) } },
            onSettings = onSettings,
            onHome = onHome,
            modifier = modifier,
        )
    }
}

@Composable
fun GameScreen(
    state: GameUiState,
    onStockClick: () -> Unit,
    onCardClick: (Pile, Int) -> Unit,
    onEmptyPileClick: (Pile) -> Unit,
    onCardDrop: (Pile, Int, Pile) -> Unit,
    onUndoToWinnable: () -> Unit,
    onDismissUnwinnable: () -> Unit,
    onGiveUp: () -> Unit,
    onUndo: () -> Unit,
    onFinish: () -> Unit,
    onHint: () -> Unit,
    onRestart: () -> Unit,
    onNewDeal: () -> Unit,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val tour = rememberTourState()
    Column(modifier.fillMaxSize()) {
        GameTopBar(
            title = state.title,
            onBack = onHome,
            status = {
                Row {
                    if (state.showTimer) {
                        Text(formatDuration(state.elapsedMs), modifier = Modifier.testTag("timer"))
                        Text("  ")
                    }
                    if (state.showMoveCount) {
                        Text("Moves ${state.moveCount}", modifier = Modifier.testTag("move_count"))
                    }
                }
            },
        ) {
            ToolButton(SolitaireIcons.Undo, stringResource(R.string.undo_the_last_move), onUndo, tag = "undo", enabled = state.canUndo)
            if (state.showHints) {
                HintButton(onHint, enabled = !state.won, modifier = Modifier.tourTarget(tour, "hint"))
            }
            if (state.showTutorial) {
                HowToPlayButton(rules(state.oneTapMove), TUTORIAL, tour)
            }
            Column {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("game_menu").tourTarget(tour, "menu")) {
                    Icon(SolitaireIcons.More, contentDescription = stringResource(R.string.more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.dialogTestTags()) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.restart_this_deal)) },
                        enabled = !state.won,
                        onClick = {
                            menuOpen = false
                            onRestart()
                        },
                        modifier = Modifier.testTag("restart"),
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_deal)) },
                        onClick = {
                            menuOpen = false
                            onNewDeal()
                        },
                        modifier = Modifier.testTag("new_deal"),
                    )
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
        BoardText {
            SolitaireTable(
                table = state.table,
                onStockClick = onStockClick,
                onCardClick = onCardClick,
                onEmptyPileClick = onEmptyPileClick,
                modifier = Modifier.tourTarget(tour, "table").weight(1f),
                onCardDrop = onCardDrop,
                celebrate = state.finishing,
            )
        }
        state.hintMessage?.let {
            Text(
                it,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).testTag("hint_message"),
            )
        }
        if (state.canFinish) {
            Button(
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("finish"),
            ) {
                Text(stringResource(R.string.finish))
            }
        }
    }
    if (state.unwinnable) {
        AlertDialog(
            onDismissRequest = onDismissUnwinnable,
            modifier = Modifier.dialogTestTags().testTag("unwinnable_dialog"),
            title = { Text(stringResource(R.string.this_deal_can_t_be_won_now)) },
            text = {
                Text(unwinnableText(state), modifier = Modifier.verticalScroll(rememberScrollState()))
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(
                        onClick = onUndoToWinnable,
                        enabled = !state.findingLostMove,
                        modifier = Modifier.testTag("undo_to_winnable"),
                    ) {
                        Text(undoToWinnableLabel(state))
                    }
                    FlowRow(horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = onGiveUp,
                            modifier = Modifier.testTag("unwinnable_leave"),
                        ) { Text(stringResource(R.string.leave_as_lost)) }
                        TextButton(
                            onClick = onDismissUnwinnable,
                            modifier = Modifier.testTag("keep_playing"),
                        ) { Text(stringResource(R.string.keep_playing)) }
                        TextButton(
                            onClick = onNewDeal,
                            modifier = Modifier.testTag("unwinnable_new_deal"),
                        ) { Text(stringResource(R.string.new_deal)) }
                    }
                }
            },
        )
    }
    if (state.won && state.resultSaved) {
        WonDialog(state, onNewDeal, onHome)
    }
}

@Composable
private fun WonDialog(
    state: GameUiState,
    onNewDeal: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WinDialog(
        dailyDate = state.dailyDate,
        title = stringResource(R.string.you_won),
        accent = LocalSolitaireColors.current.accent,
        dailyGroup = "SOLITAIRE",
        newLabel = stringResource(R.string.deal),
        newTag = "won_new_deal",
        onNew = onNewDeal,
        newBest = state.newBest,
        stats =
            buildList {
                add(WinStat(stringResource(R.string.time), formatDuration(state.elapsedMs), "won_time"))
                add(WinStat(stringResource(R.string.moves), "${state.moveCount}"))
            },
        modifier = modifier.dialogTestTags().testTag("won_dialog"),
    ) {
        TextButton(onClick = onHome, modifier = Modifier.testTag("won_home")) { Text(stringResource(R.string.home)) }
    }
}

private fun rules(oneTapMove: Boolean): List<String> =
    listOf(
        "Move every card up to the four foundations, Ace to King.",
        "In the columns, build down in alternating colours. Any face-up run can move together.",
        "Only a King can fill an empty column.",
        if (oneTapMove) {
            "Tap a card to send it to the best place, or drag it."
        } else {
            "Tap a card, then where it should go, or drag it."
        },
    )

private val TUTORIAL =
    listOf(
        TourStep(
            "table",
            "Tap the stock to turn cards over. Build the columns down in alternating colours, and the foundations up from Ace to King.",
        ),
        TourStep("hint", "Stuck? The bulb suggests a move."),
        TourStep("menu", "Restart, deal again and settings live in this menu."),
    )

private fun unwinnableText(state: GameUiState): String {
    val checked =
        "You've been through the whole stock with nothing new to play, so the solver checked every line from here: none of them wins."
    return if (state.findingLostMove || state.lastWinnableMove == 0) {
        checked
    } else {
        "$checked\n\nIt could still be won up to move ${state.lastWinnableMove}. " +
            "Move ${state.lastWinnableMove + 1} is where it slipped away."
    }
}

private fun undoToWinnableLabel(state: GameUiState): String =
    when {
        state.findingLostMove -> "Finding where it went wrong…"
        state.lastWinnableMove == 0 -> "Start the deal again"
        else -> "Undo ${state.moveCount - state.lastWinnableMove} moves"
    }
