package com.joclegg.puzzles.crossword.feature.home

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
import com.joclegg.puzzles.crossword.core.data.SavedGame
import com.joclegg.puzzles.crossword.engine.HEX_SIZES
import com.joclegg.puzzles.crossword.engine.SIZES
import com.joclegg.puzzles.crossword.engine.SQUARE_SIZES
import com.joclegg.puzzles.crossword.feature.R
import com.joclegg.puzzles.crossword.ui.CrosswordGameIcon
import com.joclegg.puzzles.crossword.ui.CrosswordIcons
import com.joclegg.puzzles.crossword.ui.LocalCrosswordColors
import com.joclegg.puzzles.crossword.ui.modeSizeLabel
import com.joclegg.puzzles.crossword.ui.sizeLabel
import com.joclegg.puzzles.crossword.ui.title

private const val HEX_MODE = "Hex"

private val homeOptions =
    HomeOptions<Int, SavedGame>(
        options = SIZES,
        label = ::sizeLabel,
        modes =
            listOf(
                HomeMode("Classic", SQUARE_SIZES, ::modeSizeLabel, dailyColumns = 3),
                HomeMode(HEX_MODE, HEX_SIZES, ::modeSizeLabel),
            ),
        dailyTag = { "daily_$it" },
        newTag = { "size_$it" },
        gameId = { it.id },
        gameTitle = { it.ref.title() },
        gameElapsedMs = { it.elapsedMs },
        gameOption = { it.ref.size },
        dailyColumns = SIZES.size,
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
        onStart = { size -> launchGame { viewModel.start(size) } },
        onDaily = { size -> launchGame { viewModel.openDaily(size) } },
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
    onStart: (Int) -> Unit,
    onDaily: (Int) -> Unit,
    onStats: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalCrosswordColors.current.accent
    var mode by rememberSaveable { mutableIntStateOf(0) }
    GameHomeScaffold(
        title = homeTitle(stringResource(R.string.crossword), hex = homeOptions.modes[mode].name == HEX_MODE),
        calendarGame = "CROSSWORD",
        tagline = stringResource(R.string.quick_british_crosswords),
        accent = accent,
        settingsIcon = CrosswordIcons.Settings,
        onStats = onStats,
        onHistory = onHistory,
        onSettings = onSettings,
        onBack = onBack,
        gameIcon = { CrosswordGameIcon() },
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
