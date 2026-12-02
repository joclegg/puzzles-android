package com.joclegg.puzzles.codebreaker.feature.settings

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
import com.joclegg.puzzles.codebreaker.core.data.Settings
import com.joclegg.puzzles.codebreaker.core.data.Toggle
import com.joclegg.puzzles.codebreaker.feature.R
import com.joclegg.puzzles.core.ui.BackButton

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
                ToggleRow(
                    settings,
                    Toggle.SHOW_COLOUR_NUMBERS,
                    onToggle,
                    stringResource(R.string.number_the_colours),
                    detail = stringResource(R.string.show_a_number_on_each_peg),
                )
                Text(stringResource(R.string.entering_colours), style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !settings.colourFirst,
                        onClick = { onToggle(Toggle.COLOUR_FIRST, false) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("setting_fill_from_left"),
                        icon = {},
                    ) {
                        Text(stringResource(R.string.fill_from_left))
                    }
                    SegmentedButton(
                        selected = settings.colourFirst,
                        onClick = { onToggle(Toggle.COLOUR_FIRST, true) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("setting_colour_first"),
                        icon = {},
                    ) {
                        Text(stringResource(R.string.colour_first))
                    }
                }
                Text(
                    if (settings.colourFirst) {
                        stringResource(R.string.colour_first_detail)
                    } else {
                        stringResource(R.string.fill_from_left_detail)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    stringResource(R.string.show_the_code),
                    detail = stringResource(R.string.offer_show_the_code_in_the_game_menu),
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
