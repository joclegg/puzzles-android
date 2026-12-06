package com.joclegg.puzzles.chess.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ChessColors(
    val light: Color,
    val dark: Color,
    val last: Color,
    val selected: Color,
    val hint: Color,
    val wrong: Color,
    val move: Color,
    val accent: Color,
)

private val Light =
    ChessColors(
        light = Color(0xFFEEDCB8),
        dark = Color(0xFFB58863),
        last = Color(0x99F2D45C),
        selected = Color(0xB38EC0FA),
        hint = Color(0xFF5AA9F5),
        wrong = Color(0xB3E05A4F),
        move = Color(0x661B1F25),
        accent = Color(0xFF4A7A52),
    )

private val Dark =
    ChessColors(
        light = Color(0xFFC9B28E),
        dark = Color(0xFF8A6648),
        last = Color(0x99C8A93A),
        selected = Color(0xB35F95D6),
        hint = Color(0xFF3F86D6),
        wrong = Color(0xB3C94A40),
        move = Color(0x990E1114),
        accent = Color(0xFF8CC296),
    )

val LocalChessColors = staticCompositionLocalOf { Light }

@Composable
fun ChessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors =
        if (darkTheme) {
            Dark
        } else {
            Light
        }
    CompositionLocalProvider(LocalChessColors provides colors, content = content)
}
