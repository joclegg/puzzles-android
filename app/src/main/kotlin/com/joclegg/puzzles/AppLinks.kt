package com.joclegg.puzzles

import androidx.navigation.NavHostController
import com.joclegg.puzzles.core.sync.AppLink
import com.joclegg.puzzles.core.sync.Challenges
import com.joclegg.puzzles.core.sync.LinkChallenge
import kotlinx.coroutines.CoroutineScope
import java.time.LocalDate

suspend fun openAppLink(
    app: PuzzlesApplication,
    link: AppLink,
    navController: NavHostController,
    scope: CoroutineScope,
) {
    when (link) {
        is AppLink.Invite -> {
            app.friends.addFriend(link.code)
            navController.navigate(FRIENDS_ROUTE)
        }

        is AppLink.Puzzle -> {
            link.friendCode?.let { app.friends.addFriend(it) }
            if (link.challenge.score != null) {
                app.friends.saveChallenge(link.challenge)
            }
            linkedDaily(app, link.challenge)?.opener(navController, scope)?.invoke()
        }
    }
}

private suspend fun linkedDaily(
    app: PuzzlesApplication,
    challenge: LinkChallenge,
): GameDaily? {
    val date = runCatching { LocalDate.parse(challenge.date) }.getOrNull() ?: return null
    val game = PuzzleGame.entries.firstOrNull { Challenges.route(app.definition(it).sync.game) == challenge.route } ?: return null
    val dailies = dailiesOn(app, SettingsTab.valueOf(game.name), date)
    return if (challenge.play == Challenges.TODAY_PLAY) {
        dailies.firstOrNull()
    } else {
        dailies.firstOrNull { it.tag.endsWith("_${challenge.play}") }
    }
}
