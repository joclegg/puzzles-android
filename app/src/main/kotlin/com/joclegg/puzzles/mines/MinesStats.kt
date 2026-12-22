package com.joclegg.puzzles.mines

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.joclegg.puzzles.R
import com.joclegg.puzzles.core.ui.formatDuration
import com.joclegg.puzzles.core.ui.stats.HistoryEntry
import com.joclegg.puzzles.core.ui.stats.HistoryFilter
import com.joclegg.puzzles.core.ui.stats.StatsLine
import com.joclegg.puzzles.core.ui.stats.StatsSource
import com.joclegg.puzzles.core.ui.stats.StatsTable
import com.joclegg.puzzles.mines.core.data.GameRepository
import com.joclegg.puzzles.mines.core.data.GameStatus
import com.joclegg.puzzles.mines.core.data.LevelStats
import com.joclegg.puzzles.mines.core.data.SavedGame
import com.joclegg.puzzles.mines.engine.Level
import com.joclegg.puzzles.mines.ui.LocalMinesColors
import com.joclegg.puzzles.mines.ui.label
import com.joclegg.puzzles.mines.ui.title
import com.joclegg.puzzles.stats.hintsSummary
import com.joclegg.puzzles.stats.puzzleStatusLabel

const val MINES_STATS_FOOTNOTE =
    "Solved out of played. Lost and abandoned boards count as played. Daily boards count under their level."

val minesHistoryFilters = Level.BY_DIFFICULTY.map { HistoryFilter(it, it.label().first().toString(), it.id) }

fun minesStatsSource(games: GameRepository) =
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
        summary = hintsSummary(puzzleStatusLabel(status.name), hints),
        inProgress = status == GameStatus.IN_PROGRESS,
    )

@Composable
fun MinesStatsTable(
    stats: List<LevelStats>,
    modifier: Modifier = Modifier,
) {
    StatsTable(
        header =
            StatsLine(
                stringResource(R.string.level),
                stringResource(R.string.solved),
                stringResource(R.string.best),
                stringResource(R.string.average),
            ),
        lines =
            stats.map { level ->
                StatsLine(
                    level.level.label(),
                    "${level.solved}/${level.played}",
                    level.bestMs?.let(::formatDuration) ?: "–",
                    level.averageMs?.let(::formatDuration) ?: "–",
                    tag = "level_${level.level.id}",
                )
            },
        modifier = modifier,
        accent = LocalMinesColors.current.accent,
    )
}
