package com.joclegg.puzzles.codebreaker.feature.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joclegg.puzzles.codebreaker.core.data.GameRepository
import com.joclegg.puzzles.codebreaker.core.data.GameStatus
import com.joclegg.puzzles.codebreaker.core.data.PuzzleRef
import com.joclegg.puzzles.codebreaker.core.data.SavedGame
import com.joclegg.puzzles.codebreaker.core.data.Settings
import com.joclegg.puzzles.codebreaker.core.data.SettingsRepository
import com.joclegg.puzzles.codebreaker.engine.GameState
import com.joclegg.puzzles.codebreaker.ui.BoardUi
import com.joclegg.puzzles.codebreaker.ui.guessesLeftLabel
import com.joclegg.puzzles.codebreaker.ui.label
import com.joclegg.puzzles.codebreaker.ui.title
import com.joclegg.puzzles.codebreaker.ui.toBoardUi
import com.joclegg.puzzles.core.data.GameSession
import com.joclegg.puzzles.core.ui.dailyDateOf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class GameUiState(
    val dailyDate: LocalDate? = null,
    val title: String,
    val levelLabel: String,
    val board: BoardUi,
    val code: List<Int>,
    val colours: Int,
    val guessesLeft: String,
    val guesses: Int,
    val elapsedMs: Long,
    val hints: Int,
    val showTimer: Boolean,
    val showNumbers: Boolean,
    val canPlace: Boolean,
    val canCheck: Boolean,
    val solved: Boolean,
    val lost: Boolean,
    val newBest: Boolean,
    val resultSaved: Boolean,
    val showHints: Boolean = true,
    val showTutorial: Boolean = true,
    val allowReveal: Boolean = true,
    val revealed: Boolean = false,
    val repeats: Boolean,
    val pegs: Int,
    val selectedColour: Int? = null,
    val canRetry: Boolean = false,
) {
    val over: Boolean get() = solved || lost || revealed
}

