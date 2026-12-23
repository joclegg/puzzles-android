package com.joclegg.puzzles.core.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

private val STATUS_INSET = 12.dp

@Composable
fun GameTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    status: @Composable () -> Unit = {},
    actions: @Composable () -> Unit,
) {
    Layout(
        contents =
            listOf(
                { BackButton(onBack) },
                { Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("game_title")) },
                { Row(verticalAlignment = Alignment.CenterVertically) { status() } },
                { Row(verticalAlignment = Alignment.CenterVertically) { actions() } },
            ),
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
    ) { (backs, titles, statuses, tools), constraints ->
        val width = constraints.maxWidth
        val back = backs.first().measure(Constraints(maxWidth = width))
        val tool = tools.first().measure(Constraints(maxWidth = width))
        val fit =
            topBarFit(
                width = width,
                back = back.width,
                title = titles.first().maxIntrinsicWidth(Constraints.Infinity),
                status = statuses.first().maxIntrinsicWidth(Constraints.Infinity),
                tools = tool.width,
                inset = STATUS_INSET.roundToPx(),
            )
        val heading = titles.first().measure(Constraints(maxWidth = fit.titleWidth))
        val detail = statuses.first().measure(Constraints(maxWidth = fit.statusWidth))
        val textHeight =
            if (fit.statusBesideTools) {
                heading.height
            } else {
                heading.height + detail.height
            }
        val firstRow =
            if (fit.oneRow) {
                maxOf(back.height, tool.height, textHeight)
            } else {
                maxOf(back.height, textHeight)
            }
        val secondRow =
            when {
                fit.oneRow -> 0
                fit.statusBesideTools -> maxOf(tool.height, detail.height)
                else -> tool.height
            }
        layout(width, firstRow + secondRow) {
            val textTop = (firstRow - textHeight) / 2
            back.placeRelative(0, (firstRow - back.height) / 2)
            heading.placeRelative(back.width, textTop)
            if (fit.statusBesideTools) {
                detail.placeRelative(STATUS_INSET.roundToPx(), firstRow + (secondRow - detail.height) / 2)
            } else {
                detail.placeRelative(back.width, textTop + heading.height)
            }
            val toolTop =
                if (fit.oneRow) {
                    (firstRow - tool.height) / 2
                } else {
                    firstRow + (secondRow - tool.height) / 2
                }
            tool.placeRelative(width - tool.width, toolTop)
        }
    }
}

internal data class TopBarFit(
    val oneRow: Boolean,
    val statusBesideTools: Boolean,
    val titleWidth: Int,
    val statusWidth: Int,
)

internal fun topBarFit(
    width: Int,
    back: Int,
    title: Int,
    status: Int,
    tools: Int,
    inset: Int,
): TopBarFit {
    val besideBack = (width - back).coerceAtLeast(0)
    val between = (besideBack - tools).coerceAtLeast(0)
    val besideTools = (width - tools - inset).coerceAtLeast(0)
    return when {
        maxOf(title, status) <= between -> {
            TopBarFit(oneRow = true, statusBesideTools = false, titleWidth = between, statusWidth = between)
        }

        status <= besideTools -> {
            TopBarFit(oneRow = false, statusBesideTools = true, titleWidth = besideBack, statusWidth = besideTools)
        }

        else -> {
            TopBarFit(oneRow = false, statusBesideTools = false, titleWidth = besideBack, statusWidth = besideBack)
        }
    }
}
