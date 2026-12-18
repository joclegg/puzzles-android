package com.joclegg.puzzles.twotone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.joclegg.puzzles.twotone.engine.Tile

private val PickerShape = RoundedCornerShape(10.dp)

@Composable
fun ColourPicker(
    colour: Tile,
    onColourClick: (Tile) -> Unit,
    modifier: Modifier = Modifier,
    hex: Boolean = false,
) {
    val colors = LocalTwoToneColors.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        listOf(
            Tile.RED to colors.red to stringResource(R.string.red),
            Tile.BLUE to colors.blue to stringResource(R.string.blue),
            Tile.YELLOW to colors.yellow to stringResource(R.string.yellow),
        ).take(choices(hex)).forEach { (choice, name) ->
            val (option, fill) = choice
            val picked = option == colour
            Box(
                Modifier
                    .size(56.dp)
                    .clip(PickerShape)
                    .background(fill)
                    .then(
                        if (picked) {
                            Modifier.border(3.dp, MaterialTheme.colorScheme.primary, PickerShape)
                        } else {
                            Modifier
                        },
                    ).clickable { onColourClick(option) }
                    .testTag("colour_${option.name.lowercase()}")
                    .semantics {
                        selected = picked
                        contentDescription = name
                    },
            )
        }
    }
}

private const val HEX_CHOICES = 3
private const val SQUARE_CHOICES = 2

private fun choices(hex: Boolean) =
    if (hex) {
        HEX_CHOICES
    } else {
        SQUARE_CHOICES
    }
