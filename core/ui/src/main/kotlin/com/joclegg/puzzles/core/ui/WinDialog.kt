package com.joclegg.puzzles.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException

data class WinStat(
    val label: String,
    val value: String,
    val tag: String? = null,
)

data class DailyLeft(
    val label: String,
    val onClick: () -> Unit,
)

private val TILE_ROW_MAX_HEIGHT = 216.dp
private val TILE_MAX_WIDTH = 120.dp
private const val TILES_PER_ROW = 3

data class WinFriendRow(
    val rank: Int,
    val name: String,
    val score: String,
    val behind: String?,
    val isMe: Boolean,
    val details: String = "",
)

data class WinFriends(
    val rows: List<WinFriendRow> = emptyList(),
    val waiting: List<String> = emptyList(),
    val onSeeAll: (() -> Unit)? = null,
    val challenge: String? = null,
    val expected: Int = 0,
)

val LocalWinFriends = staticCompositionLocalOf<suspend (String) -> WinFriends> { { WinFriends() } }

val LocalWinFriendsPreview = staticCompositionLocalOf<suspend (String) -> WinFriends> { { WinFriends() } }

val LocalDailiesLeft = staticCompositionLocalOf<suspend (String) -> List<DailyLeft>> { { emptyList() } }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WinDialog(
    title: String,
    accent: Color,
    dailyGroup: String,
    newBest: Boolean,
    stats: List<WinStat>,
    modifier: Modifier = Modifier,
    message: String? = null,
    titleTag: String? = null,
    lost: Boolean = false,
    newLabel: String? = null,
    newTag: String = "win_new",
    onNew: (() -> Unit)? = null,
    onDismissRequest: () -> Unit = {},
    dailyDate: LocalDate? = null,
    buttons: @Composable () -> Unit,
) {
    var dismissed by rememberSaveable { mutableStateOf(false) }
    if (dismissed) {
        return
    }
    val dismiss = {
        dismissed = true
        onDismissRequest()
    }
    val loadDailies = LocalDailiesLeft.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loadedDailies by produceState<List<DailyLeft>?>(null) { value = loadDailies(dailyGroup) }
    val loadPreview = LocalWinFriendsPreview.current
    val preview by produceState<WinFriends?>(null) {
        value =
            if (lost) {
                WinFriends()
            } else {
                try {
                    loadPreview(dailyGroup)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    WinFriends()
                }
            }
    }
    val loadFriends = LocalWinFriends.current
    val loadedFriends by produceState<WinFriends?>(null) {
        if (!lost) {
            value =
                try {
                    loadFriends(dailyGroup)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    WinFriends()
                }
        }
    }
    val dailies = loadedDailies
    val shownPreview = preview
    if (dailies == null || shownPreview == null) {
        return
    }
    val friends = loadedFriends ?: shownPreview
    val calendars = LocalDailyCalendars.current
    val allGoldFlow = remember(calendars) { calendars.allGold }
    val allGold by allGoldFlow.collectAsState(false)
    var celebrating by remember { mutableStateOf(false) }
    LaunchedEffect(allGold) {
        if (allGold && !lost) {
            celebrating = true
            calendars.onAllGoldShown()
        }
    }
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            modifier =
                modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(28.dp)),
        ) {
            Column {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(accent.copy(alpha = 0.3f), accent.copy(alpha = 0.08f), Color.Transparent)),
                        ).padding(top = 24.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .scale(pop.value)
                            .size(64.dp)
                            .background(accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (lost) {
                                MenuIcons.Book
                            } else {
                                MenuIcons.Trophy
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier =
                            Modifier
                                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                                .then(titleTag?.let { Modifier.testTag(it) } ?: Modifier),
                    )
                    if (newBest) {
                        Text(
                            stringResource(R.string.new_best),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.surface,
                            modifier =
                                Modifier
                                    .padding(top = 6.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                                    .testTag("new_best"),
                        )
                    }
                }
                if (celebrating) {
                    AllGoldBanner(Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                }
                if (message != null) {
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
                if (stats.isNotEmpty()) {
                    Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        stats.forEach { stat -> StatBox(stat, accent, Modifier.weight(1f)) }
                    }
                }
                friends.challenge?.let { challenge ->
                    Text(
                        challenge,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier =
                            Modifier
                                .padding(horizontal = 20.dp, vertical = 8.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.08f))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("challenge_result"),
                    )
                }
                if (loadedFriends == null && !lost && shownPreview.expected > 0) {
                    FriendsPlaceholder(shownPreview.expected + 1, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                } else if (friends.rows.size > 1 || friends.waiting.isNotEmpty()) {
                    FriendsSection(friends, accent, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                }
                if (dailies.isNotEmpty() || onNew != null) {
                    Text(
                        stringResource(R.string.play_next),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                    )
                    FlowRow(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .heightIn(max = TILE_ROW_MAX_HEIGHT)
                            .verticalScroll(rememberScrollState()),
                        maxItemsInEachRow = TILES_PER_ROW,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        dailies.forEach { daily ->
                            WinTile(
                                stringResource(R.string.daily),
                                daily.label,
                                accent,
                                daily.onClick,
                                Modifier.weight(1f).widthIn(max = TILE_MAX_WIDTH),
                            )
                        }
                        if (onNew != null) {
                            WinTile(
                                stringResource(R.string.new_label),
                                newLabel.orEmpty(),
                                accent,
                                onNew,
                                Modifier.weight(1f).widthIn(max = TILE_MAX_WIDTH).testTag(newTag),
                            )
                        }
                        repeat((TILES_PER_ROW - (dailies.size + listOfNotNull(onNew).size) % TILES_PER_ROW) % TILES_PER_ROW) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = dismiss, modifier = Modifier.testTag("win_view_board")) {
                        Text(stringResource(R.string.view_board))
                    }
                    if (dailyDate != null) {
                        TextButton(
                            onClick = { scope.launch { calendars.shareDailies(dailyGroup, dailyDate)?.let(context::shareText) } },
                            modifier = Modifier.testTag("win_share_dailies"),
                        ) {
                            Text(stringResource(R.string.share))
                        }
                    }
                    buttons()
                }
            }
        }
    }
}

