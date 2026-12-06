package com.joclegg.puzzles.chess

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.joclegg.puzzles.R
import com.joclegg.puzzles.chess.core.data.GameRepository
import com.joclegg.puzzles.chess.core.data.GameStatus
import com.joclegg.puzzles.chess.core.data.LevelStats
import com.joclegg.puzzles.chess.core.data.SavedGame
import com.joclegg.puzzles.chess.engine.Level
import com.joclegg.puzzles.chess.ui.LocalChessColors
import com.joclegg.puzzles.chess.ui.label
import com.joclegg.puzzles.chess.ui.title
import com.joclegg.puzzles.core.ui.formatDuration
import com.joclegg.puzzles.core.ui.stats.HistoryEntry
import com.joclegg.puzzles.core.ui.stats.HistoryFilter
import com.joclegg.puzzles.core.ui.stats.StatsLine
import com.joclegg.puzzles.core.ui.stats.StatsSource
import com.joclegg.puzzles.core.ui.stats.StatsTable
import com.joclegg.puzzles.stats.puzzleStatusLabel

const val CHESS_STATS_FOOTNOTE = "Solved out of played. First try means solved with no mistakes and no hints."

val chessHistoryFilters = Level.entries.map { HistoryFilter(it, it.label().first().toString(), it.name.lowercase()) }

fun chessStatsSource(games: GameRepository) =
    StatsSource<List<LevelStats>, SavedGame, Level>(
        stats = games.stats,
        initialStats = emptyList(),
        history = games.history,
        matches = { game, level -> game.ref.level == level },
        entry = SavedGame::historyEntry,
        replay = { game -> games.start { game.ref }.id },
    )

private fun SavedGame.historyEntry() =
    HistoryEntry(
        id = id,
        title = ref.title(),
        startedAt = startedAt,
        elapsedMs = elapsedMs,
        summary = "${puzzleStatusLabel(status.name)} · ${mistakesLabel(mistakes)}",
        inProgress = status == GameStatus.IN_PROGRESS,
    )

@Composable
fun ChessStatsTable(
    stats: List<LevelStats>,
    modifier: Modifier = Modifier,
) {
    StatsTable(
        header =
            StatsLine(
                stringResource(R.string.level),
                stringResource(R.string.solved),
                stringResource(R.string.first_try),
                stringResource(R.string.best),
            ),
        lines =
            stats.map { level ->
                StatsLine(
                    level.level.label(),
                    "${level.solved}/${level.played}",
                    level.firstTry.toString(),
                    level.bestMs?.let(::formatDuration) ?: "–",
                    tag = "level_${level.level.name.lowercase()}",
                )
            },
        modifier = modifier,
        accent = LocalChessColors.current.accent,
    )
}

private fun mistakesLabel(mistakes: Int): String =
    when (mistakes) {
        0 -> "no mistakes"
        1 -> "1 mistake"
        else -> "$mistakes mistakes"
    }
