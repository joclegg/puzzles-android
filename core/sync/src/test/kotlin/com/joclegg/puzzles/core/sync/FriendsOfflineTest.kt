package com.joclegg.puzzles.core.sync

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class FriendsOfflineTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val store by lazy {
        SyncStore(PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("sync.preferences_pb") })
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `given no connection when friends are loaded then every call returns nothing instead of throwing`() =
        runBlocking {
            // Arrange
            store.setSession(SESSION)
            val offline = Http { _, _, _, _ -> throw IOException("offline") }
            val friends = Friends(SupabaseAuth(store, http = offline, now = { NOW }), store, http = offline)

            // Act
            val times = friends.times("codeBreaker", "daily-2026-12-13")
            val board = friends.board("codeBreaker", "2026-12-13")
            val list = friends.friends()
            val profile = friends.profile()
            val pushed = friends.pushResults(emptyList())
            val saved = friends.saveName("Jo")

            // Assert
            assertEquals(emptyList<FriendTime>(), times)
            assertEquals(emptyList<Pair<String, FriendTime>>(), board)
            assertEquals(emptyList<Friend>(), list)
            assertNull(profile)
            assertFalse(saved)
            assertEquals(true, pushed)
        }

    @Test
    fun `given the server sends a broken reply when friends' times are loaded then it returns nothing instead of throwing`() =
        runBlocking {
            // Arrange
            store.setSession(SESSION)
            val broken = Http { _, _, _, _ -> HttpResponse(200, "<html>") }
            val friends = Friends(SupabaseAuth(store, http = broken, now = { NOW }), store, http = broken)

            // Act
            val times = friends.times("codeBreaker", "daily-2026-12-13")

            // Assert
            assertEquals(emptyList<FriendTime>(), times)
        }

    private companion object {
        const val NOW = 1_000_000L
        val SESSION = Session("access", "refresh", NOW + 3_600_000L, "player@example.com")
    }
}
