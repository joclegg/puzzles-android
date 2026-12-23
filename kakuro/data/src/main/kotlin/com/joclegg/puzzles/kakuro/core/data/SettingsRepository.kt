package com.joclegg.puzzles.kakuro.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.joclegg.puzzles.core.data.CombinationOrder
import com.joclegg.puzzles.kakuro.engine.InputMode
import com.joclegg.puzzles.kakuro.engine.MistakeCheck
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class HintStyle { POINT, FILL }

enum class Toggle(
    val read: (Settings) -> Boolean,
    val default: Boolean = false,
) {
    SHOW_MISTAKE_COUNT(Settings::showMistakeCount, default = true),
    AUTO_REMOVE_NOTES(Settings::autoRemoveNotes, default = true),
    HIGHLIGHT_RUNS(Settings::highlightRuns, default = true),
    SHOW_TIMER(Settings::showTimer, default = true),
    SHOW_COMBINATIONS(Settings::showCombinations),
    GREY_USED_DIGITS(Settings::greyUsedDigits, default = true),
    SHOW_HINTS(Settings::showHints, default = true),
    SHOW_TUTORIAL(Settings::showTutorial, default = true),
    ALLOW_REVEAL(Settings::allowReveal, default = true),
}

data class Settings(
    val inputMode: InputMode = InputMode.CELL_FIRST,
    val mistakeCheck: MistakeCheck = MistakeCheck.SHOW_WRONG,
    val showMistakeCount: Boolean = true,
    val autoRemoveNotes: Boolean = true,
    val highlightRuns: Boolean = true,
    val showTimer: Boolean = true,
    val showCombinations: Boolean = false,
    val combinationOrder: CombinationOrder = CombinationOrder.INCREASING,
    val greyUsedDigits: Boolean = true,
    val showHints: Boolean = true,
    val showTutorial: Boolean = true,
    val allowReveal: Boolean = true,
    val hintStyle: HintStyle = HintStyle.POINT,
)

class SettingsRepository(
    private val store: DataStore<Preferences>,
) {
    val settings: Flow<Settings> =
        store.data.map { prefs ->
            fun on(toggle: Toggle) = prefs[toggle.key] ?: toggle.default
            Settings(
                inputMode = prefs[INPUT_MODE]?.let { saved -> InputMode.entries.find { it.name == saved } } ?: InputMode.CELL_FIRST,
                mistakeCheck =
                    prefs[MISTAKE_CHECK]?.let { saved -> MistakeCheck.entries.find { it.name == saved } } ?: MistakeCheck.SHOW_WRONG,
                showMistakeCount = on(Toggle.SHOW_MISTAKE_COUNT),
                autoRemoveNotes = on(Toggle.AUTO_REMOVE_NOTES),
                highlightRuns = on(Toggle.HIGHLIGHT_RUNS),
                showTimer = on(Toggle.SHOW_TIMER),
                showCombinations = on(Toggle.SHOW_COMBINATIONS),
                combinationOrder =
                    prefs[COMBINATION_ORDER]?.let { saved -> CombinationOrder.entries.find { it.name == saved } }
                        ?: CombinationOrder.INCREASING,
                greyUsedDigits = on(Toggle.GREY_USED_DIGITS),
                showHints = on(Toggle.SHOW_HINTS),
                showTutorial = on(Toggle.SHOW_TUTORIAL),
                allowReveal = on(Toggle.ALLOW_REVEAL),
                hintStyle = prefs[HINT_STYLE]?.let { saved -> HintStyle.entries.find { it.name == saved } } ?: HintStyle.POINT,
            )
        }

    suspend fun setInputMode(mode: InputMode) {
        store.edit { it[INPUT_MODE] = mode.name }
    }

    suspend fun setMistakeCheck(level: MistakeCheck) {
        store.edit { it[MISTAKE_CHECK] = level.name }
    }

    suspend fun setCombinationOrder(order: CombinationOrder) {
        store.edit { it[COMBINATION_ORDER] = order.name }
    }

    suspend fun setHintStyle(style: HintStyle) {
        store.edit { it[HINT_STYLE] = style.name }
    }

    suspend fun keepLegacyDefaults() {
        store.edit { prefs ->
            LEGACY_TOGGLES.filter { it.key !in prefs }.forEach { prefs[it.key] = true }
            if (MISTAKE_CHECK !in prefs) {
                prefs[MISTAKE_CHECK] = MistakeCheck.SHOW_WRONG.name
            }
        }
    }

    suspend fun set(
        toggle: Toggle,
        enabled: Boolean,
    ) {
        store.edit { it[toggle.key] = enabled }
    }
}

private val Toggle.key get() = booleanPreferencesKey(name.lowercase())

private val INPUT_MODE = stringPreferencesKey("input_mode")
private val MISTAKE_CHECK = stringPreferencesKey("mistake_check")

private val HINT_STYLE = stringPreferencesKey("hint_style")

private val COMBINATION_ORDER = stringPreferencesKey("combination_order")

private val LEGACY_TOGGLES =
    listOf(
        Toggle.SHOW_MISTAKE_COUNT,
        Toggle.AUTO_REMOVE_NOTES,
        Toggle.HIGHLIGHT_RUNS,
        Toggle.GREY_USED_DIGITS,
        Toggle.SHOW_HINTS,
        Toggle.ALLOW_REVEAL,
    )
