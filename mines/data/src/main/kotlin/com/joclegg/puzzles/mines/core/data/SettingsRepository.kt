package com.joclegg.puzzles.mines.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class Toggle(
    val read: (Settings) -> Boolean,
) {
    SHOW_TIMER(Settings::showTimer),
    SHOW_FLAG_BUTTON(Settings::showFlagButton),
    HOLD_TO_FLAG(Settings::holdToFlag),
    CHORD_OPEN(Settings::chordOpen),
    FLAG_FROM_NUMBER(Settings::flagFromNumber),
    TAP_TO_FLAG(Settings::tapToFlag),
    FLAG_HIGHLIGHT(Settings::flagHighlight),
    NOTES(Settings::notes),
    SHOW_HINTS(Settings::showHints),
    SHOW_TUTORIAL(Settings::showTutorial),
    ALLOW_REVEAL(Settings::allowReveal),
}

data class Settings(
    val showTimer: Boolean = true,
    val showFlagButton: Boolean = true,
    val holdToFlag: Boolean = true,
    val chordOpen: Boolean = true,
    val flagFromNumber: Boolean = true,
    val tapToFlag: Boolean = false,
    val flagHighlight: Boolean = true,
    val notes: Boolean = false,
    val showHints: Boolean = false,
    val showTutorial: Boolean = true,
    val allowReveal: Boolean = false,
)

class SettingsRepository(
    private val store: DataStore<Preferences>,
) {
    val settings: Flow<Settings> =
        store.data.map { prefs ->
            Settings(
                showTimer = prefs[Toggle.SHOW_TIMER.key] ?: true,
                showFlagButton = prefs[Toggle.SHOW_FLAG_BUTTON.key] ?: true,
                holdToFlag = prefs[Toggle.HOLD_TO_FLAG.key] ?: true,
                chordOpen = prefs[Toggle.CHORD_OPEN.key] ?: true,
                flagFromNumber = prefs[Toggle.FLAG_FROM_NUMBER.key] ?: true,
                tapToFlag = prefs[Toggle.TAP_TO_FLAG.key] ?: false,
                flagHighlight = prefs[Toggle.FLAG_HIGHLIGHT.key] ?: true,
                notes = prefs[Toggle.NOTES.key] ?: false,
                showHints = prefs[Toggle.SHOW_HINTS.key] ?: false,
                showTutorial = prefs[Toggle.SHOW_TUTORIAL.key] ?: true,
                allowReveal = prefs[Toggle.ALLOW_REVEAL.key] ?: false,
            )
        }

    suspend fun set(
        toggle: Toggle,
        enabled: Boolean,
    ) {
        store.edit { it[toggle.key] = enabled }
    }
}

private val Toggle.key get() = booleanPreferencesKey(name.lowercase())
