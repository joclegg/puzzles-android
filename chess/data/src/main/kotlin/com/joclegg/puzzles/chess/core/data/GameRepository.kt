package com.joclegg.puzzles.chess.core.data

import com.joclegg.puzzles.core.data.DailyRecord
import com.joclegg.puzzles.chess.engine.Level
import com.joclegg.puzzles.chess.engine.Puzzle
import com.joclegg.puzzles.chess.engine.MoveCodec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class GameRepository(
    private val dao: GameDao,
    private val background: CoroutineDispatcher = Dispatchers.Default,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + background),
    private val now: () -> Long = System::currentTimeMillis,
) {
    val inProgress: Flow<List<SavedGame>> = dao.observeInProgress().map { rows -> rows.map { it.toModel() } }

    val history: Flow<List<SavedGame>> = dao.observeHistory().map { rows -> rows.map { it.toModel() } }

    val dailies: Flow<List<DailyRecord>> = dao.observeDailies().distinctUntilChanged()

    val stats: Flow<List<LevelStats>> = dao.observeHistory().map { rows -> Level.entries.map { level -> rows.statsFor(level) } }

    suspend fun get(id: Long): SavedGame? = dao.get(id)?.toModel()

    suspend fun start(makeRef: () -> PuzzleRef): SavedGame {
        val ref = withContext(background) { makeRef() }
        dao
            .inProgress()
            .map { it.toModel() }
            .filter { it.ref.slot == ref.slot }
            .forEach { dao.save(it.copy(status = GameStatus.ABANDONED).toEntity(now())) }
        val game = SavedGame(0, ref, emptyList(), 0, 0, 0, GameStatus.IN_PROGRESS, now(), null)
        return game.copy(id = dao.insert(game.toEntity(now())))
    }

    suspend fun save(game: SavedGame) = dao.save(withContext(background) { game.toEntity(now()) })

    suspend fun reveal(game: SavedGame) {
        dao.save(withContext(background) { game.copy(status = GameStatus.REVEALED, finishedAt = now()).toEntity(now()) })
        scope.launch { dao.trimSteps(now()) }
    }

    suspend fun solve(game: SavedGame): Boolean {
        dao.save(withContext(background) { game.copy(status = GameStatus.SOLVED, finishedAt = now()).toEntity(now()) })
        scope.launch { dao.trimSteps(now()) }
        val previous = dao.bestTimeExcluding(game.ref.level.name, game.id)
        return previous == null || game.elapsedMs < previous
    }
}

private fun List<GameEntity>.statsFor(level: Level): LevelStats {
    val finished = filter { Level.named(it.level) == level && it.status != GameStatus.IN_PROGRESS.name }
    val solved = finished.filter { it.status == GameStatus.SOLVED.name }
    return LevelStats(
        level = level,
        played = finished.size,
        solved = solved.size,
        firstTry = solved.count { it.mistakes == 0 && it.hints == 0 },
        bestMs = solved.minOfOrNull { it.elapsedMs },
    )
}

internal fun SavedGame.toEntity(updatedAt: Long) =
    GameEntity(
        id = id,
        uuid = UUID.randomUUID().toString(),
        updatedAt = updatedAt,
        puzzleId = ref.id,
        level = ref.level.name,
        puzzle = ref.puzzle.encode(),
        moves = MoveCodec.encode(moves),
        moveCount = moves.size,
        elapsedMs = elapsedMs,
        hints = hints,
        mistakes = mistakes,
        status = status.name,
        startedAt = startedAt,
        finishedAt = finishedAt,
    )

internal fun GameEntity.toModel() =
    SavedGame(
        id = id,
        ref = PuzzleRef(puzzleId, Level.named(level), Puzzle.decode(puzzle)),
        moves = MoveCodec.decode(moves),
        elapsedMs = elapsedMs,
        hints = hints,
        mistakes = mistakes,
        status = GameStatus.valueOf(status),
        startedAt = startedAt,
        finishedAt = finishedAt,
    )
