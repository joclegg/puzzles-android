package com.joclegg.puzzles.twotone.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TwoToneColors(
    val emptyTile: Color,
    val red: Color,
    val redEdge: Color,
    val blue: Color,
    val blueEdge: Color,
    val yellow: Color,
    val yellowEdge: Color,
    val broken: Color,
    val hintLine: Color,
    val hintTarget: Color,
    val accent: Color,
)

private val LightTiles =
    TwoToneColors(
        emptyTile = Color(0xFFE6E9EE),
        red = Color(0xFFE0603F),
        redEdge = Color(0xFFB54A30),
        blue = Color(0xFF34A7C8),
        blueEdge = Color(0xFF2785A0),
        yellow = Color(0xFFE8B931),
        yellowEdge = Color(0xFFB88F1C),
        broken = Color(0xFF14181F),
        hintLine = Color(0xFFE5F0FE),
        hintTarget = Color(0xFF1565D8),
        accent = Color(0xFFE0603F),
    )

private val DarkTiles =
    TwoToneColors(
        emptyTile = Color(0xFF2A2E35),
        red = Color(0xFFD5583A),
        redEdge = Color(0xFFA6432C),
        blue = Color(0xFF2E9EBE),
        blueEdge = Color(0xFF227A93),
        yellow = Color(0xFFD9AB2A),
        yellowEdge = Color(0xFFA8821B),
        broken = Color(0xFFF1F3F6),
        hintLine = Color(0xFF1A2B40),
        hintTarget = Color(0xFF7DB5FF),
        accent = Color(0xFFEC7F62),
    )

val LocalTwoToneColors = staticCompositionLocalOf { LightTiles }

@Composable
fun TwoToneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tiles =
        if (darkTheme) {
            DarkTiles
        } else {
            LightTiles
        }
    CompositionLocalProvider(LocalTwoToneColors provides tiles, content = content)
}
