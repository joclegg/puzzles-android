package com.joclegg.puzzles.mines.feature.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joclegg.puzzles.core.data.GameSession
import com.joclegg.puzzles.core.ui.dailyDateOf
import com.joclegg.puzzles.mines.core.data.GameRepository
import com.joclegg.puzzles.mines.core.data.GameStatus
import com.joclegg.puzzles.mines.core.data.PuzzleRef
import com.joclegg.puzzles.mines.core.data.SavedGame
import com.joclegg.puzzles.mines.core.data.Settings
import com.joclegg.puzzles.mines.core.data.SettingsRepository
import com.joclegg.puzzles.mines.engine.GameState
import com.joclegg.puzzles.mines.engine.Level
import com.joclegg.puzzles.mines.engine.Notes
import com.joclegg.puzzles.mines.ui.BoardUi
import com.joclegg.puzzles.mines.ui.label
import com.joclegg.puzzles.mines.ui.message
import com.joclegg.puzzles.mines.ui.title
import com.joclegg.puzzles.mines.ui.toBoardUi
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
    val canZoom: Boolean,
    val board: BoardUi,
    val focusCell: Int,
    val flagsLeft: Int,
    val elapsedMs: Long,
    val hintMessage: String?,
    val hints: Int,
    val showTimer: Boolean,
    val flagMode: Boolean,
    val showFlagButton: Boolean,
    val zoomed: Boolean,
    val canUndo: Boolean,
    val solved: Boolean,
    val lost: Boolean,
    val newBest: Boolean,
    val resultSaved: Boolean,
    val showHints: Boolean = true,
    val showTutorial: Boolean = true,
    val allowReveal: Boolean = true,
    val revealed: Boolean = false,
    val canRetry: Boolean = false,
    val minesHidden: Boolean = false,
    val tapToFlag: Boolean = false,
    val showNotes: Boolean = false,
    val noting: Boolean = false,
    val noteColour: Int = 0,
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
    private var hints = 0
    private var flagMode = false
    private var flagFrom: Int? = null
    private var notes = Notes()
    private var noting = false
    private var noteColour = 0
    private var zoomed = false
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
    private var minesShown = false

    private val _uiState = MutableStateFlow<GameUiState?>(null)
    val uiState: StateFlow<GameUiState?> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = games.get(gameId) ?: return@launch
            saved = loaded
            game = GameState.replay(loaded.ref.puzzle, loaded.moves)
            hints = loaded.hints
            revealed = loaded.status == GameStatus.REVEALED
            session.restore(loaded.elapsedMs)
            settings.settings.collect {
                display = it
                publish()
            }
        }
    }

    fun onCellClick(cell: Int) {
        val current = game ?: return
        if (display.notes && noting) {
            notes = notes.toggle(current, noteColour, cell)
            publish()
            return
        }
        val from = flagFrom
        if (from != null) {
            flagFrom = null
            if (cell in current.flagTargets(from)) {
                move { it.flag(cell) }
            } else {
                publish()
            }
            return
        }
        when {
            current.flagged[cell] -> {
                move { it.flag(cell) }
            }

            display.flagFromNumber && current.flagTargets(cell).isNotEmpty() -> {
                flagFrom = cell
                publish()
            }

            display.tapToFlag != (flagMode && display.showFlagButton) && !current.opened[cell] -> {
                move { it.flag(cell) }
            }

            current.opened[cell] && !display.chordOpen -> {
                Unit
            }

            else -> {
                move { it.open(cell) }
            }
        }
    }

    fun onCellLongClick(cell: Int) {
        val current = game ?: return
        if (display.tapToFlag && !current.flagged[cell]) {
            if (!current.opened[cell]) {
                move { it.open(cell) }
            }
            return
        }
        if (display.holdToFlag) {
            move { it.flag(cell) }
        }
    }

    fun onNotingToggle() {
        noting = !noting
        publish()
    }

    fun onClearNotes() {
        notes = Notes()
        publish()
    }

    fun onNoteColour(colour: Int) {
        noting = !(noting && noteColour == colour)
        noteColour = colour
        publish()
    }

    fun onUndo() = move { it.undo() }

    fun onFlagModeToggle() {
        flagMode = !flagMode
        publish()
    }

    fun onZoom(zoomed: Boolean) {
        this.zoomed = zoomed
        publish()
    }

    fun onHint() {
        val current = game ?: return
        if (current.isOver || revealed) {
            return
        }
        if (current.hint != null) {
            game = current.copy(hint = null)
        } else {
            game = current.withHint()
            hints++
            session.saveSoon()
        }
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
        game = current.restart()
        hints = 0
        saved = saved?.let(games::restarted)
        session.restart()
        persistNow()
        publish()
    }

    suspend fun retry(): Long? {
        val current = game ?: return null
        val from = snapshot() ?: return null
        return games.retry(from, current.retry().moves).id
    }

    fun onShowMines() {
        minesShown = true
        publish()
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
            after.moves != before.moves -> session.saveSoon()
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
        return saved?.copy(moves = current.moves, hints = hints, elapsedMs = session.elapsedMs())
    }

    private fun publishElapsed() {
        _uiState.update { it?.copy(elapsedMs = session.elapsedMs()) }
    }

    private fun publish() {
        val current = game ?: return
        val ref = saved?.ref ?: return
        val canRetry = current.isLost
        _uiState.update {
            GameUiState(
                dailyDate = dailyDateOf(ref.id),
                showHints = display.showHints,
                showTutorial = display.showTutorial,
                allowReveal = display.allowReveal,
                revealed = revealed,
                title = ref.title(),
                levelLabel = ref.level.label(),
                canZoom = ref.level != Level.EASY && ref.level != Level.HEX && ref.level != Level.HEX_EASY,
                board =
                    current.toBoardUi(
                        showMines = (current.isOver && (!canRetry || minesShown)) || revealed,
                        flagTargets =
                            flagFrom
                                ?.takeIf { display.flagHighlight }
                                ?.let { current.flagTargets(it).toSet() }
                                .orEmpty(),
                        notes = notes.takeIf { display.notes } ?: Notes(),
                        selected = flagFrom,
                    ),
                focusCell = current.moves.lastOrNull()?.cell ?: current.board.start,
                flagsLeft = current.flagsLeft,
                elapsedMs = session.elapsedMs(),
                hintMessage = current.hint?.message(),
                hints = hints,
                showTimer = display.showTimer,
                flagMode = flagMode,
                showFlagButton = display.showFlagButton,
                zoomed = zoomed,
                canUndo = current.moves.isNotEmpty() && !current.isOver && !revealed,
                solved = current.isSolved,
                lost = current.isLost,
                canRetry = canRetry,
                minesHidden = canRetry && !minesShown,
                newBest = newBest,
                resultSaved = resultSaved,
                tapToFlag = display.tapToFlag,
                showNotes = display.notes,
                noting = noting,
                noteColour = noteColour,
            )
        }
    }
}
