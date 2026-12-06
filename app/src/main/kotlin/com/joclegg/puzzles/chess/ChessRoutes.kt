package com.joclegg.puzzles.chess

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
import com.joclegg.puzzles.chess.feature.game.GameRoute
import com.joclegg.puzzles.chess.feature.game.GameViewModel
import com.joclegg.puzzles.chess.feature.home.HomeRoute
import com.joclegg.puzzles.chess.feature.home.HomeViewModel
import com.joclegg.puzzles.chess.feature.settings.SettingsRoute
import com.joclegg.puzzles.chess.feature.settings.SettingsViewModel
import com.joclegg.puzzles.chess.ui.LocalChessColors
import com.joclegg.puzzles.chess.ui.ChessTheme

object ChessRoutes {
    const val HOME = "chess/home"
    private const val GAME = "chess/game/{id}"
    private const val STATS = "chess/stats"
    private const val HISTORY = "chess/history"

    fun NavGraphBuilder.chessGraph(
        container: ChessDefinition,
        navController: NavHostController,
        darkTheme: Boolean,
    ) {
        screen(HOME, darkTheme) {
            HomeRoute(
                viewModel = viewModel { HomeViewModel(container.games, container.bank, container.newSeed, container.today) },
                onOpenGame = { navController.openChessGame(it) },
                onStats = { navController.navigate(STATS) },
                onHistory = { navController.navigate(HISTORY) },
                onSettings = { navController.navigate(SettingsHub.route(SettingsTab.CHESS)) },
                onBack = navController::popBackStack,
            )
        }
        screen(GAME, darkTheme, listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments!!.getLong("id")
            GameRoute(
                viewModel =
                    viewModel(key = "chess_game_$id") {
                        GameViewModel(
                            id,
                            container.games,
                            container.settings,
                            container.bank,
                            SystemClock::elapsedRealtime,
                            container.newSeed,
                        )
                    },
                onOpenGame = { navController.openChessGame(it) },
                onSettings = { navController.navigate(SettingsHub.route(SettingsTab.CHESS)) },
                onHome = { navController.popBackStack(HOME, inclusive = false) },
            )
        }
        screen(STATS, darkTheme) {
            StatsRoute(
                viewModel {
                    StatsViewModel(chessStatsSource(container.games))
                },
                onBack = navController::popBackStack,
                shareGroup = "CHESS",
                footnote = CHESS_STATS_FOOTNOTE,
            ) { ChessStatsTable(it) }
        }
        screen(HISTORY, darkTheme) {
            HistoryRoute(
                viewModel = viewModel { StatsViewModel(chessStatsSource(container.games)) },
                accent = LocalChessColors.current.accent,
                filters = chessHistoryFilters,
                onOpenGame = { navController.openChessGame(it) },
                onBack = navController::popBackStack,
            )
        }
    }

    @Composable
    fun SettingsTabContent(
        container: ChessDefinition,
        darkTheme: Boolean,
    ) {
        ChessTheme(darkTheme) {
            AccentColors(LocalChessColors.current.accent) {
                SettingsRoute(viewModel { SettingsViewModel(container.settings) }, onBack = null)
            }
        }
    }

    fun NavHostController.openChessGame(id: Long) {
        navigate("chess/game/$id") {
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
        composable(route, arguments = arguments) { entry -> ChessTheme(darkTheme) { content(entry) } }
    }
}
