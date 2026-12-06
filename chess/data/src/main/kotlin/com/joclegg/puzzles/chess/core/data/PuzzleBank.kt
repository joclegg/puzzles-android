package com.joclegg.puzzles.chess.core.data

import com.joclegg.puzzles.core.data.TextPuzzleBank
import com.joclegg.puzzles.chess.engine.Level
import com.joclegg.puzzles.chess.engine.Puzzle

class PuzzleBank(
    read: (String) -> String,
) : TextPuzzleBank<Level, Puzzle>(read, { "chess/${it.name.lowercase()}.txt" }, Puzzle::decode)
