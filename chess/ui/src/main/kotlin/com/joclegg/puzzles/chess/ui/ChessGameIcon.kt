package com.joclegg.puzzles.chess.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable
fun ChessGameIcon(modifier: Modifier = Modifier) {
    val colors = LocalChessColors.current
    Column(modifier.size(56.dp).clip(RoundedCornerShape(8.dp))) {
        Row {
            Box(Modifier.size(28.dp).background(colors.light))
            Box(Modifier.size(28.dp).background(colors.dark)) {
                Image(painterResource(R.drawable.chess_piece_black_knight), null, Modifier.padding(2.dp))
            }
        }
        Row {
            Box(Modifier.size(28.dp).background(colors.dark)) {
                Image(painterResource(R.drawable.chess_piece_white_knight), null, Modifier.padding(2.dp))
            }
            Box(Modifier.size(28.dp).background(colors.light))
        }
    }
}
