package com.joclegg.puzzles.mines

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
import com.joclegg.puzzles.core.ui.stats.HistoryRoute
import com.joclegg.puzzles.core.ui.stats.StatsRoute
import com.joclegg.puzzles.core.ui.stats.StatsViewModel
import com.joclegg.puzzles.mines.feature.game.GameRoute
import com.joclegg.puzzles.mines.feature.game.GameViewModel
import com.joclegg.puzzles.mines.feature.home.HomeRoute
import com.joclegg.puzzles.mines.feature.home.HomeViewModel
import com.joclegg.puzzles.mines.feature.settings.SettingsRoute
import com.joclegg.puzzles.mines.feature.settings.SettingsViewModel
import com.joclegg.puzzles.mines.ui.LocalMinesColors
import com.joclegg.puzzles.mines.ui.MinesTheme

object MinesRoutes {
    const val HOME = "mines/home"
    private const val GAME = "mines/game/{id}"
    private const val STATS = "mines/stats"
    private const val HISTORY = "mines/history"

    fun NavGraphBuilder.minesGraph(
        container: MinesDefinition,
        navController: NavHostController,
        darkTheme: Boolean,
    ) {
        screen(HOME, darkTheme) {
            HomeRoute(
                viewModel = viewModel { HomeViewModel(container.games, container.newSeed, container.today) },
                onOpenGame = { navController.openMinesGame(it) },
                onStats = { navController.navigate(STATS) },
                onHistory = { navController.navigate(HISTORY) },
                onSettings = { navController.navigate(SettingsHub.route(SettingsTab.MINES)) },
                onBack = navController::popBackStack,
            )
        }
        screen(GAME, darkTheme, listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments!!.getLong("id")
            GameRoute(
                viewModel =
                    viewModel(key = "mines_game_$id") {
                        GameViewModel(id, container.games, container.settings, SystemClock::elapsedRealtime, container.newSeed)
                    },
                onOpenGame = { navController.openMinesGame(it) },
                onSettings = { navController.navigate(SettingsHub.route(SettingsTab.MINES)) },
                onHome = { navController.popBackStack(HOME, inclusive = false) },
            )
        }
        screen(STATS, darkTheme) {
            StatsRoute(
                viewModel {
                    StatsViewModel(minesStatsSource(container.games))
                },
                onBack = navController::popBackStack,
                shareGroup = "MINES",
                footnote = MINES_STATS_FOOTNOTE,
            ) { MinesStatsTable(it) }
        }
        screen(HISTORY, darkTheme) {
            HistoryRoute(
                viewModel = viewModel { StatsViewModel(minesStatsSource(container.games)) },
                accent = LocalMinesColors.current.accent,
                filters = minesHistoryFilters,
                onOpenGame = { navController.openMinesGame(it) },
                onBack = navController::popBackStack,
            )
        }
    }

    @Composable
    fun SettingsTabContent(
        container: MinesDefinition,
        darkTheme: Boolean,
    ) {
        MinesTheme(darkTheme) {
            AccentColors(LocalMinesColors.current.accent) {
                SettingsRoute(viewModel { SettingsViewModel(container.settings) }, onBack = null)
            }
        }
    }

    fun NavHostController.openMinesGame(id: Long) {
        navigate("mines/game/$id") {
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
        composable(route, arguments = arguments) { entry -> MinesTheme(darkTheme) { content(entry) } }
    }
}
