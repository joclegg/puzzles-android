package com.joclegg.puzzles.core.sync

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.coroutines.cancellation.CancellationException

data class FriendTime(
    val userId: String,
    val name: String?,
    val score: Score,
    val isMe: Boolean,
)

data class FriendProfile(
    val name: String,
    val friendCode: String,
)

data class Friend(
    val userId: String,
    val name: String,
)

class Friends(
    private val auth: SupabaseAuth,
    private val store: SyncStore,
    private val http: Http = UrlConnectionHttp,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun pushResults(sources: List<SyncSource>): Boolean =
        background(false) {
            val token = auth.accessToken() ?: return@background false
            val uploaded = store.uploadedResults()
            val solves =
                Challenges.firstSolves(
                    sources.flatMap { source ->
                        Challenges.finishedDailies(source.game, source.changedSince(0).map { it.data })
                    },
                )
            val rows = solves.filter { "${it.game}/${it.puzzleId}" !in uploaded }
            if (rows.isNotEmpty()) {
                val body = resultsJson(rows)
                val response =
                    http.send(
                        "POST",
                        "${SupabaseConfig.URL}/rest/v1/results?on_conflict=user_id,game,puzzle_id",
                        headers(token) + mapOf("Content-Type" to "application/json", "Prefer" to "resolution=ignore-duplicates"),
                        body.toString(),
                    )
                if (!response.ok) {
                    return@background false
                }
                store.setUploadedResults(uploaded + rows.map { "${it.game}/${it.puzzleId}" })
            }
            val filled = store.filledResults()
            val fills = solves.filter { "${it.game}/${it.puzzleId}" !in filled }
            if (fills.isNotEmpty()) {
                if (!rpc("fill_results", JSONObject().put("rows", resultsJson(fills)))) {
                    return@background false
                }
                store.setFilledResults(filled + fills.map { "${it.game}/${it.puzzleId}" })
            }
            addPendingFriend(token)
        }

    suspend fun addFriend(code: String): Boolean {
        if (!Challenges.isFriendCode(code)) {
            return false
        }
        store.setPendingFriendCode(code.uppercase())
        val token = auth.accessToken() ?: return true
        return background(false) { addPendingFriend(token) }
    }

    suspend fun profile(): FriendProfile? =
        background(null) {
            val token = auth.accessToken() ?: return@background null
            val userId = userId(token) ?: return@background null
            val rows = select("profiles?select=display_name,friend_code&user_id=eq.$userId", token) ?: return@background null
            rows.firstOrNull()?.let { FriendProfile(it.getString("display_name"), it.getString("friend_code")) }.also {
                store.setMyFriendCode(it?.friendCode)
            }
        }

    suspend fun myFriendCode(): String? = store.myFriendCode()

    suspend fun friendCount(): Int = store.friendCount()

    suspend fun saveChallenge(challenge: LinkChallenge) = store.setLinkChallenge(challenge.toJson())

    suspend fun challenge(): LinkChallenge? = store.linkChallenge()?.let(LinkChallenge::fromJson)

    suspend fun saveName(name: String): Boolean =
        background(false) {
            val token = auth.accessToken() ?: return@background false
            val userId = userId(token) ?: return@background false
            val trimmed = name.trim()
            val exists = select("profiles?select=user_id&user_id=eq.$userId", token)?.isNotEmpty() ?: return@background false
            val body = JSONObject().put("display_name", trimmed).toString()
            val response =
                if (exists) {
                    http.send("PATCH", "${SupabaseConfig.URL}/rest/v1/profiles?user_id=eq.$userId", headers(token) + JSON, body)
                } else {
                    http.send("POST", "${SupabaseConfig.URL}/rest/v1/profiles", headers(token) + JSON, body)
                }
            response.ok && addPendingFriend(token)
        }

    suspend fun friends(): List<Friend> =
        background(emptyList()) {
            val token = auth.accessToken() ?: return@background emptyList()
            val ids = select("friendships?select=friend_id", token)?.map { it.getString("friend_id") }
            ids?.let { store.setFriendCount(it.size) }
            if (ids.isNullOrEmpty()) {
                return@background emptyList()
            }
            select("profiles?select=user_id,display_name&user_id=in.(${ids.joinToString(",")})", token)
                .orEmpty()
                .map { Friend(it.getString("user_id"), it.getString("display_name")) }
                .sortedBy { it.name.lowercase() }
        }

    suspend fun removeFriend(userId: String): Boolean = rpc("remove_friend", JSONObject().put("friend", userId))

    suspend fun newFriendCode(): Boolean = rpc("new_friend_code", JSONObject())

    suspend fun times(
        game: String,
        puzzleId: String,
    ): List<FriendTime> =
        background(emptyList()) {
            val token = auth.accessToken() ?: return@background emptyList()
            val me = userId(token) ?: return@background emptyList()
            val id = URLEncoder.encode(puzzleId, "UTF-8")
            val rows = select("results?select=user_id,time_ms,moves,hints,mistakes,retries&game=eq.$game&puzzle_id=eq.$id", token).orEmpty()
            val ids = rows.map { it.getString("user_id") }
            val names =
                if (ids.isEmpty()) {
                    emptyMap()
                } else {
                    select("profiles?select=user_id,display_name&user_id=in.(${ids.joinToString(",")})", token)
                        .orEmpty()
                        .associate { it.getString("user_id") to it.getString("display_name") }
                }
            rows
                .map { row ->
                    val userId = row.getString("user_id")
                    FriendTime(
                        userId = userId,
                        name = names[userId],
                        score = scoreOf(row),
                        isMe = userId == me,
                    )
                }.sortedWith { a, b -> Challenges.compare(game, a.score, b.score).coerceIn(-1, 1).toInt() }
        }

    suspend fun waiting(times: List<FriendTime>): List<String> {
        val played = times.map { it.userId }.toSet()
        return friends().filter { it.userId !in played }.map { it.name }
    }

    suspend fun board(
        game: String,
        date: String,
    ): List<Pair<String, FriendTime>> =
        background(emptyList()) {
            val token = auth.accessToken() ?: return@background emptyList()
            val me = userId(token) ?: return@background emptyList()
            val columns = "user_id,puzzle_id,time_ms,moves,hints,mistakes,retries"
            val rows = select("results?select=$columns&game=eq.$game&puzzle_id=like.daily*$date*", token).orEmpty()
            val names =
                select("profiles?select=user_id,display_name", token)
                    .orEmpty()
                    .associate { it.getString("user_id") to it.getString("display_name") }
            rows.map { row ->
                val userId = row.getString("user_id")
                row.getString("puzzle_id") to
                    FriendTime(
                        userId = userId,
                        name = names[userId],
                        score = scoreOf(row),
                        isMe = userId == me,
                    )
            }
        }

    private suspend fun addPendingFriend(token: String): Boolean {
        val code = store.pendingFriendCode() ?: return true
        val response =
            http.send(
                "POST",
                "${SupabaseConfig.URL}/rest/v1/rpc/add_friend",
                headers(token) + JSON,
                JSONObject().put("code", code).toString(),
            )
        if (response.ok) {
            store.setPendingFriendCode(null)
        }
        return response.ok
    }

    private fun resultsJson(dailies: List<FinishedDaily>): JSONArray {
        val body = JSONArray()
        dailies.forEach { daily ->
            body.put(
                JSONObject()
                    .put("game", daily.game)
                    .put("puzzle_id", daily.puzzleId)
                    .put("time_ms", maxOf(1L, daily.score.ms))
                    .put("moves", daily.score.moves ?: JSONObject.NULL)
                    .put("hints", daily.score.hints ?: JSONObject.NULL)
                    .put("mistakes", daily.score.mistakes ?: JSONObject.NULL)
                    .put("retries", daily.score.retries ?: JSONObject.NULL),
            )
        }
        return body
    }

    private fun scoreOf(row: JSONObject): Score =
        Score(
            row.getLong("time_ms"),
            row.optInt("moves").takeIf { !row.isNull("moves") },
            row.optInt("hints").takeIf { !row.isNull("hints") },
            row.optInt("mistakes").takeIf { !row.isNull("mistakes") },
            row.optInt("retries").takeIf { !row.isNull("retries") },
        )

    private suspend fun rpc(
        name: String,
        body: JSONObject,
    ): Boolean =
        background(false) {
            val token = auth.accessToken() ?: return@background false
            http.send("POST", "${SupabaseConfig.URL}/rest/v1/rpc/$name", headers(token) + JSON, body.toString()).ok
        }

    private fun select(
        path: String,
        token: String,
    ): List<JSONObject>? {
        val response = http.send("GET", "${SupabaseConfig.URL}/rest/v1/$path", headers(token), null)
        if (!response.ok) {
            return null
        }
        val array = JSONArray(response.body)
        return (0 until array.length()).map(array::getJSONObject)
    }

    private fun userId(token: String): String? {
        val response = http.send("GET", "${SupabaseConfig.URL}/auth/v1/user", headers(token), null)
        if (!response.ok) {
            return null
        }
        return JSONObject(response.body).optString("id").takeIf { it.isNotEmpty() }
    }

    private suspend fun <T> background(
        fallback: T,
        block: suspend CoroutineScope.() -> T,
    ): T =
        try {
            withContext(io, block)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fallback
        }

    private fun headers(token: String) = mapOf("apikey" to SupabaseConfig.KEY, "Authorization" to "Bearer $token")

    private companion object {
        val JSON = mapOf("Content-Type" to "application/json")
    }
}
