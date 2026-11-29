package com.joclegg.puzzles.mines

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.preferencesDataStore
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.room.Room
import com.joclegg.puzzles.GameDefinition
import com.joclegg.puzzles.PuzzleGame
import com.joclegg.puzzles.core.sync.StampedPreferences
import com.joclegg.puzzles.mines.core.data.GameDatabase
import com.joclegg.puzzles.mines.core.data.GameRepository
import com.joclegg.puzzles.mines.core.data.SettingsRepository
import com.joclegg.puzzles.mines.ui.LocalMinesColors
import com.joclegg.puzzles.mines.ui.MinesTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import kotlin.random.Random

private val Context.minesSettingsStore by preferencesDataStore(name = "mines_settings")

class MinesDefinition(
    context: Context,
) : GameDefinition {
    private val database =
        Room
            .databaseBuilder(context, GameDatabase::class.java, "mines.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    val games = GameRepository(database.gameDao())
    private val settingsStore = StampedPreferences(context.minesSettingsStore)
    val settings = SettingsRepository(settingsStore)
    override val sync = minesSyncSource(database.gameDao(), settings, settingsStore)
    val newSeed: () -> Long = { Random.nextLong() }
    val today: () -> LocalDate = LocalDate::now

    override val game = PuzzleGame.MINES
    override val homeRoute = MinesRoutes.HOME
    override val bankFolder: String? = null
    override val inProgressCount: Flow<Int> = games.inProgress.map { it.size }

    override suspend fun keepLegacyDefaults() = Unit

    override fun registerGraph(
        builder: NavGraphBuilder,
        navController: NavHostController,
        darkTheme: Boolean,
    ) {
        with(MinesRoutes) { builder.minesGraph(this@MinesDefinition, navController, darkTheme) }
    }

    override fun openGame(
        navController: NavHostController,
        id: Long,
    ) {
        with(MinesRoutes) { navController.openMinesGame(id) }
    }

    @Composable
    override fun accent(darkTheme: Boolean): Color {
        var accent = Color.Unspecified
        MinesTheme(darkTheme) { accent = LocalMinesColors.current.accent }
        return accent
    }

    @Composable
    override fun SettingsContent(
        darkTheme: Boolean,
        argument: String?,
    ) {
        MinesRoutes.SettingsTabContent(this, darkTheme)
    }
}
