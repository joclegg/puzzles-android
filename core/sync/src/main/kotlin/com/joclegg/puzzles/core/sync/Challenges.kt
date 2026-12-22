package com.joclegg.puzzles.core.sync

import org.json.JSONObject
import java.net.URLEncoder

data class Score(
    val ms: Long,
    val moves: Int?,
    val hints: Int? = null,
    val mistakes: Int? = null,
    val retries: Int? = null,
)

data class ScoreGap(
    val by: Int,
    val text: String,
)

data class FinishedDaily(
    val game: String,
    val puzzleId: String,
    val date: String,
    val play: String,
    val score: Score,
    val finishedAt: Long,
)

data class DailyPlay(
    val date: String,
    val play: String,
)

data class BoardTab(
    val play: String,
    val label: String,
    val times: List<FriendTime>,
)

object Challenges {
    const val LINK_URL = "https://puzzles.joclegg.dev/open/"
    const val TODAY_PLAY = "today"
    private val ATTEMPTS = setOf("codeBreaker", "fiveLetters")
    private val MOVES_FIRST = ATTEMPTS + setOf("slideOut", "solitaire")
    private val DONE = setOf("solved", "completed", "won")
    private val HEX_PLAY_LABEL =
        mapOf(
            "crossword" to mapOf("4" to "Hex easy", "5" to "Hex medium", "6" to "Hex hard"),
            "kakuro" to mapOf("5" to "Hex easy", "7" to "Hex medium", "9" to "Hex hard"),
            "mines" to mapOf("hexeasy" to "Hex easy", "hex" to "Hex medium", "hexhard" to "Hex hard"),
            "sightlines" to mapOf("11" to "Hex easy", "10" to "Hex medium", "12" to "Hex hard"),
            "twoTone" to mapOf("5" to "Hex easy", "7" to "Hex medium", "9" to "Hex hard"),
        )
    private val PLAY_ORDER = listOf("today", "fast", "beginner", "easy", "medium", "hard", "expert", "evil", "five", "six", "seven")
    private val HEX_GROUP_WORDS = setOf("classic", "hex")
    private val SUDOKU_DAILY = Regex("^daily_([a-z]+(?:_[a-z]+)+):(\\d{4}-\\d{2}-\\d{2})$")
    private val DAILY2 = Regex("^daily2_(\\d{4}-\\d{2}-\\d{2})$")
    const val DAILY2_PLAY = "daily_2"
    private val OTHER_DAILY = Regex("^daily_(\\d{4}-\\d{2}-\\d{2})(?:_([A-Za-z0-9]+))?$")

    fun route(game: String): String = game.replace(Regex("[A-Z]")) { "-" + it.value.lowercase() }

    private fun codeBreakerGuesses(
        game: String,
        changes: String,
    ): Int? {
        if (game != "codeBreaker" || changes.isEmpty()) {
            return null
        }
        return changes.substringBefore(';').split(',').count { it.isNotEmpty() }
    }

    fun scoreDetails(
        game: String,
        score: Score,
    ): String =
        listOfNotNull(
            score.moves?.takeIf { !movesFirst(game) }?.let { countText(it, "move") },
            score.hints?.takeIf { it > 0 }?.let { countText(it, "hint") },
            score.mistakes?.takeIf { it > 0 }?.let { countText(it, "mistake") },
            score.retries?.takeIf { it > 0 }?.let { countText(it, "retry", "retries") },
        ).joinToString(" · ")

    fun movesText(
        game: String,
        count: Int,
    ): String =
        if (game in ATTEMPTS) {
            countText(count, "attempt")
        } else {
            countText(count, "move")
        }

    fun scoreGap(
        game: String,
        mine: Score,
        theirs: Score,
    ): ScoreGap? {
        val keys =
            listOf(
                Triple(mine.retries ?: 0, theirs.retries ?: 0) { n: Int -> countText(n, "retry", "retries") },
                Triple(mine.moves.takeIf { movesFirst(game) }, theirs.moves) { n: Int -> movesText(game, n) },
                Triple(mine.hints ?: 0, theirs.hints ?: 0) { n: Int -> countText(n, "hint") },
                Triple(mine.mistakes ?: 0, theirs.mistakes ?: 0) { n: Int -> countText(n, "mistake") },
            )
        for ((a, b, text) in keys) {
            if (a != null && b != null && a != b) {
                return ScoreGap(a - b, text(kotlin.math.abs(a - b)))
            }
        }
        return null
    }

    private fun countText(
        count: Int,
        one: String,
        many: String = "${one}s",
    ): String =
        if (count == 1) {
            "1 $one"
        } else {
            "$count $many"
        }

    fun movesFirst(game: String): Boolean = game in MOVES_FIRST

    fun boardTabs(
        game: String,
        rows: List<Pair<String, FriendTime>>,
    ): List<BoardTab> =
        rows
            .mapNotNull { (puzzleId, time) -> dailyPlay(puzzleId)?.let { it.play to time } }
            .groupBy({ it.first }, { it.second })
            .map { (play, times) ->
                BoardTab(play, playLabel(game, play), times.sortedWith { a, b -> compare(game, a.score, b.score).coerceIn(-1, 1).toInt() })
            }.sortedWith(
                compareBy<BoardTab>(
                    { isHexPlay(game, it.play) },
                    { playGroup(game, it.play).toIntOrNull() ?: Int.MAX_VALUE },
                    { playGroup(game, it.play) },
                    { playRank(it.label) },
                    { it.play.toIntOrNull() ?: 0 },
                    { it.play },
                ),
            )

