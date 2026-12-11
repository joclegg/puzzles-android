package com.joclegg.puzzles.fiveletters.feature.game

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.core.ui.AlternativeNames
import com.joclegg.puzzles.core.ui.BackButton
import com.joclegg.puzzles.core.ui.HelpersHint
import com.joclegg.puzzles.core.ui.LocalAlternativeNames
import com.joclegg.puzzles.core.ui.WinDialog
import com.joclegg.puzzles.fiveletters.feature.R
import com.joclegg.puzzles.fiveletters.ui.FiveLettersIcons
import com.joclegg.puzzles.fiveletters.ui.HintButton
import com.joclegg.puzzles.fiveletters.ui.HowToPlayButton
import com.joclegg.puzzles.fiveletters.ui.Keyboard
import com.joclegg.puzzles.fiveletters.ui.LocalFiveLettersColors
import com.joclegg.puzzles.fiveletters.ui.ToolButton
import com.joclegg.puzzles.fiveletters.ui.TourStep
import com.joclegg.puzzles.fiveletters.ui.WordBoard
import com.joclegg.puzzles.fiveletters.ui.dialogTestTags
import com.joclegg.puzzles.fiveletters.ui.rememberTourState
import com.joclegg.puzzles.fiveletters.ui.tourTarget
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
    val context = LocalContext.current
    val alternativeNames = LocalAlternativeNames.current
    state?.let {
        GameScreen(
            state = it,
            onLetterClick = viewModel::onLetterClick,
            onSlotClick = viewModel::onSlotClick,
            onEnterClick = viewModel::onEnterClick,
            onDeleteClick = viewModel::onDeleteClick,
            onHint = viewModel::onHint,
            onRevealWord = viewModel::onRevealWord,
            onShare = {
                val send =
                    Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, AlternativeNames.fiveLettersText(context, it.shareText, alternativeNames))
                context.startActivity(Intent.createChooser(send, null))
            },
            onNewPractice = { scope.launch { onOpenGame(viewModel.newPractice()) } },
            onTryAgain = { scope.launch { viewModel.retry()?.let(onOpenGame) } },
            onSettings = onSettings,
            onHome = onHome,
            modifier = modifier,
        )
    }
}

