package com.joclegg.puzzles.mines.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MinesGameIcon(modifier: Modifier = Modifier) {
    val colors = LocalMinesColors.current
    Column(modifier.size(56.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Number(1)
            Box(Modifier.size(26.dp).background(colors.hidden, RoundedCornerShape(5.dp))) {
                Icon(MinesIcons.Flag, null, tint = colors.flag, modifier = Modifier.size(16.dp).align(Alignment.Center))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Number(2)
            Box(Modifier.size(26.dp).background(colors.hidden, RoundedCornerShape(5.dp)))
        }
    }
}

@Composable
private fun Number(
    value: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMinesColors.current
    Box(modifier.size(26.dp).background(colors.open, RoundedCornerShape(5.dp))) {
        Text(
            "$value",
            color = colors.numbers[value - 1],
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
