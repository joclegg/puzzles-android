package com.joclegg.puzzles.codebreaker.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.codebreaker.core.data.SavedGame
import com.joclegg.puzzles.codebreaker.engine.Level
import com.joclegg.puzzles.codebreaker.feature.R
import com.joclegg.puzzles.codebreaker.ui.CodeBreakerGameIcon
import com.joclegg.puzzles.codebreaker.ui.CodeBreakerIcons
import com.joclegg.puzzles.codebreaker.ui.LocalCodeBreakerColors
import com.joclegg.puzzles.codebreaker.ui.label
import com.joclegg.puzzles.codebreaker.ui.title
import com.joclegg.puzzles.core.ui.gameName
import com.joclegg.puzzles.core.ui.home.GameHomeScaffold
import com.joclegg.puzzles.core.ui.home.HomeOptions
import com.joclegg.puzzles.core.ui.home.StandardHomeSections
import com.joclegg.puzzles.core.ui.home.rememberGameLauncher

private val homeOptions =
    HomeOptions<Level, SavedGame>(
        options = Level.entries,
        label = { it.label() },
        dailyTag = { "daily_${it.id}" },
        newTag = { "level_${it.id}" },
        gameId = { it.id },
        gameTitle = { it.ref.title() },
        gameElapsedMs = { it.elapsedMs },
        gameOption = { it.ref.level },
        dailyColumns = 3,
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
    val accent = LocalCodeBreakerColors.current.accent
    GameHomeScaffold(
        title = gameName(stringResource(R.string.code_breaker)),
        calendarGame = "CODE_BREAKER",
        tagline = stringResource(R.string.crack_the_hidden_colour_code),
        accent = accent,
        settingsIcon = CodeBreakerIcons.Settings,
        onStats = onStats,
        onHistory = onHistory,
        onSettings = onSettings,
        onBack = onBack,
        gameIcon = { CodeBreakerGameIcon() },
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
        )
    }
}
