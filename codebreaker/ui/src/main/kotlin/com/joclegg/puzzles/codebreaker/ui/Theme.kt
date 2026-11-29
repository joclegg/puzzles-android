package com.joclegg.puzzles.codebreaker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class CodeBreakerColors(
    val board: Color,
    val slot: Color,
    val exact: Color,
    val partial: Color,
    val hint: Color,
    val pegs: List<Color>,
    val accent: Color,
)

private val LightPegs =
    CodeBreakerColors(
        board = Color(0xFFE8EBF0),
        slot = Color(0xFFCFD5DE),
        exact = Color(0xFF1B1F25),
        partial = Color(0xFF1B1F25),
        hint = Color(0xFFF5D76E),
        pegs =
            listOf(
                Color(0xFFE53935),
                Color(0xFFFB8C00),
                Color(0xFFFDD835),
                Color(0xFF43A047),
                Color(0xFF1E88E5),
                Color(0xFF8E24AA),
                Color(0xFFEC6FB0),
                Color(0xFFF5F5F5),
            ),
        accent = Color(0xFFB8467A),
    )

private val DarkPegs =
    CodeBreakerColors(
        board = Color(0xFF1B1F25),
        slot = Color(0xFF2F353E),
        exact = Color(0xFFF1F3F6),
        partial = Color(0xFFF1F3F6),
        hint = Color(0xFF7A6420),
        pegs =
            listOf(
                Color(0xFFEF5350),
                Color(0xFFFFA726),
                Color(0xFFFFEE58),
                Color(0xFF66BB6A),
                Color(0xFF42A5F5),
                Color(0xFFAB47BC),
                Color(0xFFF48FB1),
                Color(0xFFE0E0E0),
            ),
        accent = Color(0xFFEF8FBB),
    )

val LocalCodeBreakerColors = staticCompositionLocalOf { LightPegs }

@Composable
fun CodeBreakerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val pegs =
        if (darkTheme) {
            DarkPegs
        } else {
            LightPegs
        }
    CompositionLocalProvider(LocalCodeBreakerColors provides pegs, content = content)
}
