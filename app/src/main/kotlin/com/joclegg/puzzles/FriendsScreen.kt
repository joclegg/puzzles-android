package com.joclegg.puzzles

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.joclegg.puzzles.core.sync.Challenges
import com.joclegg.puzzles.core.sync.Friend
import com.joclegg.puzzles.core.sync.FriendProfile
import com.joclegg.puzzles.core.sync.Friends
import com.joclegg.puzzles.core.ui.BackButton
import com.joclegg.puzzles.core.ui.shareText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import android.graphics.Color as AndroidColor

const val FRIENDS_ROUTE = "friends"
const val FRIENDS_BOARD_ROUTE = "friends?game={game}&date={date}&play={play}"

fun friendsBoardRoute(
    game: PuzzleGame,
    date: String,
    play: String,
): String = "friends?game=${game.name}&date=$date&play=$play"

private const val QR_SIZE = 512

data class FriendsUiState(
    val signedIn: Boolean = false,
    val loaded: Boolean = false,
    val profile: FriendProfile? = null,
    val friends: List<Friend> = emptyList(),
    val board: BoardUiState = BoardUiState(),
)

class FriendsViewModel(
    private val friends: Friends,
    private val syncGame: (PuzzleGame) -> String,
    start: BoardUiState,
) : ViewModel() {
    private val _state = MutableStateFlow(FriendsUiState(board = start))
    val state: StateFlow<FriendsUiState> = _state.asStateFlow()

    fun load(signedIn: Boolean) {
        _state.update { it.copy(signedIn = signedIn) }
        if (signedIn) {
            refresh()
            loadBoard()
        }
    }

    fun selectGame(game: PuzzleGame) {
        _state.update { it.copy(board = it.board.copy(game = game, play = null, stale = true)) }
        loadBoard()
    }

    fun moveDay(days: Long) {
        val next =
            _state.value.board.date
                .plusDays(days)
        if (next.isAfter(LocalDate.now())) {
            return
        }
        _state.update { it.copy(board = it.board.copy(date = next, stale = true)) }
        loadBoard()
    }

    fun selectPlay(play: String) {
        _state.update { it.copy(board = it.board.copy(play = play)) }
    }

    private fun loadBoard() {
        val board = _state.value.board
        viewModelScope.launch {
            val game = syncGame(board.game)
            val tabs = Challenges.boardTabs(game, friends.board(game, board.date.toString()))
            _state.update {
                if (it.board.game == board.game && it.board.date == board.date) {
                    it.copy(board = it.board.copy(tabs = tabs, stale = false))
                } else {
                    it
                }
            }
        }
    }

    fun saveName(name: String) {
        viewModelScope.launch {
            if (friends.saveName(name)) {
                refresh()
            }
        }
    }

    fun addCode(code: String) {
        viewModelScope.launch {
            friends.addFriend(code.trim())
            refresh()
        }
    }

    fun remove(friend: Friend) {
        viewModelScope.launch {
            friends.removeFriend(friend.userId)
            refresh()
        }
    }

    fun newCode() {
        viewModelScope.launch {
            friends.newFriendCode()
            refresh()
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            val profile = friends.profile()
            val list = friends.friends()
            _state.update { it.copy(loaded = true, profile = profile, friends = list) }
        }
    }
}

@Composable
fun FriendsRoute(
    app: PuzzlesApplication,
    signedIn: Boolean,
    onSignIn: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    start: BoardUiState = BoardUiState(),
) {
    val model = viewModel { FriendsViewModel(app.friends, { app.definition(it).sync.game }, start) }
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(signedIn) { model.load(signedIn) }
    val context = LocalContext.current
    val inviteText = stringResource(R.string.friends_invite_text, state.profile?.let { Challenges.inviteLink(it.friendCode) }.orEmpty())
    FriendsScreen(
        state = state,
        onBack = onBack,
        onSignIn = onSignIn,
        onSaveName = model::saveName,
        onShareInvite = { context.shareText(inviteText) },
        onNewCode = model::newCode,
        onAddCode = model::addCode,
        onRemove = model::remove,
        onBoardGame = model::selectGame,
        onBoardDay = model::moveDay,
        onBoardPlay = model::selectPlay,
        boardSyncGame = app.definition(state.board.game).sync.game,
        modifier = modifier,
    )
}

