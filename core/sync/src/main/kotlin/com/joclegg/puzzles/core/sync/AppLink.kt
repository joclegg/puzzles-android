package com.joclegg.puzzles.core.sync

import org.json.JSONObject

data class LinkChallenge(
    val route: String,
    val play: String,
    val date: String,
    val score: Score?,
) {
    fun toJson(): String =
        JSONObject()
            .put("route", route)
            .put("play", play)
            .put("date", date)
            .put("ms", score?.ms ?: JSONObject.NULL)
            .put("moves", score?.moves ?: JSONObject.NULL)
            .toString()

    companion object {
        fun fromJson(text: String): LinkChallenge? =
            runCatching {
                val json = JSONObject(text)
                LinkChallenge(
                    route = json.getString("route"),
                    play = json.getString("play"),
                    date = json.getString("date"),
                    score =
                        if (json.isNull("ms")) {
                            null
                        } else {
                            Score(json.getLong("ms"), json.optInt("moves").takeIf { !json.isNull("moves") })
                        },
                )
            }.getOrNull()
    }
}

sealed interface AppLink {
    data class Invite(
        val code: String,
    ) : AppLink

    data class Puzzle(
        val challenge: LinkChallenge,
        val friendCode: String?,
    ) : AppLink

    companion object {
        const val SCHEME = "com.joclegg.puzzles"
        const val HOST = "open"
        const val WEB_HOST = "puzzles.joclegg.dev"
        const val WEB_PATH = "open"

        fun parse(
            segments: List<String>,
            query: Map<String, String>,
        ): AppLink? {
            if (segments.size == 2 && segments[0] == "friends" && Challenges.isFriendCode(segments[1])) {
                return Invite(segments[1].uppercase())
            }
            val date = query["d"]
            if (segments.size != 3 || segments[1] != "play" || date == null || date.length != DATE_LENGTH) {
                return null
            }
            val score = query["t"]?.toLongOrNull()?.let { Score(it, query["m"]?.toIntOrNull()) }
            val friendCode = query["f"]?.takeIf(Challenges::isFriendCode)?.uppercase()
            return Puzzle(LinkChallenge(segments[0], segments[2], date, score), friendCode)
        }

        private const val DATE_LENGTH = 10
    }
}
