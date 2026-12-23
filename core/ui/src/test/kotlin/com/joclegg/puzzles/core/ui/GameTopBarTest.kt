package com.joclegg.puzzles.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
internal class GameTopBarTest(
    private val description: String,
    private val title: Int,
    private val status: Int,
    private val tools: Int,
    private val expected: TopBarFit,
) {
    @Test
    fun `given a title, status and tools when the bar is laid out then no text is squeezed beside the tools`() {
        // Act
        val fit = topBarFit(width = 350, back = 50, title = title, status = status, tools = tools, inset = 10)

        // Assert
        assertEquals(expected, fit)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun cases() =
            listOf(
                arrayOf<Any>("everything fits in one row", 100, 60, 200, TopBarFit(true, false, 100, 100)),
                arrayOf<Any>("a long title gets its own row", 250, 60, 250, TopBarFit(false, true, 300, 90)),
                arrayOf<Any>("a long status goes under the title", 250, 120, 250, TopBarFit(false, false, 300, 300)),
            )
    }
}
