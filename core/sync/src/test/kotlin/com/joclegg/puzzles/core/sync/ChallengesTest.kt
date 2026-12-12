package com.joclegg.puzzles.core.sync

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ChallengesTest {
    @Test
    fun `given a result when its link is made then it matches the web link`() {
        // Act
        val link = Challenges.link("codeBreaker", "easy", "2026-12-12", Score(167000, 5), "JO7K2Q")

        // Assert
        assertEquals("https://joclegg.github.io/puzzles-web/#/code-breaker/play/easy?d=2026-12-12&t=167000&m=5&f=JO7K2Q", link)
    }

    @Test
    fun `given each kind of daily id when it is read then the date and play match the web`() {
        // Act
        val plays =
            listOf("daily_classic_easy:2026-12-12", "daily_2026-12-12_8", "daily_2026-12-12_EASY", "daily_2026-12-12")
                .map(Challenges::dailyPlay)

        // Assert
        assertEquals(
            listOf(
                DailyPlay("2026-12-12", "classic_easy"),
                DailyPlay("2026-12-12", "8"),
                DailyPlay("2026-12-12", "easy"),
                DailyPlay("2026-12-12", "today"),
            ),
            plays,
        )
    }

    @Test
    fun `given a Five Letters win when dailies are found then it scores by guesses`() {
        // Arrange
        val save =
            JSONObject()
                .put("wordId", "daily_2026-12-12")
                .put("status", "won")
                .put("guesses", JSONArray(listOf("a", "b", "c")))
                .put("startedAt", 1000L)
                .put("finishedAt", 61000L)

        // Act
        val dailies = Challenges.finishedDailies("fiveLetters", listOf(save))

        // Assert
        assertEquals(listOf(FinishedDaily("fiveLetters", "daily_2026-12-12", "2026-12-12", "today", Score(60000, 3), 61000)), dailies)
    }

    @Test
    fun `given the last game was not a daily when the last daily is found then there is none`() {
        // Arrange
        val daily =
            JSONObject()
                .put("puzzleId", "daily_2026-12-12_8")
                .put("status", "solved")
                .put("elapsedMs", 5000)
                .put("finishedAt", 10)
        val other =
            JSONObject()
                .put("puzzleId", "p1")
                .put("status", "solved")
                .put("elapsedMs", 5000)
                .put("finishedAt", 20)

        // Act
        val last = Challenges.lastGameDaily("kakuro", listOf(daily, other))

        // Assert
        assertNull(last)
    }

    @Test
    fun `given moves score first when two results are compared then fewer moves wins`() {
        // Act
        val order = Challenges.compare("fiveLetters", Score(300000, 3), Score(60000, 4))

        // Assert
        assertEquals(-1L, order)
    }
}
