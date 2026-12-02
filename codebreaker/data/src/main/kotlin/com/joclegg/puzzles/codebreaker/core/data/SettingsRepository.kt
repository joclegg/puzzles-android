package com.joclegg.puzzles.codebreaker.core.data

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
    SHOW_COLOUR_NUMBERS(Settings::showColourNumbers),
    COLOUR_FIRST(Settings::colourFirst),
    SHOW_HINTS(Settings::showHints),
    SHOW_TUTORIAL(Settings::showTutorial),
    ALLOW_REVEAL(Settings::allowReveal),
}

data class Settings(
    val showTimer: Boolean = true,
    val showColourNumbers: Boolean = false,
    val showHints: Boolean = false,
    val showTutorial: Boolean = true,
    val allowReveal: Boolean = false,
    val colourFirst: Boolean = false,
)

class SettingsRepository(
    private val store: DataStore<Preferences>,
) {
    val settings: Flow<Settings> =
        store.data.map { prefs ->
            Settings(
                showTimer = prefs[Toggle.SHOW_TIMER.key] ?: true,
                showColourNumbers = prefs[Toggle.SHOW_COLOUR_NUMBERS.key] ?: false,
                showHints = prefs[Toggle.SHOW_HINTS.key] ?: false,
                showTutorial = prefs[Toggle.SHOW_TUTORIAL.key] ?: true,
                allowReveal = prefs[Toggle.ALLOW_REVEAL.key] ?: false,
                colourFirst = prefs[Toggle.COLOUR_FIRST.key] ?: false,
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
