package com.joclegg.puzzles.sudoku.feature.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.core.ui.ContinueCard
import com.joclegg.puzzles.core.ui.DailyTile
import com.joclegg.puzzles.core.ui.LevelMeter
import com.joclegg.puzzles.core.ui.MenuIcons
import com.joclegg.puzzles.core.ui.MenuSection
import com.joclegg.puzzles.core.ui.MenuTile
import com.joclegg.puzzles.core.ui.TileGrid
import com.joclegg.puzzles.core.ui.formatDuration
import com.joclegg.puzzles.core.ui.gameName
import com.joclegg.puzzles.core.ui.home.GameHomeScaffold
import com.joclegg.puzzles.core.ui.rememberDailyShare
import com.joclegg.puzzles.core.ui.todayLabel
import com.joclegg.puzzles.sudoku.core.data.GameMode
import com.joclegg.puzzles.sudoku.core.data.SavedGame
import com.joclegg.puzzles.sudoku.core.data.levels
import com.joclegg.puzzles.sudoku.engine.Difficulty
import com.joclegg.puzzles.sudoku.feature.R
import com.joclegg.puzzles.sudoku.ui.LocalSudokuColors
import com.joclegg.puzzles.sudoku.ui.SudokuGameIcon
import com.joclegg.puzzles.sudoku.ui.SudokuIcons
import com.joclegg.puzzles.sudoku.ui.dialogTestTags
import com.joclegg.puzzles.sudoku.ui.gameTitle
import com.joclegg.puzzles.sudoku.ui.label
import kotlinx.coroutines.launch

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenGame: (Long) -> Unit,
    onEnterPuzzle: (GameMode) -> Unit,
    onStats: () -> Unit,
    onHistory: () -> Unit,
    onSettings: (GameMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialMode: GameMode = GameMode.CLASSIC,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var starting by remember { mutableStateOf(false) }

    fun launchGame(start: suspend () -> Long) {
        if (starting) {
            return
        }
        starting = true
        scope.launch {
            try {
                onOpenGame(start())
            } finally {
                starting = false
            }
        }
    }
    HomeScreen(
        state = state,
        initialMode = initialMode,
        onResume = onOpenGame,
        onStart = { mode, level -> launchGame { viewModel.start(mode, level) } },
        onDaily = { mode, level -> launchGame { viewModel.startDaily(mode, level) } },
        onEnterPuzzle = onEnterPuzzle,
        onStats = onStats,
        onHistory = onHistory,
        onSettings = onSettings,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onResume: (Long) -> Unit,
    onStart: (GameMode, Difficulty) -> Unit,
    onDaily: (GameMode, Difficulty) -> Unit,
    onEnterPuzzle: (GameMode) -> Unit,
    onStats: () -> Unit,
    onHistory: () -> Unit,
    onSettings: (GameMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialMode: GameMode = GameMode.CLASSIC,
) {
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var resumeChoice by remember { mutableStateOf<Pair<Difficulty, SavedGame>?>(null) }
    val accent = LocalSudokuColors.current.accent
    GameHomeScaffold(
        title = gameName(stringResource(R.string.sudoku)),
        calendarGame = "SUDOKU",
        tagline = stringResource(R.string.classic_and_killer_from_6x6_to_evil),
        accent = accent,
        settingsIcon = SudokuIcons.Settings,
        onStats = onStats,
        onHistory = onHistory,
        onSettings = { onSettings(mode) },
        onBack = onBack,
        gameIcon = { SudokuGameIcon() },
        modifier = modifier,
        statsLabel = stringResource(R.string.best_times),
    ) {
        state.inProgress.firstOrNull()?.let { latest ->
            ContinueCard(
                detail = "${continueTitle(latest)} · ${formatDuration(latest.elapsedMs)}",
                accent = accent,
                onClick = { onResume(latest.id) },
                modifier = Modifier.testTag("continue"),
            )
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            GameMode.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = mode == option,
                    onClick = { mode = option },
                    shape = SegmentedButtonDefaults.itemShape(index, GameMode.entries.size),
                    modifier = Modifier.testTag("mode_${option.name.lowercase()}"),
                ) {
                    Text(
                        if (option == GameMode.CLASSIC) {
                            stringResource(R.string.classic)
                        } else {
                            stringResource(R.string.killer)
                        },
                    )
                }
            }
        }
        val share = rememberDailyShare()
        MenuSection(stringResource(R.string.today), aside = todayLabel()) {
            TileGrid(count = mode.levels.size, columns = 3) { index, tileModifier ->
                val level = mode.levels[index]
                DailyTile(
                    label = level.label(),
                    done = state.dailyDone(mode, level),
                    accent = accent,
                    onClick = { onDaily(mode, level) },
                    modifier = tileModifier.testTag("daily_${level.name.lowercase()}"),
                    onShare = share?.invoke("${mode.name.lowercase()}_${level.name.lowercase()}"),
                )
            }
        }
        MenuSection(stringResource(R.string.new_game)) {
            TileGrid(count = mode.levels.size, columns = 2) { index, tileModifier ->
                val level = mode.levels[index]
                val saved = state.savedFor(mode, level)
                MenuTile(
                    label = level.label(),
                    accent = accent,
                    onClick = {
                        if (saved != null) {
                            resumeChoice = level to saved
                        } else {
                            onStart(mode, level)
                        }
                    },
                    modifier = tileModifier.testTag("level_${level.name.lowercase()}"),
                    detail = saved?.let { "In progress · ${formatDuration(it.elapsedMs)}" },
                    active = saved != null,
                    meter = { LevelMeter(rank = index, count = mode.levels.size, accent = accent) },
                )
            }
            MenuTile(
                label = stringResource(R.string.enter_puzzle),
                accent = accent,
                onClick = { onEnterPuzzle(mode) },
                modifier = Modifier.fillMaxWidth().testTag("enter_puzzle"),
                icon = MenuIcons.Pencil,
            )
        }
    }
    resumeChoice?.let { (level, saved) ->
        AlertDialog(
            onDismissRequest = { resumeChoice = null },
            modifier = Modifier.dialogTestTags().testTag("resume_dialog"),
            title = {
                Text(
                    "${if (mode == GameMode.KILLER) {
                        stringResource(
                            R.string.killer,
                        )
                    } else {
                        stringResource(R.string.classic)
                    }} · ${level.label()}",
                )
            },
            text = { Text("You have a game in progress (${formatDuration(saved.elapsedMs)}).") },
            confirmButton = {
                TextButton(
                    onClick = {
                        resumeChoice = null
                        onResume(saved.id)
                    },
                    modifier = Modifier.testTag("resume_game"),
                ) { Text(stringResource(R.string.resume)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        resumeChoice = null
                        onStart(mode, level)
                    },
                    modifier = Modifier.testTag("new_game"),
                ) { Text(stringResource(R.string.new_game)) }
            },
        )
    }
}

private fun continueTitle(game: SavedGame): String =
    gameTitle(
        killer = game.ref.mode == GameMode.KILLER,
        custom = game.ref.custom,
        difficulty = game.ref.difficulty,
        answerKnown = game.ref.puzzle.solution != null,
    )
