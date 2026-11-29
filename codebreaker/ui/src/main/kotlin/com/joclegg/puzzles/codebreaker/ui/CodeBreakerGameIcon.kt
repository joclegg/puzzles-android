package com.joclegg.puzzles.codebreaker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CodeBreakerGameIcon(modifier: Modifier = Modifier) {
    val pegs = LocalCodeBreakerColors.current.pegs
    Column(modifier.size(56.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(listOf(0, 2), listOf(4, 3)).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { Box(Modifier.size(26.dp).background(pegs[it], CircleShape)) }
            }
        }
    }
}
