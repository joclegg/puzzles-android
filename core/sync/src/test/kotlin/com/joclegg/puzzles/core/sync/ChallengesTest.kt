package com.joclegg.puzzles.core.sync

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ChallengesTest {
    @Test
    fun `given a friend with only a time when ranked then missing retries, hints and mistakes count as none`() {
        // Arrange
        val timeOnly = Score(87000, null)
        val withHint = Score(71000, null, hints = 1, mistakes = 0, retries = 0)
        val slower = Score(90000, null, hints = 0, mistakes = 0, retries = 0)

        // Act
        val againstHint = Challenges.compare("sudoku", timeOnly, withHint)
        val againstSlower = Challenges.compare("sudoku", timeOnly, slower)

        // Assert
        assertTrue(againstHint < 0)
        assertTrue(againstSlower < 0)
    }

    @Test
    fun `given a result when its link is made then it matches the web link`() {
        // Act
        val link = Challenges.link("codeBreaker", "easy", "2026-12-12", Score(167000, 5), "JO7K2Q")

        // Assert
        assertEquals("https://puzzles.joclegg.dev/open/code-breaker/play/easy?d=2026-12-12&t=167000&m=5&f=JO7K2Q", link)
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
        assertEquals(
            listOf(FinishedDaily("fiveLetters", "daily_2026-12-12", "2026-12-12", "today", Score(60000, 3, retries = 0), 61000)),
            dailies,
        )
    }

    @Test
    fun `given a Five Letters Daily puzzle 2 win when dailies are found then it is the Daily 2 play for that day`() {
        // Arrange
        val save =
            JSONObject()
                .put("wordId", "daily2_2026-12-12")
                .put("status", "won")
                .put("guesses", JSONArray(listOf("a", "b")))
                .put("startedAt", 1000L)
                .put("finishedAt", 31000L)

        // Act
        val dailies = Challenges.finishedDailies("fiveLetters", listOf(save))

        // Assert
        assertEquals(
            listOf(FinishedDaily("fiveLetters", "daily2_2026-12-12", "2026-12-12", "daily_2", Score(30000, 2, retries = 0), 31000)),
            dailies,
        )
        assertEquals("Daily 2", Challenges.playLabel("fiveLetters", "daily_2"))
    }

    @Test
    fun `given a Code Breaker win when dailies are found then it scores by guesses`() {
        // Arrange
        val save =
            JSONObject()
                .put("puzzleId", "daily_2026-12-12_easy")
                .put("status", "solved")
                .put("changes", "1234,5612,3456;2")
                .put("elapsedMs", 90000L)
                .put("startedAt", 1000L)
                .put("finishedAt", 91000L)

        // Act
        val dailies = Challenges.finishedDailies("codeBreaker", listOf(save))

        // Assert
        assertEquals(listOf(Score(90000, 3, retries = 0)), dailies.map { it.score })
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

    @Test
    fun `given moves hints and mistakes when details are written then each is counted`() {
        // Arrange
        val score = Score(60000, 12, 1, 2)

        // Act
        val details = Challenges.scoreDetails("sudoku", score)

        // Assert
        assertEquals("12 moves · 1 hint · 2 mistakes", details)
    }

    @Test
    fun `given Code Breaker attempts and no hints when details are written then there are none`() {
        // Arrange
        val score = Score(60000, 4, 0, null)

        // Act
        val details = Challenges.scoreDetails("codeBreaker", score)

        // Assert
        assertEquals("", details)
    }

    @Test
    fun `given Mines losses before the win when dailies are found then they count as retries`() {
        // Arrange
        val saves =
            listOf(10L, 20L).map { JSONObject().put("puzzleId", "daily_2026-12-12_easy").put("status", "lost").put("finishedAt", it) } +
                JSONObject()
                    .put("puzzleId", "daily_2026-12-12_easy")
                    .put("status", "solved")
                    .put("elapsedMs", 5000L)
                    .put("finishedAt", 30L)

        // Act
        val dailies = Challenges.finishedDailies("mines", saves)

        // Assert
        assertEquals(listOf(2), dailies.map { it.score.retries })
    }

    @Test
    fun `given fewer retries but a slower time when scores are compared then fewer retries rank first`() {
        // Arrange
        val mine = Score(90000, null, retries = 0)
        val theirs = Score(30000, null, retries = 1)

        // Act
        val order = Challenges.compare("mines", mine, theirs)

        // Assert
        assertTrue(order < 0)
    }

    @Test
    fun `given fewer hints but a slower time when scores are compared then fewer hints rank first`() {
        // Arrange
        val mine = Score(90000, null, hints = 0, mistakes = 3)
        val theirs = Score(30000, null, hints = 1, mistakes = 0)

        // Act
        val order = Challenges.compare("sudoku", mine, theirs)

        // Assert
        assertTrue(order < 0)
    }

    @Test
    fun `given Slide Out moves when scores are compared then fewer moves win`() {
        // Arrange
        val mine = Score(90000, 10)
        val theirs = Score(30000, 12)

        // Act
        val gap = Challenges.scoreGap("slideOut", mine, theirs)

        // Assert
        assertEquals(ScoreGap(-2, "2 moves"), gap)
    }

    @Test
    fun `given Two Tone board sizes when the board is built then the tabs go by size`() {
        // Arrange
        val time = FriendTime("me", "me", Score(1000, null), true)
        val rows = listOf("10", "6", "14", "8").map { "daily_2026-12-12_$it" to time }

        // Act
        val tabs = Challenges.boardTabs("twoTone", rows)

        // Assert
        assertEquals(listOf("6", "8", "10", "14"), tabs.map { it.play })
    }

    @Test
    fun `given every sudoku mode when the board is built then classic, killer, hex and killer hex go in difficulty order`() {
        // Arrange
        val time = FriendTime("me", "me", Score(1000, null), true)
        val plays =
            listOf(
                "killer_hex_easy",
                "hex_hard",
                "killer_evil",
                "classic_expert",
                "hex_easy",
                "killer_beginner",
                "classic_fast",
                "killer_hex_medium",
                "classic_easy",
            )

        // Act
        val tabs = Challenges.boardTabs("sudoku", plays.map { "daily_$it:2026-12-12" to time })

        // Assert
        assertEquals(
            listOf(
                "classic_fast",
                "classic_easy",
                "classic_expert",
                "killer_beginner",
                "killer_evil",
                "hex_easy",
                "hex_hard",
                "killer_hex_easy",
                "killer_hex_medium",
            ),
            tabs.map { it.play },
        )
    }

    @Test
    fun `given square and hex boards when the board is built then hex comes last, each in difficulty order`() {
        // Arrange
        val time = FriendTime("me", "me", Score(1000, null), true)

        fun plays(
            game: String,
            list: List<String>,
        ) = Challenges.boardTabs(game, list.map { "daily_2026-12-12_$it" to time }).map { it.play }

        // Act
        val twoTone = plays("twoTone", listOf("9", "6", "5", "10", "7", "4"))
        val sightlines = plays("sightlines", listOf("12", "7", "10", "11", "5"))
        val mines = plays("mines", listOf("hexhard", "hard", "hex", "easy", "hexeasy", "medium"))

        // Assert
        assertEquals(listOf("4", "6", "10", "5", "7", "9"), twoTone)
        assertEquals(listOf("5", "7", "11", "10", "12"), sightlines)
        assertEquals(listOf("easy", "medium", "hard", "hexeasy", "hex", "hexhard"), mines)
    }

    @Test
    fun `given every level of each game when the board is built then the tabs go in difficulty order`() {
        // Arrange
        val time = FriendTime("me", "me", Score(1000, null), true)
        val levels =
            mapOf(
                "twoTone" to listOf("4", "6", "8", "10", "12", "5", "7", "9"),
                "sightlines" to listOf("4", "5", "6", "7", "8", "9", "11", "10", "12"),
                "kakuro" to listOf("6", "8", "10", "12", "5", "7", "9"),
                "crossword" to listOf("11", "13", "15", "4", "5", "6"),
                "mines" to listOf("easy", "medium", "hard", "hexeasy", "hex", "hexhard"),
                "wordWheel" to listOf("five", "six", "seven"),
                "slideOut" to listOf("beginner", "easy", "medium", "hard", "expert"),
                "chess" to listOf("beginner", "easy", "medium", "hard", "expert"),
                "codeBreaker" to listOf("easy", "medium", "hard"),
            )

        // Act
        val tabs =
            levels.mapValues { (game, plays) ->
                Challenges.boardTabs(game, plays.sorted().map { "daily_2026-12-12_$it" to time }).map { it.play }
            }

        // Assert
        assertEquals(levels, tabs)
    }

    @Test
    fun `given a day of friends' sudoku times when the board is built then each difficulty is a tab ranked by time`() {
        // Arrange
        fun time(
            user: String,
            ms: Long,
        ) = FriendTime(user, user, Score(ms, null), user == "me")
        val rows =
            listOf(
                "daily_classic_hard:2026-12-12" to time("me", 9000),
                "daily_classic_easy:2026-12-12" to time("me", 5000),
                "daily_classic_easy:2026-12-12" to time("ann", 4000),
                "practice_12" to time("bob", 1000),
            )

        // Act
        val tabs = Challenges.boardTabs("sudoku", rows)

        // Assert
        assertEquals(
            listOf(
                BoardTab("classic_easy", "Classic easy", listOf(time("ann", 4000), time("me", 5000))),
                BoardTab("classic_hard", "Classic hard", listOf(time("me", 9000))),
            ),
            tabs,
        )
    }

    @Test
    fun `given a daily not yet played when it is shared then the link has no time`() {
        // Act
        val text = Challenges.dailyShare("Can you beat me at this puzzle?", "kakuro", "8", "2026-12-12", "JO7K2Q")

        // Assert
        assertEquals(
            "Can you beat me at this puzzle?\nhttps://puzzles.joclegg.dev/open/kakuro/play/8?d=2026-12-12&f=JO7K2Q",
            text,
        )
    }

    @Test
    fun `given hex dailies when their board tabs are named then they say Hex`() {
        // Arrange
        val plays =
            listOf(
                "twoTone" to "9",
                "sightlines" to "11",
                "kakuro" to "7",
                "mines" to "hexeasy",
                "sudoku" to "killer_hex_easy",
                "twoTone" to "8",
                "crossword" to "4",
                "crossword" to "15",
            )

        // Act
        val labels = plays.map { (game, play) -> Challenges.playLabel(game, play) }

        // Assert
        assertEquals(listOf("Hex hard", "Hex easy", "Hex medium", "Hex easy", "Killer hex easy", "8", "Hex easy", "15"), labels)
    }

    @Test
    fun `given a Killer hex Sudoku daily when its play is read then it is found`() {
        // Act
        val play = Challenges.dailyPlay("daily_killer_hex_easy:2026-12-12")

        // Assert
        assertEquals(DailyPlay("2026-12-12", "killer_hex_easy"), play)
    }
}
