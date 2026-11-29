package com.joclegg.puzzles.codebreaker.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.dialogTestTags(): Modifier = semantics { testTagsAsResourceId = true }

fun slotTag(slot: Int) = "peg_slot_${slot + 1}"

fun colourTag(colour: Int) = "colour_${COLOUR_NAMES[colour].lowercase()}"

fun guessTag(row: Int) = "guess_${row + 1}"
