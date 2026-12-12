package com.joclegg.puzzles

import com.joclegg.puzzles.core.sync.Challenges
import com.joclegg.puzzles.core.sync.FinishedDaily
import com.joclegg.puzzles.core.sync.FriendTime
import com.joclegg.puzzles.core.sync.Score
import com.joclegg.puzzles.core.ui.WinFriendRow
import com.joclegg.puzzles.core.ui.formatDuration

private const val FRIENDS_SHOWN = 3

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
): List<WinFriendRow> {
    val daily = lastDaily(app, group) ?: return emptyList()
    app.friends.pushResults(app.games.map { it.sync })
    val times = app.friends.times(daily.game, daily.puzzleId)
    return friendRows(
        game = daily.game,
        times = times,
        you = app.getString(R.string.friends_you),
        friend = app.getString(R.string.friends_friend),
    )
}

fun friendRows(
    game: String,
    times: List<FriendTime>,
    you: String,
    friend: String,
): List<WinFriendRow> {
    if (times.size < 2) {
        return emptyList()
    }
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
            )
        }.filterIndexed { index, row -> index < FRIENDS_SHOWN || row.isMe }
}

fun scoreText(
    game: String,
    score: Score,
): String =
    if (Challenges.movesFirst(game) && score.moves != null) {
        "${score.moves} · ${formatDuration(score.ms)}"
    } else {
        formatDuration(score.ms)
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
