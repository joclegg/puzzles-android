package com.joclegg.puzzles.mines.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class MinesColors(
    val hidden: Color,
    val hiddenEdge: Color,
    val open: Color,
    val line: Color,
    val mine: Color,
    val exploded: Color,
    val flag: Color,
    val hint: Color,
    val wrong: Color,
    val numbers: List<Color>,
    val accent: Color,
    val notes: List<Color>,
)

private val LightCells =
    MinesColors(
        hidden = Color(0xFFB9C3D1),
        hiddenEdge = Color(0xFF9AA5B5),
        open = Color(0xFFEEF1F5),
        line = Color(0xFFD3D9E1),
        mine = Color(0xFF1B1F25),
        exploded = Color(0xFFE53935),
        flag = Color(0xFFD84315),
        hint = Color(0xFF8EC0FA),
        wrong = Color(0xFFD32F2F),
        numbers =
            listOf(
                Color(0xFF1E63C4),
                Color(0xFF2E7D32),
                Color(0xFFC62828),
                Color(0xFF283593),
                Color(0xFF8D2C0E),
                Color(0xFF00838F),
                Color(0xFF1B1F25),
                Color(0xFF616161),
            ),
        accent = Color(0xFF5B7083),
        notes =
            listOf(
                Color(0xFFE53935),
                Color(0xFF1E88E5),
                Color(0xFF43A047),
                Color(0xFFFFB300),
                Color(0xFF8E24AA),
            ),
    )

private val DarkCells =
    MinesColors(
        hidden = Color(0xFF3A414C),
        hiddenEdge = Color(0xFF4B5361),
        open = Color(0xFF1B1F25),
        line = Color(0xFF2A3039),
        mine = Color(0xFFE9ECF1),
        exploded = Color(0xFFC62828),
        flag = Color(0xFFFF7043),
        hint = Color(0xFF2F5F99),
        wrong = Color(0xFFFF6B6B),
        numbers =
            listOf(
                Color(0xFF7DB5FF),
                Color(0xFF81C784),
                Color(0xFFFF8A80),
                Color(0xFFB39DDB),
                Color(0xFFFFAB91),
                Color(0xFF80DEEA),
                Color(0xFFE9ECF1),
                Color(0xFFBDBDBD),
            ),
        accent = Color(0xFF9FB4C8),
        notes =
            listOf(
                Color(0xFFFF6B6B),
                Color(0xFF64B5F6),
                Color(0xFF81C784),
                Color(0xFFFFD54F),
                Color(0xFFCE93D8),
            ),
    )

val LocalMinesColors = staticCompositionLocalOf { LightCells }

@Composable
fun MinesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val cells =
        if (darkTheme) {
            DarkCells
        } else {
            LightCells
        }
    CompositionLocalProvider(LocalMinesColors provides cells, content = content)
}