    fun playLabel(
        game: String,
        play: String,
    ): String = HEX_PLAY_LABEL[game]?.get(play) ?: play.replace('_', ' ').replaceFirstChar { it.uppercase() }

    fun dailyShare(
        text: String,
        game: String,
        play: String,
        date: String,
        friendCode: String?,
    ): String = withLink(text, link(game, play, date, null, friendCode))

    fun dailyPlay(puzzleId: String): DailyPlay? {
        SUDOKU_DAILY.find(puzzleId)?.let { match ->
            return DailyPlay(match.groupValues[2], match.groupValues[1])
        }
        DAILY2.find(puzzleId)?.let { match ->
            return DailyPlay(match.groupValues[1], DAILY2_PLAY)
        }
        val match = OTHER_DAILY.find(puzzleId) ?: return null
        val play = match.groupValues[2].lowercase().ifEmpty { TODAY_PLAY }
        return DailyPlay(match.groupValues[1], play)
    }

    fun finishedDailies(
        game: String,
        saves: List<JSONObject>,
    ): List<FinishedDaily> {
        val losses =
            saves.mapNotNull { save ->
                val id = save.text("puzzleId") ?: save.text("dealId") ?: save.text("wordId")
                val at = save.number("finishedAt")
                if (save.optString("status") == "lost" && id != null && at != null) {
                    id.lowercase() to at
                } else {
                    null
                }
            }
        return saves.mapNotNull { save ->
            val puzzleId = save.text("puzzleId") ?: save.text("dealId") ?: save.text("wordId")
            val finishedAt = save.number("finishedAt")
            if (puzzleId == null || !puzzleId.startsWith("daily") || finishedAt == null || save.optString("status") !in DONE) {
                return@mapNotNull null
            }
            val daily = dailyPlay(puzzleId) ?: return@mapNotNull null
            val started = save.number("startedAt")
            val ms = save.number("elapsedMs") ?: started?.let { finishedAt - it }
            if (ms == null || ms < 0) {
                return@mapNotNull null
            }
            val guesses = save.optJSONArray("guesses")?.length() ?: codeBreakerGuesses(game, save.optString("changes", ""))
            FinishedDaily(
                game = game,
                puzzleId = puzzleId.lowercase(),
                date = daily.date,
                play = daily.play,
                score =
                    Score(
                        ms,
                        save.number("moveCount")?.toInt() ?: guesses,
                        save.number("hints")?.toInt(),
                        save.number("mistakes")?.toInt(),
                        losses.count { (id, at) -> id == puzzleId.lowercase() && at < finishedAt && (started == null || at >= started) },
                    ),
                finishedAt = finishedAt,
            )
        }
    }

    fun firstSolves(dailies: List<FinishedDaily>): List<FinishedDaily> =
        dailies
            .groupBy { "${it.game}/${it.puzzleId}" }
            .values
            .map { group -> group.minBy { it.finishedAt } }

    fun lastGameDaily(
        game: String,
        saves: List<JSONObject>,
    ): FinishedDaily? {
        val lastFinish = saves.maxOfOrNull { it.number("finishedAt") ?: 0 } ?: return null
        val daily = finishedDailies(game, saves).maxByOrNull { it.finishedAt } ?: return null
        return daily.takeIf { it.finishedAt == lastFinish }
    }

    fun link(
        game: String,
        play: String,
        date: String,
        score: Score? = null,
        friendCode: String? = null,
    ): String {
        val params =
            buildList {
                add("d=$date")
                if (score != null) {
                    add("t=${score.ms}")
                    score.moves?.let { add("m=$it") }
                }
                friendCode?.let { add("f=${URLEncoder.encode(it, "UTF-8")}") }
            }
        return "$LINK_URL${route(game)}/play/$play?${params.joinToString("&")}"
    }

    fun inviteLink(friendCode: String): String = "${LINK_URL}friends/$friendCode"

    fun compare(
        game: String,
        mine: Score,
        theirs: Score,
    ): Long {
        val gap = scoreGap(game, mine, theirs) ?: return mine.ms - theirs.ms
        return gap.by.toLong()
    }

    fun withLink(
        text: String,
        link: String,
    ): String =
        if (text.contains(SHARE_LINK)) {
            text.replace(SHARE_LINK, link)
        } else {
            "$text\n$link"
        }

    fun isFriendCode(code: String): Boolean = Regex("^[A-Za-z0-9]{4,16}$").matches(code)

    private const val SHARE_LINK = "joclegg.github.io/puzzles-web"

    private fun JSONObject.text(key: String): String? = optString(key).takeIf { has(key) && !isNull(key) && it.isNotEmpty() }

    private fun JSONObject.number(key: String): Long? =
        if (has(key) && !isNull(key)) {
            optLong(key)
        } else {
            null
        }

    private fun isHexPlay(
        game: String,
        play: String,
    ): Boolean = HEX_PLAY_LABEL[game]?.containsKey(play) == true || "hex" in play.split('_')

    private fun playGroup(
        game: String,
        play: String,
    ): String =
        if (HEX_PLAY_LABEL[game]?.containsKey(play) == true) {
            ""
        } else {
            play.split('_').filter { it !in PLAY_ORDER && it !in HEX_GROUP_WORDS }.joinToString("_")
        }

    private fun playRank(label: String): Int =
        PLAY_ORDER.indexOfFirst { it in label.lowercase().split(' ') }.let {
            if (it == -1) {
                PLAY_ORDER.size
            } else {
                it
            }
        }
}
