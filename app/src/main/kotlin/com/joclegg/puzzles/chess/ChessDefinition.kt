package com.joclegg.puzzles.chess

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.preferencesDataStore
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.room.Room
import com.joclegg.puzzles.GameDefinition
import com.joclegg.puzzles.PuzzleGame
import com.joclegg.puzzles.banks
import com.joclegg.puzzles.chess.core.data.GameDatabase
import com.joclegg.puzzles.chess.core.data.GameRepository
import com.joclegg.puzzles.chess.core.data.PuzzleBank
import com.joclegg.puzzles.chess.core.data.SettingsRepository
import com.joclegg.puzzles.chess.ui.ChessTheme
import com.joclegg.puzzles.chess.ui.LocalChessColors
import com.joclegg.puzzles.core.sync.StampedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import kotlin.random.Random

private val Context.chessSettingsStore by preferencesDataStore(name = "chess_settings")

class ChessDefinition(
    context: Context,
) : GameDefinition {
    private val database =
        Room
            .databaseBuilder(context, GameDatabase::class.java, "chess.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    val games = GameRepository(database.gameDao())
    private val settingsStore = StampedPreferences(context.chessSettingsStore)
    val settings = SettingsRepository(settingsStore)
    override val sync = chessSyncSource(database.gameDao(), settings, settingsStore)
    val bank =
        PuzzleBank { path ->
            context.banks.read(path)
        }
    val newSeed: () -> Long = { Random.nextLong() }
    val today: () -> LocalDate = LocalDate::now

    override val game = PuzzleGame.CHESS
    override val homeRoute = ChessRoutes.HOME
    override val bankFolder: String? = "chess"
    override val inProgressCount: Flow<Int> = games.inProgress.map { it.size }

    override suspend fun keepLegacyDefaults() = Unit

    override fun registerGraph(
        builder: NavGraphBuilder,
        navController: NavHostController,
        darkTheme: Boolean,
    ) {
        with(ChessRoutes) { builder.chessGraph(this@ChessDefinition, navController, darkTheme) }
    }

    override fun openGame(
        navController: NavHostController,
        id: Long,
    ) {
        with(ChessRoutes) { navController.openChessGame(id) }
    }

    @Composable
    override fun accent(darkTheme: Boolean): Color {
        var accent = Color.Unspecified
        ChessTheme(darkTheme) { accent = LocalChessColors.current.accent }
        return accent
    }

    @Composable
    override fun SettingsContent(
        darkTheme: Boolean,
        argument: String?,
    ) {
        ChessRoutes.SettingsTabContent(this, darkTheme)
    }
}
