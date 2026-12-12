package com.joclegg.puzzles

import com.joclegg.puzzles.core.sync.Challenges
import com.joclegg.puzzles.core.sync.FinishedDaily
import com.joclegg.puzzles.core.sync.FriendTime
import com.joclegg.puzzles.core.sync.LinkChallenge
import com.joclegg.puzzles.core.sync.Score
import com.joclegg.puzzles.core.ui.WinFriendRow
import com.joclegg.puzzles.core.ui.WinFriends
import com.joclegg.puzzles.core.ui.formatDuration
import java.time.LocalDate
import kotlin.math.abs

suspend fun lastDaily(
    app: PuzzlesApplication,
    group: String,
): FinishedDaily? {
    val source = app.definition(PuzzleGame.valueOf(shareTab(group).name)).sync
    return Challenges.lastGameDaily(source.game, source.changedSince(0).map { it.data })
}

suspend fun winFriends(
    app: PuzzlesApplication,
    group: String,
    navigate: (String) -> Unit,
): WinFriends {
    val daily = lastDaily(app, group) ?: return WinFriends()
    val challenge = app.friends.challenge()?.let { challengeText(daily, it) }
    app.friends.pushResults(app.games.map { it.sync })
    val times = app.friends.times(daily.game, daily.puzzleId)
    if (times.isEmpty()) {
        return WinFriends(challenge = challenge)
    }
    val game = PuzzleGame.valueOf(shareTab(group).name)
    return WinFriends(
        rows =
            friendRows(
                game = daily.game,
                times = times,
                you = app.getString(R.string.friends_you),
                friend = app.getString(R.string.friends_friend),
            ),
        waiting = app.friends.waiting(times),
        onSeeAll = { navigate(friendsBoardRoute(game, daily.date, daily.play)) },
        challenge = challenge,
    )
}

fun challengeText(
    daily: FinishedDaily,
    challenge: LinkChallenge,
): String? {
    val theirs = challenge.score ?: return null
    if (Challenges.route(daily.game) != challenge.route || daily.play != challenge.play || daily.date != challenge.date) {
        return null
    }
    return "Time to beat: ${scoreText(daily.game, theirs)} · ${comparisonText(daily.game, daily.score, theirs)}"
}

fun comparisonText(
    game: String,
    mine: Score,
    theirs: Score,
): String {
    val order = Challenges.compare(game, mine, theirs)
    if (order == 0L) {
        return "It's a tie!"
    }
    val mineMoves = mine.moves
    val theirMoves = theirs.moves
    val gap =
        if (Challenges.movesFirst(game) && mineMoves != null && theirMoves != null && mineMoves != theirMoves) {
            val moves = abs(mineMoves - theirMoves)
            if (moves == 1) {
                "1 attempt"
            } else {
                "$moves attempts"
            }
        } else {
            formatDuration(abs(mine.ms - theirs.ms))
        }
    return if (order < 0) {
        "You won by $gap"
    } else {
        "$gap behind"
    }
}

suspend fun dailyShareText(
    app: PuzzlesApplication,
    calendarGame: String,
    play: String,
): String {
    val game = app.definition(PuzzleGame.valueOf(calendarGame)).sync.game
    return Challenges.dailyShare(
        app.getString(R.string.friends_share_daily),
        game,
        play,
        LocalDate.now().toString(),
        app.friends.myFriendCode(),
    )
}

fun boardStart(
    game: String?,
    date: String?,
    play: String?,
): BoardUiState {
    val today = LocalDate.now()
    val day = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.takeIf { !it.isAfter(today) } ?: today
    return BoardUiState(
        game = PuzzleGame.entries.firstOrNull { it.name == game } ?: PuzzleGame.entries.first(),
        date = day,
        play = play,
    )
}

fun friendRows(
    game: String,
    times: List<FriendTime>,
    you: String,
    friend: String,
): List<WinFriendRow> {
    val leader = times.first()
    return times
        .mapIndexed { index, time ->
            WinFriendRow(
                rank = index + 1,
                name =
                    if (time.isMe) {
                        you
                    } else {
                        time.name ?: friend
                    },
                score = scoreText(game, time.score),
                behind =
                    if (index == 0) {
                        null
                    } else {
                        "+" + formatDuration(maxOf(0L, time.score.ms - leader.score.ms))
                    },
                isMe = time.isMe,
                details = Challenges.scoreDetails(game, time.score),
            )
        }
}

fun scoreText(
    game: String,
    score: Score,
): String {
    val attempts = score.moves
    return if (Challenges.movesFirst(game) && attempts != null) {
        "${attemptsText(attempts)} · ${formatDuration(score.ms)}"
    } else {
        formatDuration(score.ms)
    }
}

suspend fun withChallengeLink(
    app: PuzzlesApplication,
    group: String,
    text: String,
): String {
    val daily = lastDaily(app, group) ?: return text
    val link = Challenges.link(daily.game, daily.play, daily.date, daily.score, app.friends.myFriendCode())
    return Challenges.withLink(text, link)
}

private fun attemptsText(attempts: Int): String =
    if (attempts == 1) {
        "1 attempt"
    } else {
        "$attempts attempts"
    }