class GameViewModel(
    private val gameId: Long,
    private val games: GameRepository,
    private val settings: SettingsRepository,
    private val monotonicNowMs: () -> Long,
    private val newSeed: () -> Long,
) : ViewModel() {
    private var saved: SavedGame? = null
    private var game: GameState? = null
    private var selectedSlot: Int? = null
    private var selectedColour: Int? = null
    private var hints = 0
    private val session =
        GameSession(
            scope = viewModelScope,
            monotonicNowMs = monotonicNowMs,
            canRun = { game?.isOver == false && !revealed },
            onTick = ::publishElapsed,
            onSave = ::persistNow,
        )
    private var newBest = false
    private var resultSaved = false
    private var display = Settings()
    private var revealed = false

    private val _uiState = MutableStateFlow<GameUiState?>(null)
    val uiState: StateFlow<GameUiState?> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = games.get(gameId) ?: return@launch
            saved = loaded
            game = GameState.replay(loaded.ref.puzzle, loaded.progress, games.lossesBefore(loaded))
            hints = loaded.hints
            revealed = loaded.status == GameStatus.REVEALED
            session.restore(loaded.elapsedMs)
            settings.settings.collect {
                if (display.colourFirst != it.colourFirst) {
                    selectedColour = null
                }
                display = it
                publish()
            }
        }
    }

    fun onColourClick(colour: Int) {
        if (display.colourFirst && selectedSlot == null) {
            selectedColour =
                if (selectedColour == colour) {
                    null
                } else {
                    colour
                }
            publish()
            return
        }
        val slot = selectedSlot
        selectedSlot = null
        move { it.placePeg(colour, target = slot) }
    }

    fun onSlotClick(slot: Int) {
        val current = game ?: return
        if (current.isOver || revealed || slot in current.revealed) {
            return
        }
        if (current.draft[slot] == null) {
            val colour = selectedColour
            if (colour == null) {
                selectedSlot = slot
                publish()
            } else {
                move { it.placePeg(colour, target = slot) }
            }
        } else {
            selectedSlot = null
            move { it.clearPeg(slot) }
        }
    }

    fun onCheck() = move { it.submit() }

    fun onHint() {
        val current = game ?: return
        if (current.isOver || revealed) {
            return
        }
        val next = current.withHint()
        if (next == current) {
            return
        }
        selectedSlot = null
        game = next
        hints++
        session.saveSoon()
        publish()
    }

    fun onRevealSolution() {
        val current = game ?: return
        if (current.isOver || revealed) {
            return
        }
        session.stop()
        revealed = true
        val snapshot = snapshot() ?: return
        viewModelScope.launch { withContext(NonCancellable) { games.reveal(snapshot) } }
        publish()
    }

    fun onRestart() {
        val current = game ?: return
        if (current.isOver || revealed) {
            return
        }
        selectedSlot = null
        selectedColour = null
        game = current.restart()
        session.restart()
        hints = 0
        persistNow()
        publish()
    }

    suspend fun retryDaily(): Long? {
        val current = saved ?: return null
        dailyDateOf(current.ref.id) ?: return null
        return games.retry(current).id
    }

    suspend fun newPuzzle(): Long {
        val level = saved?.ref?.level ?: return gameId
        val seed = newSeed()
        return games.start { PuzzleRef.random(seed, level) }.id
    }

    fun onVisible() {
        session.onVisible()
    }

    fun onHidden() {
        session.onHidden()
        persistNow()
    }

    private fun move(change: (GameState) -> GameState) {
        if (revealed) {
            return
        }
        val before = game ?: return
        val after = change(before)
        if (after == before) {
            return
        }
        game = after
        when {
            !before.isSolved && after.isSolved -> finish()
            !before.isLost && after.isLost -> lose()
            after.guesses != before.guesses -> session.saveSoon()
        }
        publish()
    }

    private fun finish() {
        session.stop()
        val finished = snapshot() ?: return
        viewModelScope.launch {
            newBest = withContext(NonCancellable) { games.solve(finished) }
            resultSaved = true
            publish()
        }
    }

    private fun lose() {
        session.stop()
        val lost = snapshot() ?: return
        viewModelScope.launch { withContext(NonCancellable) { games.lose(lost) } }
    }

    private fun persistNow() {
        session.cancelPendingSave()
        val snapshot = snapshot() ?: return
        if (game?.isOver == true || revealed) {
            return
        }
        viewModelScope.launch { withContext(NonCancellable) { games.save(snapshot) } }
    }

    private fun snapshot(): SavedGame? {
        val current = game ?: return null
        return saved?.copy(progress = current.progress, hints = hints, elapsedMs = session.elapsedMs())
    }

    private fun publishElapsed() {
        _uiState.update { it?.copy(elapsedMs = session.elapsedMs()) }
    }

    private fun publish() {
        val current = game ?: return
        val ref = saved?.ref ?: return
        val over = current.isOver || revealed
        _uiState.update {
            GameUiState(
                dailyDate = dailyDateOf(ref.id),
                showHints = display.showHints,
                showTutorial = display.showTutorial,
                allowReveal = display.allowReveal,
                revealed = revealed,
                title = ref.title(),
                levelLabel = ref.level.label(),
                board = current.toBoardUi(over, selectedSlot),
                code = ref.puzzle.code,
                colours = ref.puzzle.colours,
                guessesLeft = guessesLeftLabel(current.guessesLeft),
                guesses = current.guesses.size,
                elapsedMs = session.elapsedMs(),
                hints = hints,
                showTimer = display.showTimer,
                showNumbers = display.showColourNumbers,
                canPlace = display.colourFirst || null in current.draft,
                canCheck = null !in current.draft,
                solved = current.isSolved,
                lost = current.isLost,
                newBest = newBest,
                resultSaved = resultSaved,
                repeats = ref.puzzle.repeats,
                pegs = ref.puzzle.pegs,
                selectedColour = selectedColour,
                canRetry = current.isLost && dailyDateOf(ref.id) != null,
            )
        }
    }
}
