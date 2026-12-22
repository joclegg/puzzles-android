package com.joclegg.puzzles.mines.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.core.ui.home.GameHomeScaffold
import com.joclegg.puzzles.core.ui.home.HomeMode
import com.joclegg.puzzles.core.ui.home.HomeOptions
import com.joclegg.puzzles.core.ui.home.StandardHomeSections
import com.joclegg.puzzles.core.ui.home.rememberGameLauncher
import com.joclegg.puzzles.core.ui.homeTitle
import com.joclegg.puzzles.core.ui.minesText
import com.joclegg.puzzles.mines.core.data.SavedGame
import com.joclegg.puzzles.mines.engine.Level
import com.joclegg.puzzles.mines.feature.R
import com.joclegg.puzzles.mines.ui.LocalMinesColors
import com.joclegg.puzzles.mines.ui.MinesGameIcon
import com.joclegg.puzzles.mines.ui.MinesIcons
import com.joclegg.puzzles.mines.ui.label
import com.joclegg.puzzles.mines.ui.modeLabel
import com.joclegg.puzzles.mines.ui.title

private const val HEX_MODE = "Hex"

private val homeOptions =
    HomeOptions<Level, SavedGame>(
        options = Level.BY_DIFFICULTY,
        label = { it.label() },
        dailyTag = { "daily_${it.id}" },
        newTag = { "level_${it.id}" },
        gameId = { it.id },
        gameTitle = { it.ref.title() },
        gameElapsedMs = { it.elapsedMs },
        gameOption = { it.ref.level },
        dailyColumns = 3,
        modes =
            listOf(
                HomeMode("Classic", Level.SQUARE, { it.modeLabel() }),
                HomeMode(HEX_MODE, Level.HEX_LEVELS, { it.modeLabel() }),
            ),
    )

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenGame: (Long) -> Unit,
    onStats: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launchGame = rememberGameLauncher(onOpenGame)
    HomeScreen(
        state = state,
        onResume = onOpenGame,
        onStart = { level -> launchGame { viewModel.start(level) } },
        onDaily = { level -> launchGame { viewModel.openDaily(level) } },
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
    onStart: (Level) -> Unit,
    onDaily: (Level) -> Unit,
    onStats: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalMinesColors.current.accent
    var mode by rememberSaveable { mutableIntStateOf(0) }
    GameHomeScaffold(
        title = homeTitle(stringResource(R.string.mines), hex = homeOptions.modes[mode].name == HEX_MODE),
        calendarGame = "MINES",
        tagline = minesText(stringResource(R.string.clear_the_board_no_guessing)),
        accent = accent,
        settingsIcon = MinesIcons.Settings,
        onStats = onStats,
        onHistory = onHistory,
        onSettings = onSettings,
        onBack = onBack,
        gameIcon = { MinesGameIcon() },
        modifier = modifier,
    ) {
        StandardHomeSections(
            config = homeOptions,
            latest = state.inProgress.firstOrNull(),
            dailySolved = state.dailySolved,
            savedFor = state::savedFor,
            accent = accent,
            onResume = onResume,
            onStart = onStart,
            onDaily = onDaily,
            selectedMode = mode,
            onModeChange = { mode = it },
        )
    }
}
