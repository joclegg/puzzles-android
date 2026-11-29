package com.joclegg.puzzles.codebreaker

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.joclegg.puzzles.AccentColors
import com.joclegg.puzzles.SettingsHub
import com.joclegg.puzzles.SettingsTab
import com.joclegg.puzzles.codebreaker.feature.game.GameRoute
import com.joclegg.puzzles.codebreaker.feature.game.GameViewModel
import com.joclegg.puzzles.codebreaker.feature.home.HomeRoute
import com.joclegg.puzzles.codebreaker.feature.home.HomeViewModel
import com.joclegg.puzzles.codebreaker.feature.settings.SettingsRoute
import com.joclegg.puzzles.codebreaker.feature.settings.SettingsViewModel
import com.joclegg.puzzles.codebreaker.ui.CodeBreakerTheme
import com.joclegg.puzzles.codebreaker.ui.LocalCodeBreakerColors
import com.joclegg.puzzles.core.ui.stats.HistoryRoute
import com.joclegg.puzzles.core.ui.stats.StatsRoute
import com.joclegg.puzzles.core.ui.stats.StatsViewModel

object CodeBreakerRoutes {
    const val HOME = "code_breaker/home"
    private const val GAME = "code_breaker/game/{id}"
    private const val STATS = "code_breaker/stats"
    private const val HISTORY = "code_breaker/history"

    fun NavGraphBuilder.codeBreakerGraph(
        container: CodeBreakerDefinition,
        navController: NavHostController,
        darkTheme: Boolean,
    ) {
        screen(HOME, darkTheme) {
            HomeRoute(
                viewModel = viewModel { HomeViewModel(container.games, container.newSeed, container.today) },
                onOpenGame = { navController.openCodeBreakerGame(it) },
                onStats = { navController.navigate(STATS) },
                onHistory = { navController.navigate(HISTORY) },
                onSettings = { navController.navigate(SettingsHub.route(SettingsTab.CODE_BREAKER)) },
                onBack = navController::popBackStack,
            )
        }
        screen(GAME, darkTheme, listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments!!.getLong("id")
            GameRoute(
                viewModel =
                    viewModel(key = "code_breaker_game_$id") {
                        GameViewModel(id, container.games, container.settings, SystemClock::elapsedRealtime, container.newSeed)
                    },
                onOpenGame = { navController.openCodeBreakerGame(it) },
                onSettings = { navController.navigate(SettingsHub.route(SettingsTab.CODE_BREAKER)) },
                onHome = { navController.popBackStack(HOME, inclusive = false) },
            )
        }
        screen(STATS, darkTheme) {
            StatsRoute(
                viewModel {
                    StatsViewModel(codeBreakerStatsSource(container.games))
                },
                onBack = navController::popBackStack,
                shareGroup = "CODE_BREAKER",
                footnote = CODE_BREAKER_STATS_FOOTNOTE,
            ) { CodeBreakerStatsTable(it) }
        }
        screen(HISTORY, darkTheme) {
            HistoryRoute(
                viewModel = viewModel { StatsViewModel(codeBreakerStatsSource(container.games)) },
                accent = LocalCodeBreakerColors.current.accent,
                filters = codeBreakerHistoryFilters,
                onOpenGame = { navController.openCodeBreakerGame(it) },
                onBack = navController::popBackStack,
            )
        }
    }

    @Composable
    fun SettingsTabContent(
        container: CodeBreakerDefinition,
        darkTheme: Boolean,
    ) {
        CodeBreakerTheme(darkTheme) {
            AccentColors(LocalCodeBreakerColors.current.accent) {
                SettingsRoute(viewModel { SettingsViewModel(container.settings) }, onBack = null)
            }
        }
    }

    fun NavHostController.openCodeBreakerGame(id: Long) {
        navigate("code_breaker/game/$id") {
            popUpTo(HOME)
            launchSingleTop = true
        }
    }

    private fun NavGraphBuilder.screen(
        route: String,
        darkTheme: Boolean,
        arguments: List<NamedNavArgument> = emptyList(),
        content: @Composable (NavBackStackEntry) -> Unit,
    ) {
        composable(route, arguments = arguments) { entry -> CodeBreakerTheme(darkTheme) { content(entry) } }
    }
}
