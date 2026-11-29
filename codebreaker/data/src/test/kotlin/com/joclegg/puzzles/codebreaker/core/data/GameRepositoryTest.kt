package com.joclegg.puzzles.codebreaker.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.joclegg.puzzles.codebreaker.engine.Level
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class GameRepositoryTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), GameDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val repository = GameRepository(database.gameDao(), Dispatchers.Unconfined, scope) { 1_000L }

    @After
    fun close() {
        runBlocking {
            scope.coroutineContext.job.children
                .toList()
                .joinAll()
        }
        database.close()
    }

    private suspend fun solveIn(elapsedMs: Long): Boolean =
        repository.solve(repository.start { PuzzleRef.random(elapsedMs, Level.EASY) }.copy(elapsedMs = elapsedMs))

    @Test
    fun `given a best time when a slower and then a faster game are solved then only the faster is a new best`() =
        runTest {
            // Arrange
            solveIn(60_000)

            // Act
            val results = listOf(solveIn(90_000), solveIn(30_000))

            // Assert
            assertEquals(listOf(false, true), results)
        }

    @Test
    fun `given solved, lost and abandoned games when stats are read then each counts as played`() =
        runTest {
            // Arrange
            solveIn(60_000)
            solveIn(30_000)
            repository.lose(repository.start { PuzzleRef.random(1, Level.EASY) })
            repository.start { PuzzleRef.random(2, Level.EASY) }
            repository.start { PuzzleRef.random(3, Level.EASY) }

            // Act
            val stats = repository.stats.first().first { it.level == Level.EASY }

            // Assert
            assertEquals(LevelStats(Level.EASY, played = 4, solved = 2, bestMs = 30_000, averageMs = 45_000), stats)
        }

    @Test
    fun `given a daily when saved and read back then its id, level and puzzle survive`() =
        runTest {
            // Arrange
            val date = LocalDate.parse("2026-11-29")
            val started = repository.start { PuzzleRef.daily(date, Level.HARD) }

            // Act
            val loaded = repository.get(started.id)

            // Assert
            assertEquals("daily_2026-11-29_hard", loaded?.ref?.id)
            assertEquals(PuzzleRef.daily(date, Level.HARD), loaded?.ref)
            assertEquals(GameStatus.IN_PROGRESS, loaded?.status)
        }
}
