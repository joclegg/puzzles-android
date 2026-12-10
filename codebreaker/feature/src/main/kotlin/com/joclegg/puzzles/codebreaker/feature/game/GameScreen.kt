package com.joclegg.puzzles.codebreaker.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.codebreaker.engine.MAX_GUESSES
import com.joclegg.puzzles.codebreaker.feature.R
import com.joclegg.puzzles.codebreaker.ui.CodeBreakerBoard
import com.joclegg.puzzles.codebreaker.ui.CodeBreakerIcons
import com.joclegg.puzzles.codebreaker.ui.HowToPlayButton
import com.joclegg.puzzles.codebreaker.ui.LocalCodeBreakerColors
import com.joclegg.puzzles.codebreaker.ui.Palette
import com.joclegg.puzzles.codebreaker.ui.Peg
import com.joclegg.puzzles.codebreaker.ui.ToolButton
import com.joclegg.puzzles.codebreaker.ui.TourStep
import com.joclegg.puzzles.codebreaker.ui.dialogTestTags
import com.joclegg.puzzles.codebreaker.ui.rememberTourState
import com.joclegg.puzzles.codebreaker.ui.tourTarget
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
            onColourClick = viewModel::onColourClick,
            onSlotClick = viewModel::onSlotClick,
            onCheck = viewModel::onCheck,
            onHint = viewModel::onHint,
            onRestart = viewModel::onRestart,
            onRevealSolution = viewModel::onRevealSolution,
            onNewPuzzle = { scope.launch { onOpenGame(viewModel.newPuzzle()) } },
            onTryAgain = { scope.launch { viewModel.retryDaily()?.let(onOpenGame) } },
            onSettings = onSettings,
            onHome = onHome,
            modifier = modifier,
        )
    }
}

@Composable
fun GameScreen(
    state: GameUiState,
    onColourClick: (Int) -> Unit,
    onSlotClick: (Int) -> Unit,
    onCheck: () -> Unit,
    onHint: () -> Unit,
    onRestart: () -> Unit,
    onRevealSolution: () -> Unit,
    onNewPuzzle: () -> Unit,
    onTryAgain: () -> Unit,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var revealing by remember { mutableStateOf(false) }
    val tour = rememberTourState()
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onHome)
            Column(Modifier.weight(1f)) {
                Text(state.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("game_title"))
                if (state.showTimer) {
                    Text(formatDuration(state.elapsedMs), modifier = Modifier.testTag("timer"))
                }
            }
            if (state.showHints) {
                ToolButton(
                    CodeBreakerIcons.Hint,
                    stringResource(R.string.show_a_hint),
                    onHint,
                    tag = "hint",
                    enabled = !state.over,
                )
            }
            if (state.showTutorial) {
                HowToPlayButton(rules(state.pegs, state.repeats), tutorial(), tour)
            }
            Column {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("game_menu").tourTarget(tour, "menu")) {
                    Icon(CodeBreakerIcons.More, contentDescription = stringResource(R.string.more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.dialogTestTags()) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.restart_this_code)) },
                        enabled = !state.over,
                        onClick = {
                            menuOpen = false
                            onRestart()
                        },
                        modifier = Modifier.testTag("restart"),
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.new_code)) },
                        onClick = {
                            menuOpen = false
                            onNewPuzzle()
                        },
                        modifier = Modifier.testTag("new_puzzle"),
                    )
                    if (state.allowReveal && !state.over) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.show_the_code)) },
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
        Spacer(Modifier.height(8.dp))
        Text(
            if (state.over) {
                state.levelLabel
            } else {
                state.guessesLeft
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("guesses_left"),
        )
        Spacer(Modifier.height(8.dp))
        CodeBreakerBoard(state.board, state.showNumbers, onSlotClick, Modifier.tourTarget(tour, "board"))
        Spacer(Modifier.height(16.dp))
        if (!state.over) {
            Palette(
                state.colours,
                state.showNumbers,
                state.canPlace,
                onColourClick,
                Modifier.padding(horizontal = 16.dp).tourTarget(tour, "palette"),
                selectedColour = state.selectedColour,
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onCheck, enabled = state.canCheck, modifier = Modifier.testTag("check")) {
                Text(stringResource(R.string.check))
            }
        }
        if (state.lost || state.revealed) {
            Answer(state, onNewPuzzle, onTryAgain.takeIf { state.canRetry }, onHome)
        }
        Spacer(Modifier.height(24.dp))
    }
    if (revealing) {
        AlertDialog(
            onDismissRequest = { revealing = false },
            modifier = Modifier.dialogTestTags(),
            title = { Text(stringResource(R.string.show_the_code_question)) },
            text = { Text(stringResource(R.string.this_ends_the_game_it_won_t_count)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        revealing = false
                        onRevealSolution()
                    },
                    modifier = Modifier.testTag("confirm_reveal"),
                ) { Text(stringResource(R.string.show_the_code)) }
            },
            dismissButton = { TextButton(onClick = { revealing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (state.solved && state.resultSaved) {
        SolvedDialog(state, onNewPuzzle, onHome)
    }
}

@Composable
private fun Answer(
    state: GameUiState,
    onNewPuzzle: () -> Unit,
    onTryAgain: (() -> Unit)?,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var codeShown by remember { mutableStateOf(false) }
    val hidden = state.canRetry && !codeShown
    OutlinedCard(modifier.padding(16.dp).testTag("answer")) {
        Column(
            Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (state.lost) {
                    stringResource(R.string.out_of_guesses)
                } else {
                    stringResource(R.string.the_code)
                },
                style = MaterialTheme.typography.titleMedium,
            )
            if (hidden) {
                TextButton(onClick = { codeShown = true }, modifier = Modifier.testTag("answer_show_code")) {
                    Text(stringResource(R.string.show_the_code))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.code.forEach { Peg(it, state.showNumbers) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                onTryAgain?.let {
                    Button(onClick = it, modifier = Modifier.testTag("answer_try_again")) { Text(stringResource(R.string.try_again)) }
                }
                Button(onClick = onNewPuzzle, modifier = Modifier.testTag("answer_new_code")) { Text(stringResource(R.string.new_code)) }
                TextButton(onClick = onHome, modifier = Modifier.testTag("answer_home")) { Text(stringResource(R.string.home)) }
            }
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
        title = stringResource(R.string.cracked_it),
        accent = LocalCodeBreakerColors.current.accent,
        dailyGroup = "CODE_BREAKER",
        newLabel = state.levelLabel,
        newTag = "solved_new_puzzle",
        onNew = onNewPuzzle,
        newBest = state.newBest,
        stats =
            buildList {
                add(WinStat(stringResource(R.string.guesses), "${state.guesses}", "solved_guesses"))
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

private fun rules(
    pegs: Int,
    repeats: Boolean,
): List<String> =
    listOf(
        "Find the hidden code of $pegs coloured pegs in $MAX_GUESSES guesses.",
        "After each guess, a solid dot means a peg is the right colour in the right place. " +
            "A hollow dot means a colour is in the code, but somewhere else.",
        if (repeats) {
            "A colour can appear more than once in the code."
        } else {
            "Every colour in the code is different."
        },
    )

@Composable
private fun tutorial(): List<TourStep> =
    listOf(
        TourStep("palette", stringResource(R.string.choose_a_peg_slot)),
        TourStep(
            "board",
            "After each guess, a solid dot means a peg is the right colour in the right place, " +
                "and a hollow dot means a right colour in the wrong place.",
        ),
        TourStep("menu", "Restart, a new code and settings live in this menu."),
    )
