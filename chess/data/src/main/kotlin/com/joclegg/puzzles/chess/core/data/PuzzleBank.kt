package com.joclegg.puzzles.chess.core.data

import com.joclegg.puzzles.chess.engine.Level
import com.joclegg.puzzles.chess.engine.Puzzle
import com.joclegg.puzzles.core.data.TextPuzzleBank

class PuzzleBank(
    read: (String) -> String,
) : TextPuzzleBank<Level, Puzzle>(read, { "chess/${it.name.lowercase()}.txt" }, Puzzle::decode)
