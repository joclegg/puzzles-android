package com.joclegg.puzzles.core.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

val LocalDailyShare = staticCompositionLocalOf<suspend (String, String) -> String?> { { _, _ -> null } }

val LocalHomeGame = staticCompositionLocalOf<String?> { null }

@Composable
fun rememberDailyShare(): ((String) -> (() -> Unit))? {
    val game = LocalHomeGame.current ?: return null
    val load = LocalDailyShare.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return { play ->
        {
            scope.launch {
                load(game, play)?.let(context::shareText)
            }
        }
    }
}

@Composable
fun DailyShareButton(
    description: String,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onShare, modifier = modifier.size(32.dp).testTag("share_daily")) {
        Icon(
            MenuIcons.Share,
            contentDescription = description,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