@Composable
fun FriendsScreen(
    state: FriendsUiState,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onSaveName: (String) -> Unit,
    onShareInvite: () -> Unit,
    onNewCode: () -> Unit,
    onAddCode: (String) -> Unit,
    onRemove: (Friend) -> Unit,
    onBoardGame: (PuzzleGame) -> Unit,
    onBoardDay: (Long) -> Unit,
    onBoardPlay: (String) -> Unit,
    boardSyncGame: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackButton(onClick = onBack)
            Text(stringResource(R.string.friends_title), style = MaterialTheme.typography.headlineMedium)
        }
        if (!state.signedIn) {
            Text(stringResource(R.string.friends_sign_in))
            OutlinedButton(onClick = onSignIn, modifier = Modifier.testTag("friends_sign_in")) {
                Text(stringResource(R.string.sign_in_to_sync))
            }
            return@Column
        }
        FriendsBoardSection(state.board, boardSyncGame, onBoardGame, onBoardDay, onBoardPlay)
        NameSection(state, onSaveName)
        state.profile?.let { profile ->
            InviteSection(Challenges.inviteLink(profile.friendCode), onShareInvite, onNewCode)
        }
        AddCodeSection(onAddCode)
        Text(stringResource(R.string.friends_yours), style = MaterialTheme.typography.titleMedium)
        if (!state.loaded) {
            Text(stringResource(R.string.friends_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (state.friends.isEmpty()) {
            Text(stringResource(R.string.friends_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        state.friends.forEach { friend ->
            Row(Modifier.fillMaxWidth().testTag("friend_row"), verticalAlignment = Alignment.CenterVertically) {
                Text(friend.name, modifier = Modifier.weight(1f))
                TextButton(onClick = { onRemove(friend) }) {
                    Text(stringResource(R.string.friends_remove, friend.name))
                }
            }
        }
    }
}

@Composable
private fun NameSection(
    state: FriendsUiState,
    onSaveName: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable(state.profile?.name) { mutableStateOf(state.profile?.name.orEmpty()) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                label = { Text(stringResource(R.string.friends_your_name)) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("friends_name"),
            )
            Button(
                onClick = { onSaveName(name) },
                enabled = name.isNotBlank() && name != state.profile?.name,
                modifier = Modifier.testTag("friends_save_name"),
            ) {
                Text(stringResource(R.string.friends_save))
            }
        }
        if (state.loaded && state.profile == null) {
            Text(stringResource(R.string.friends_choose_name), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InviteSection(
    link: String,
    onShareInvite: () -> Unit,
    onNewCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showQr by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.friends_invite), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.friends_invite_detail), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onShareInvite, modifier = Modifier.testTag("friends_share")) {
                Text(stringResource(R.string.friends_share_link))
            }
            OutlinedButton(onClick = { showQr = !showQr }, modifier = Modifier.testTag("friends_qr")) {
                Text(stringResource(R.string.friends_qr_code))
            }
            TextButton(onClick = onNewCode) {
                Text(stringResource(R.string.friends_new_link))
            }
        }
        if (showQr) {
            val bitmap = remember(link) { qrBitmap(link) }
            Image(
                bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.friends_qr_description),
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(224.dp)
                        .background(Color.White)
                        .padding(8.dp),
            )
        }
    }
}

@Composable
private fun AddCodeSection(
    onAddCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var code by rememberSaveable { mutableStateOf("") }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.friends_add_code), style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase().filter(Char::isLetterOrDigit).take(MAX_CODE_LENGTH) },
                label = { Text(stringResource(R.string.friends_code)) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("friends_code"),
            )
            Button(
                onClick = {
                    onAddCode(code)
                    code = ""
                },
                enabled = Challenges.isFriendCode(code),
                modifier = Modifier.testTag("friends_add"),
            ) {
                Text(stringResource(R.string.friends_add))
            }
        }
    }
}

private const val MAX_NAME_LENGTH = 30
private const val MAX_CODE_LENGTH = 16

private fun qrBitmap(text: String): Bitmap {
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE)
    val bitmap = Bitmap.createBitmap(QR_SIZE, QR_SIZE, Bitmap.Config.RGB_565)
    for (x in 0 until QR_SIZE) {
        for (y in 0 until QR_SIZE) {
            bitmap.setPixel(
                x,
                y,
                if (matrix[x, y]) {
                    AndroidColor.BLACK
                } else {
                    AndroidColor.WHITE
                },
            )
        }
    }
    return bitmap
}
