package com.joclegg.puzzles.mines.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.dialogTestTags(): Modifier = semantics { testTagsAsResourceId = true }

fun cellTag(
    cell: Int,
    columns: Int,
) = "cell_r${cell / columns + 1}c${cell % columns + 1}"
