package com.joclegg.puzzles.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    tag: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: (T) -> ImageVector? = { null },
) {
    val colors = SegmentedButtonDefaults.colors()
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy((-1).dp)) {
        options.forEachIndexed { index, option ->
            val chosen = option == selected
            Surface(
                selected = chosen,
                onClick = { onSelect(option) },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton }.testTag(tag(option)),
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                color =
                    if (chosen) {
                        colors.activeContainerColor
                    } else {
                        colors.inactiveContainerColor
                    },
                contentColor =
                    if (chosen) {
                        colors.activeContentColor
                    } else {
                        colors.inactiveContentColor
                    },
                border = BorderStroke(1.dp, colors.activeBorderColor),
            ) {
                Row(
                    Modifier.heightIn(min = 40.dp).padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    icon(option)?.let {
                        Icon(it, contentDescription = null, modifier = Modifier.size(SegmentedButtonDefaults.IconSize))
                    }
                    FittedText(label(option), MaterialTheme.typography.labelLarge, Modifier.weight(1f, fill = false))
                }
            }
        }
    }
}
