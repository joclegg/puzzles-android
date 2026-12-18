package com.joclegg.puzzles.mines.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.joclegg.puzzles.core.ui.BackButton
import com.joclegg.puzzles.core.ui.minesText
import com.joclegg.puzzles.mines.core.data.Settings
import com.joclegg.puzzles.mines.core.data.Toggle
import com.joclegg.puzzles.mines.feature.R

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(settings, viewModel::onToggle, onBack, modifier)
}

@Composable
fun SettingsScreen(
    settings: Settings,
    onToggle: (Toggle, Boolean) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
            }
        }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.tapping), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.tap_a_cell))
                Choice(
                    options = TapCell.entries,
                    selected =
                        if (settings.tapToFlag) {
                            TapCell.FLAG
                        } else {
                            TapCell.OPEN
                        },
                    label = { stringResource(it.label) },
                    tag = { "tap_cell_${it.name.lowercase()}" },
                    onSelect = { onToggle(Toggle.TAP_TO_FLAG, it == TapCell.FLAG) },
                )
                Hint(
                    stringResource(
                        if (settings.tapToFlag) {
                            R.string.tap_a_cell_to_flag_it
                        } else {
                            R.string.tap_a_cell_to_open_it
                        },
                    ),
                )
                Text(stringResource(R.string.tap_a_number))
                val tapNumber =
                    when {
                        !settings.flagFromNumber -> TapNumber.OFF
                        settings.flagHighlight -> TapNumber.HIGHLIGHT
                        else -> TapNumber.FLAG
                    }
                Choice(
                    options = TapNumber.entries,
                    selected = tapNumber,
                    label = { stringResource(it.label) },
                    tag = { "tap_number_${it.name.lowercase()}" },
                    onSelect = {
                        onToggle(Toggle.FLAG_FROM_NUMBER, it != TapNumber.OFF)
                        onToggle(Toggle.FLAG_HIGHLIGHT, it != TapNumber.FLAG)
                    },
                )
                Hint(
                    minesText(
                        stringResource(
                            when (tapNumber) {
                                TapNumber.OFF -> R.string.tapping_a_number_does_not_place_flags
                                TapNumber.FLAG -> R.string.tap_a_number_then_a_cell_next_to_it
                                TapNumber.HIGHLIGHT -> R.string.tap_a_number_and_the_cells_light_up
                            },
                        ),
                    ),
                )
            }
        }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.more), style = MaterialTheme.typography.titleLarge)
                ToggleRow(
                    settings,
                    Toggle.NOTES,
                    onToggle,
                    stringResource(R.string.notes),
                    detail = minesText(stringResource(R.string.show_a_notes_button)),
                )
                ToggleRow(
                    settings,
                    Toggle.SHOW_FLAG_BUTTON,
                    onToggle,
                    stringResource(R.string.flag_button),
                    detail = stringResource(R.string.show_the_flag_mode_button),
                )
                ToggleRow(
                    settings,
                    Toggle.HOLD_TO_FLAG,
                    onToggle,
                    stringResource(R.string.hold_to_flag),
                    detail = stringResource(R.string.long_press_a_cell_to_place_a_flag),
                )
                ToggleRow(
                    settings,
                    Toggle.CHORD_OPEN,
                    onToggle,
                    stringResource(R.string.open_around_a_number),
                    detail = minesText(stringResource(R.string.tap_a_number_whose_mines_are_all_flagged)),
                )
                ToggleRow(settings, Toggle.SHOW_TIMER, onToggle, stringResource(R.string.show_the_timer))
                ToggleRow(
                    settings,
                    Toggle.SHOW_HINTS,
                    onToggle,
                    stringResource(R.string.hints),
                    detail = stringResource(R.string.show_the_hint_button),
                )
                ToggleRow(
                    settings,
                    Toggle.SHOW_TUTORIAL,
                    onToggle,
                    stringResource(R.string.how_to_play),
                    detail = stringResource(R.string.show_the_button_with_the_rules_and_a),
                )
                ToggleRow(
                    settings,
                    Toggle.ALLOW_REVEAL,
                    onToggle,
                    minesText(stringResource(R.string.show_the_mines)),
                    detail = minesText(stringResource(R.string.offer_show_the_mines_in_the_game_menu)),
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    settings: Settings,
    toggle: Toggle,
    onToggle: (Toggle, Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = toggle.read(settings),
            onCheckedChange = { onToggle(toggle, it) },
            modifier = Modifier.testTag("setting_${toggle.name.lowercase()}"),
        )
    }
}

private enum class TapCell(
    val label: Int,
) {
    OPEN(R.string.tap_open),
    FLAG(R.string.tap_flag),
}

private enum class TapNumber(
    val label: Int,
) {
    OFF(R.string.tap_number_off),
    FLAG(R.string.tap_number_flag),
    HIGHLIGHT(R.string.tap_number_highlight),
}

@Composable
private fun <T> Choice(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    tag: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = selected == option,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                modifier = Modifier.testTag(tag(option)),
                icon = {},
            ) { Text(label(option), maxLines = 2) }
        }
    }
}

@Composable
private fun Hint(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}
