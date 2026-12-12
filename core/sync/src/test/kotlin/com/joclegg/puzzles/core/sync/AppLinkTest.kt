package com.joclegg.puzzles.core.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppLinkTest {
    @Test
    fun `given an app link to a result when it is read then it names the puzzle, the time and the friend`() {
        // Act
        val link =
            AppLink.parse(
                listOf("code-breaker", "play", "easy"),
                mapOf("d" to "2026-12-12", "t" to "167000", "m" to "5", "f" to "jo7k2q"),
            )

        // Assert
        assertEquals(
            AppLink.Puzzle(LinkChallenge("code-breaker", "easy", "2026-12-12", Score(167000, 5)), "JO7K2Q"),
            link,
        )
    }

    @Test
    fun `given an app link to an invite when it is read then it gives the friend code`() {
        // Act
        val link = AppLink.parse(listOf("friends", "jo7k2q"), emptyMap())

        // Assert
        assertEquals(AppLink.Invite("JO7K2Q"), link)
    }

    @Test
    fun `given a link with no date when it is read then it is not a puzzle`() {
        // Act
        val link = AppLink.parse(listOf("kakuro", "play", "8"), emptyMap())

        // Assert
        assertNull(link)
    }

    @Test
    fun `given a challenge when it is stored and read back then it is unchanged`() {
        // Arrange
        val challenge = LinkChallenge("kakuro", "8", "2026-12-12", Score(600000, null))

        // Act
        val read = LinkChallenge.fromJson(challenge.toJson())

        // Assert
        assertEquals(challenge, read)
    }
}
