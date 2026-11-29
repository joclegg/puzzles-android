package com.joclegg.puzzles.codebreaker

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.preferencesDataStore
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.room.Room
import com.joclegg.puzzles.GameDefinition
import com.joclegg.puzzles.PuzzleGame
import com.joclegg.puzzles.codebreaker.core.data.GameDatabase
import com.joclegg.puzzles.codebreaker.core.data.GameRepository
import com.joclegg.puzzles.codebreaker.core.data.SettingsRepository
import com.joclegg.puzzles.codebreaker.ui.CodeBreakerTheme
import com.joclegg.puzzles.codebreaker.ui.LocalCodeBreakerColors
import com.joclegg.puzzles.core.sync.StampedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import kotlin.random.Random

private val Context.codebreakerSettingsStore by preferencesDataStore(name = "code_breaker_settings")

class CodeBreakerDefinition(
    context: Context,
) : GameDefinition {
    private val database =
        Room
            .databaseBuilder(context, GameDatabase::class.java, "code_breaker.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    val games = GameRepository(database.gameDao())
    private val settingsStore = StampedPreferences(context.codebreakerSettingsStore)
    val settings = SettingsRepository(settingsStore)
    override val sync = codeBreakerSyncSource(database.gameDao(), settings, settingsStore)
    val newSeed: () -> Long = { Random.nextLong() }
    val today: () -> LocalDate = LocalDate::now

    override val game = PuzzleGame.CODE_BREAKER
    override val homeRoute = CodeBreakerRoutes.HOME
    override val bankFolder: String? = null
    override val inProgressCount: Flow<Int> = games.inProgress.map { it.size }

    override suspend fun keepLegacyDefaults() = Unit

    override fun registerGraph(
        builder: NavGraphBuilder,
        navController: NavHostController,
        darkTheme: Boolean,
    ) {
        with(CodeBreakerRoutes) { builder.codeBreakerGraph(this@CodeBreakerDefinition, navController, darkTheme) }
    }

    override fun openGame(
        navController: NavHostController,
        id: Long,
    ) {
        with(CodeBreakerRoutes) { navController.openCodeBreakerGame(id) }
    }

    @Composable
    override fun accent(darkTheme: Boolean): Color {
        var accent = Color.Unspecified
        CodeBreakerTheme(darkTheme) { accent = LocalCodeBreakerColors.current.accent }
        return accent
    }

    @Composable
    override fun SettingsContent(
        darkTheme: Boolean,
        argument: String?,
    ) {
        CodeBreakerRoutes.SettingsTabContent(this, darkTheme)
    }
}
