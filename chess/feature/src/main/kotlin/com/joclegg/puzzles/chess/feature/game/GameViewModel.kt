package com.joclegg.puzzles.chess.feature.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joclegg.puzzles.core.data.GameSession
import com.joclegg.puzzles.core.ui.dailyDateOf
import com.joclegg.puzzles.chess.core.data.GameRepository
import com.joclegg.puzzles.chess.core.data.PuzzleBank
import com.joclegg.puzzles.chess.core.data.PuzzleRef
import com.joclegg.puzzles.chess.core.data.SavedGame
import com.joclegg.puzzles.chess.core.data.Settings
import com.joclegg.puzzles.chess.core.data.SettingsRepository
import com.joclegg.puzzles.chess.engine.GameState
import com.joclegg.puzzles.chess.engine.Move
import com.joclegg.puzzles.chess.ui.BoardUi
import com.joclegg.puzzles.chess.ui.statusText
import com.joclegg.puzzles.chess.ui.label
import com.joclegg.puzzles.chess.ui.title
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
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
    val elapsedMs: Long,
    val status: String,
    val rating: Int,
    val hints: Int,
    val mistakes: Int,
    val showTimer: Boolean,
    val promotion: Pair<Int, Int>? = null,
    val canUndo: Boolean,
    val solved: Boolean,
    val newBest: Boolean,
    val resultSaved: Boolean,
    val showHints: Boolean = true,
    val showTutorial: Boolean = true,
    val allowReveal: Boolean = true,
    val revealed: Boolean = false,
)

class GameViewModel(
    private val gameId: Long,
    private val games: GameRepository,
    private val settings: SettingsRepository,
    private val bank: PuzzleBank,
    private val monotonicNowMs: () -> Long,
    private val newSeed: () -> Long,
) : ViewModel() {
    private var saved: SavedGame? = null
    private var game: GameState? = null
    private var hints = 0
    private var mistakes = 0
    private var selected: Int? = null
    private var promotion: Pair<Int, Int>? = null
    private var shown: GameState? = null
    private var replyJob: Job? = null
    private val session =
        GameSession(
            scope = viewModelScope,
            monotonicNowMs = monotonicNowMs,
            canRun = { game?.isSolved == false },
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
            game = GameState(loaded.ref.puzzle, loaded.moves)
            hints = loaded.hints
            mistakes = loaded.mistakes
            session.restore(loaded.elapsedMs)
            settings.settings.collect {
                display = it
                publish()
            }
        }
    }

    fun onSquare(square: Int) {
        val current = game ?: return
        if (revealed || shown != null || promotion != null) {
            return
        }
        val tap = current.tap(selected, square)
        selected = tap.selected
        if (current.wrong != null || (current.hint != null && tap.move != null)) {
            game =
                current.copy(
                    wrong = null,
                    hint =
                        if (tap.move == null) {
                            current.hint
                        } else {
                            null
                        },
                )
        }
        val move = tap.move
        if (move == null) {
            publish()
            return
        }
        if (current.isPromotion(move.first, move.second)) {
            promotion = move
            publish()
            return
        }
        play(Move(move.first, move.second).uci())
    }

    fun onPromote(piece: Char) {
        val move = promotion ?: return
        promotion = null
        play(Move(move.first, move.second, piece).uci())
    }

    fun onCancelPromotion() {
        promotion = null
        publish()
    }

    fun onUndo() {
        settle()
        selected = null
        move { it.undo() }
    }

    fun onHint() {
        val current = game ?: return
        if (current.isSolved) {
            return
        }
        if (current.hint?.to != null || shown != null) {
            return
        }
        hints++
        selected = null
        session.saveSoon()
        game = current.withHint()
        publish()
    }

    fun onRevealSolution() {
        val current = game ?: return
        if (current.isSolved || revealed) {
            return
        }
        settle()
        selected = null
        session.stop()
        game = current.revealSolution()
        revealed = true
        val snapshot = snapshot() ?: return
        viewModelScope.launch { withContext(NonCancellable) { games.reveal(snapshot) } }
        publish()
    }

    fun onRestart() {
        val current = game ?: return
        if (current.isSolved) {
            return
        }
        settle()
        selected = null
        game = current.restart()
        session.restart()
        hints = 0
        mistakes = 0
        persistNow()
        publish()
    }

    suspend fun newPuzzle(): Long {
        val level = saved?.ref?.level ?: return gameId
        val seed = newSeed()
        return games.start { PuzzleRef.random(bank, level, seed) }.id
    }

    fun onVisible() {
        session.onVisible()
    }

    fun onHidden() {
        session.onHidden()
        persistNow()
    }

    private fun play(uci: String) {
        val before = game ?: return
        val after = before.play(uci)
        if (after.wrong != null) {
            mistakes++
            game = after
            session.saveSoon()
            publish()
            return
        }
        val held = after.withoutReply()
        if (held != after) {
            shown = held
            replyJob =
                viewModelScope.launch {
                    delay(REPLY_DELAY_MS)
                    shown = null
                    publish()
                }
        }
        move { after }
    }

    private fun settle() {
        replyJob?.cancel()
        replyJob = null
        shown = null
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
        if (!before.isSolved && after.isSolved) {
            finish()
        } else if (after.moves != before.moves) {
            session.saveSoon()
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

    private fun persistNow() {
        session.cancelPendingSave()
        val snapshot = snapshot() ?: return
        if (game?.isSolved == true) {
            return
        }
        viewModelScope.launch { withContext(NonCancellable) { games.save(snapshot) } }
    }

    private fun snapshot(): SavedGame? {
        val current = game ?: return null
        return saved?.copy(moves = current.moves, hints = hints, mistakes = mistakes, elapsedMs = session.elapsedMs())
    }

    private fun publishElapsed() {
        _uiState.update { it?.copy(elapsedMs = session.elapsedMs()) }
    }

    private fun publish() {
        val current = game ?: return
        val ref = saved?.ref ?: return
        val board = shown ?: current
        _uiState.value =
            GameUiState(
                dailyDate = dailyDateOf(ref.id),
                showHints = display.showHints,
                showTutorial = display.showTutorial,
                allowReveal = display.allowReveal,
                revealed = revealed,
                title = ref.title(),
                levelLabel = ref.level.label(),
                board =
                    BoardUi(
                        position = board.position,
                        orientation = ref.puzzle.player,
                        selected = selected,
                        targets = board.targets(selected),
                        lastMove = board.lastMove,
                        wrong = board.wrong,
                        hint = board.hint,
                        showCoordinates = display.showCoordinates,
                        enabled = !current.isSolved && !revealed,
                    ),
                status = statusText(board, settling = shown != null),
                rating = ref.puzzle.rating,
                elapsedMs = session.elapsedMs(),
                hints = hints,
                mistakes = mistakes,
                showTimer = display.showTimer,
                promotion = promotion,
                canUndo = current.moves.isNotEmpty() && !current.isSolved && shown == null,
                solved = current.isSolved,
                newBest = newBest,
                resultSaved = resultSaved,
            )
    }
}

private const val REPLY_DELAY_MS = 450L