@Composable
private fun FriendsPlaceholder(
    rows: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().testTag("friends_loading"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.friends),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        repeat(rows) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text(
                    " ",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            }
        }
        TextButton(onClick = {}, enabled = false) { Text(" ") }
    }
}

@Composable
private fun FriendsSection(
    friends: WinFriends,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().testTag("friends_times"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.friends),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        friends.rows.forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (row.isMe) {
                            accent.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                    ).padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("${row.rank}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.weight(1f)) {
                    Text(
                        row.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight =
                            if (row.isMe) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            },
                    )
                    if (row.details.isNotEmpty()) {
                        Text(row.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(row.score, style = MaterialTheme.typography.bodyMedium)
                Text(
                    row.behind.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(min = 48.dp),
                    textAlign = TextAlign.End,
                )
            }
        }
        if (friends.waiting.isNotEmpty()) {
            Text(
                stringResource(R.string.friends_not_played, friends.waiting.joinToString(", ")),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp).testTag("friends_waiting"),
            )
        }
        friends.onSeeAll?.let { onSeeAll ->
            TextButton(onClick = onSeeAll, modifier = Modifier.align(Alignment.End).testTag("friends_see_all")) {
                Text(stringResource(R.string.friends_see_all), color = accent)
            }
        }
    }
}

@Composable
private fun AllGoldBanner(modifier: Modifier = Modifier) {
    val gold = medalColour(Medal.GOLD)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(gold.copy(alpha = 0.18f))
            .border(1.dp, gold, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag("all_golds"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(MenuIcons.Trophy, contentDescription = null, tint = gold, modifier = Modifier.size(32.dp))
        Column {
            Text(stringResource(R.string.gold_in_every_puzzle), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.you_ve_finished_every_daily_in_every),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatBox(
    stat: WinStat,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.1f))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stat.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stat.value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = stat.tag?.let { Modifier.testTag(it) } ?: Modifier,
        )
    }
}

@Composable
private fun WinTile(
    caption: String,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(accent.copy(alpha = 0.1f))
            .border(1.dp, accent.copy(alpha = 0.3f), shape)
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}
