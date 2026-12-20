package com.joclegg.puzzles

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.joclegg.puzzles.core.sync.BoardTab
import com.joclegg.puzzles.core.sync.Challenges
import com.joclegg.puzzles.core.ui.MenuFilterChip
import com.joclegg.puzzles.core.ui.MenuIcons
import com.joclegg.puzzles.core.ui.gameName
import java.time.LocalDate

data class BoardUiState(
    val game: PuzzleGame = PuzzleGame.entries.first(),
    val date: LocalDate = LocalDate.now(),
    val play: String? = null,
    val tabs: List<BoardTab>? = null,
    val stale: Boolean = false,
) {
    val tab: BoardTab? get() = tabs?.firstOrNull { it.play == play } ?: tabs?.firstOrNull()
}

@Composable
fun FriendsBoardSection(
    board: BoardUiState,
    syncGame: String,
    onGame: (PuzzleGame) -> Unit,
    onDay: (Long) -> Unit,
    onPlay: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    Column(modifier.testTag("friends_board"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.friends_board), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PuzzleGame.entries.forEach { game ->
                MenuFilterChip(
                    label = gameName(SettingsTab.valueOf(game.name).label),
                    selected = game == board.game,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { onGame(game) },
                    modifier = Modifier.testTag("board_game_${game.name.lowercase()}"),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onDay(-1) }, modifier = Modifier.testTag("board_previous_day")) {
                Icon(MenuIcons.ChevronBack, contentDescription = stringResource(R.string.friends_previous_day))
            }
            Text(
                if (board.date == today) {
                    stringResource(R.string.friends_today)
                } else {
                    board.date.toString()
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).testTag("board_date"),
            )
            IconButton(onClick = { onDay(1) }, enabled = board.date < today, modifier = Modifier.testTag("board_next_day")) {
                Icon(MenuIcons.Chevron, contentDescription = stringResource(R.string.friends_next_day))
            }
        }
        Column(
            Modifier.alpha(
                if (board.stale) {
                    STALE_ALPHA
                } else {
                    1f
                },
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tabs = board.tabs
            val tab = board.tab
            if (tabs != null && tabs.size > 1 && tab != null) {
                PrimaryScrollableTabRow(selectedTabIndex = tabs.indexOf(tab), edgePadding = 0.dp) {
                    tabs.forEach { each ->
                        Tab(
                            selected = each == tab,
                            onClick = { onPlay(each.play) },
                            text = { Text(each.label) },
                            modifier = Modifier.testTag("board_tab_${each.play}"),
                        )
                    }
                }
            } else if (tab != null) {
                Text(tab.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when {
                tabs == null -> {
                    Text(stringResource(R.string.friends_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                tab == null -> {
                    Text(stringResource(R.string.friends_board_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                else -> {
                    val you = stringResource(R.string.friends_you)
                    val friend = stringResource(R.string.friends_friend)
                    tab.times.forEachIndexed { index, time ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (time.isMe) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    } else {
                                        Color.Transparent
                                    },
                                ).padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("board_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "${index + 1}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.widthIn(min = 20.dp),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (time.isMe) {
                                        you
                                    } else {
                                        time.name ?: friend
                                    },
                                    fontWeight =
                                        if (time.isMe) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Normal
                                        },
                                )
                                val details = Challenges.scoreDetails(syncGame, time.score)
                                if (details.isNotEmpty()) {
                                    Text(
                                        details,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(scoreText(syncGame, time.score))
                        }
                    }
                }
            }
        }
    }
}

private const val STALE_ALPHA = 0.6f
