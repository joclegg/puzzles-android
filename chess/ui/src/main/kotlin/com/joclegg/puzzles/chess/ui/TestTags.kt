package com.joclegg.puzzles.chess.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.joclegg.puzzles.chess.engine.squareName

@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.dialogTestTags(): Modifier = semantics { testTagsAsResourceId = true }

fun squareTag(square: Int) = "square_${squareName(square)}"

fun promotionTag(piece: Char) = "promote_$piece"