@Composable
fun GameScreen(
    state: GameUiState,
    onLetterClick: (Char) -> Unit,
    onSlotClick: (Int) -> Unit,
    onEnterClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onHint: () -> Unit,
    onRevealWord: () -> Unit,
    onShare: () -> Unit,
    onNewPractice: () -> Unit,
    onTryAgain: () -> Unit,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = AlternativeNames.fiveLettersText(LocalContext.current, state.title, LocalAlternativeNames.current)
    var revealing by remember { mutableStateOf(false) }
    val tour = rememberTourState()
    var menuOpen by remember { mutableStateOf(false) }
    var resultClosed by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onHome)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("game_title"))
                if (state.hardMode) {
                    Text(stringResource(R.string.hard_mode), style = MaterialTheme.typography.labelMedium)
                }
            }
            if (state.won || state.lost) {
                ToolButton(FiveLettersIcons.Share, stringResource(R.string.share_your_result), onShare, tag = "share")
            }
            if (state.showHints) {
                HintButton(onHint, enabled = !state.won && !state.lost, modifier = Modifier.tourTarget(tour, "hint"))
            }
            if (state.showTutorial) {
                HowToPlayButton(RULES, TUTORIAL, tour)
            }
            Column {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("game_menu").tourTarget(tour, "menu")) {
                    Icon(FiveLettersIcons.More, contentDescription = stringResource(R.string.more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.dialogTestTags()) {
                    if (state.allowReveal && !state.won && !state.lost) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.show_the_word)) },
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
        Spacer(Modifier.height(12.dp))
        WordBoard(
            state.board,
            Modifier.tourTarget(tour, "board").weight(1f, fill = false).padding(horizontal = 12.dp),
            onSlotClick = onSlotClick,
        )
        Text(
            (state.message ?: state.hint).orEmpty(),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(vertical = 8.dp).testTag("message"),
        )
        Keyboard(
            letterMarks = state.board.letterMarks,
            onLetterClick = onLetterClick,
            onEnterClick = onEnterClick,
            onDeleteClick = onDeleteClick,
            selectedLetter = state.board.selectedLetter,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 12.dp).tourTarget(tour, "keyboard"),
        )
    }
    if (revealing) {
        AlertDialog(
            onDismissRequest = { revealing = false },
            modifier = Modifier.dialogTestTags(),
            title = { Text(stringResource(R.string.show_the_word_2)) },
            text = { Text(stringResource(R.string.this_ends_the_game_and_counts_as_a)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        revealing = false
                        onRevealWord()
                    },
                    modifier = Modifier.testTag("confirm_reveal"),
                ) { Text(stringResource(R.string.show_the_word)) }
            },
            dismissButton = { TextButton(onClick = { revealing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if ((state.won || state.lost) && !resultClosed) {
        ResultDialog(state, onShare, onNewPractice, onTryAgain, onClose = { resultClosed = true })
    }
}

@Composable
private fun ResultDialog(
    state: GameUiState,
    onShare: () -> Unit,
    onNewPractice: () -> Unit,
    onTryAgain: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var wordShown by remember { mutableStateOf(false) }
    val hidden = state.canRetry && !wordShown
    WinDialog(
        title =
            if (state.won) {
                "Got it in ${state.guessCount}!"
            } else if (hidden) {
                stringResource(R.string.out_of_guesses)
            } else {
                "The word was ${state.answer}"
            },
        accent = LocalFiveLettersColors.current.accent,
        dailyGroup = "FIVE_LETTERS",
        newLabel = stringResource(R.string.word),
        newTag = "result_new_practice",
        onNew =
            if (state.isDaily) {
                null
            } else {
                onNewPractice
            },
        newBest = false,
        stats = emptyList(),
        modifier = modifier.dialogTestTags().testTag("result_dialog"),
        message =
            if (hidden) {
                stringResource(R.string.try_again_with_one_more_guess)
            } else if (state.isDaily && !state.won) {
                stringResource(R.string.try_the_word_again_or_share)
            } else if (state.isDaily) {
                stringResource(R.string.a_new_word_comes_tomorrow_share_your)
            } else {
                stringResource(R.string.play_another_practice_word_or_share)
            },
        titleTag = "result_title",
        lost = !state.won,
        onDismissRequest = onClose,
    ) {
        if (state.canRetry) {
            TextButton(onClick = onTryAgain, modifier = Modifier.testTag("result_try_again")) { Text(stringResource(R.string.try_again)) }
        }
        if (hidden) {
            TextButton(onClick = { wordShown = true }, modifier = Modifier.testTag("result_show_word")) {
                Text(stringResource(R.string.show_the_word))
            }
        }
        TextButton(onClick = onShare, modifier = Modifier.testTag("result_share")) { Text(stringResource(R.string.share)) }
    }
}

private val RULES =
    listOf(
        "Guess the five-letter word in six tries. After each guess the tiles change colour:",
        "Green: right letter, right place.",
        "Yellow: in the word, wrong place.",
        "Grey: not in the word.",
    )

private val TUTORIAL =
    listOf(
        TourStep(
            "board",
            "Guess the word in six tries. Green is the right letter in the right place, yellow is in the word but elsewhere, grey is not in it.",
        ),
        TourStep(
            "keyboard",
            "Type with these keys, then press Enter. Delete is on the left. Tap a square in your row to choose where the next letter goes, or tap a letter to remove it.",
        ),
        TourStep("hint", "Stuck? The bulb tells you one letter and where it goes."),
        TourStep("menu", "Show the word and settings live in this menu."),
    )
