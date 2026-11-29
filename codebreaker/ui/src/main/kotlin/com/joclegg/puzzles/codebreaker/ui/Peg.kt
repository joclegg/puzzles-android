package com.joclegg.puzzles.codebreaker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Peg(
    colour: Int?,
    showNumber: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    highlighted: Boolean = false,
) {
    val colors = LocalCodeBreakerColors.current
    Box(
        modifier
            .size(size)
            .background(colour?.let { colors.pegs[it] } ?: colors.slot, CircleShape)
            .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape)
            .then(
                if (highlighted) {
                    Modifier.border(2.dp, colors.hint, CircleShape)
                } else {
                    Modifier
                },
            ).semantics { contentDescription = colour?.let { COLOUR_NAMES[it] } ?: "Empty" },
    ) {
        if (showNumber && colour != null) {
            Text(
                "${colour + 1}",
                color = Color.Black.copy(alpha = 0.7f),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}
