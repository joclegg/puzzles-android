package com.joclegg.puzzles.sudoku.engine

const val NO_CAGE = -1

fun digitBit(digit: Int) = 1 shl digit

fun singleDigit(mask: Int) = Integer.numberOfTrailingZeros(mask)

fun digitsOf(mask: Int): List<Int> = (1..MAX_DIGIT).filter { mask and digitBit(it) != 0 }

private const val MAX_DIGIT = 9

class Grid private constructor(
    val size: Int,
    val boxRows: Int,
    val boxCols: Int,
    val rows: List<IntArray>,
    val cols: List<IntArray>,
    val boxes: List<IntArray>,
    slants: List<IntArray>,
    val slots: List<IntArray>,
) {
    val cells = rows.sumOf { it.size }
    val digits = 1..size
    val allDigits = digits.fold(0) { mask, digit -> mask or digitBit(digit) }
    val isHex get() = slots.isNotEmpty()
    private val rowIndex = indexOf(rows, cells)
    private val colIndex = indexOf(cols, cells)
    private val boxIndex = indexOf(boxes, cells)

    fun rowOf(cell: Int) = rowIndex[cell]

    fun colOf(cell: Int) = colIndex[cell]

    fun boxOf(cell: Int) = boxIndex[cell]

    fun cellAt(
        row: Int,
        col: Int,
    ) = row * size + col

    val houses: List<IntArray> = (rows + cols + slants + boxes).filter { it.size > 1 }

    val housesOf: List<IntArray> =
        List(cells) { cell -> houses.indices.filter { cell in houses[it] }.toIntArray() }

    val peers: List<IntArray> by lazy {
        List(cells) { cell ->
            (0 until cells)
                .filter { other -> other != cell && housesOf[cell].any { other in houses[it] } }
                .toIntArray()
        }
    }

    fun sharesHouse(
        a: Int,
        b: Int,
    ) = b in peers[a]

    fun neighbours(cell: Int): List<Int> {
        val last = size - 1
        val (row, col) = rowOf(cell) to colOf(cell)
        return listOfNotNull(
            (cell - size).takeIf { row > 0 },
            (cell + size).takeIf { row < last },
            (cell - 1).takeIf { col > 0 },
            (cell + 1).takeIf { col < last },
        )
    }

    fun emptyValues(): List<Int> = List(cells) { 0 }

    companion object {
        val STANDARD = square(size = 9, boxRows = 3, boxCols = 3)
        val FAST = square(size = 6, boxRows = 2, boxCols = 3)
        val HEX = hex()

        fun forCellCount(cells: Int): Grid = listOf(STANDARD, FAST, HEX).first { it.cells == cells }

        private fun square(
            size: Int,
            boxRows: Int,
            boxCols: Int,
        ): Grid {
            val all = 0 until size * size
            val boxesPerRow = size / boxCols
            return Grid(
                size = size,
                boxRows = boxRows,
                boxCols = boxCols,
                rows = List(size) { r -> IntArray(size) { c -> r * size + c } },
                cols = List(size) { c -> IntArray(size) { r -> r * size + c } },
                boxes =
                    List(size) { box ->
                        all
                            .filter { (it / size / boxRows) * boxesPerRow + (it % size) / boxCols == box }
                            .toIntArray()
                    },
                slants = emptyList(),
                slots = emptyList(),
            )
        }

        private fun hex(): Grid {
            val centres = listOf(0 to 0, 2 to 1, -1 to 3, -3 to 2, -2 to -1, 1 to -3, 3 to -2)
            val around = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to -1, -1 to 1)
            val flowers =
                centres.map { (q, r) -> listOf(q to r) + around.map { (dq, dr) -> (q + dq) to (r + dr) } }
            val hexes = flowers.flatten().sortedWith(compareBy({ it.second }, { it.first }))
            val cellOf = hexes.withIndex().associate { (cell, hex) -> hex to cell }
            val top = hexes.first().second
            val offsetCol = hexes.map { (q, r) -> q + Math.floorDiv(r - top, 2) }
            val left = offsetCol.min()
            val slots =
                List(hexes.last().second - top + 1) { IntArray(offsetCol.max() - left + 1) { -1 } }
            hexes.forEachIndexed { cell, (_, r) -> slots[r - top][offsetCol[cell] - left] = cell }
            val (rows, cols, slants) =
                listOf(1 to 0, 0 to 1, -1 to 1).map { (dq, dr) ->
                    hexes
                        .filter { (q, r) -> (q - dq) to (r - dr) !in cellOf }
                        .map { start ->
                            generateSequence(start) { (q, r) -> (q + dq) to (r + dr) }
                                .takeWhile { it in cellOf }
                                .map { cellOf.getValue(it) }
                                .toList()
                                .toIntArray()
                        }
                }
            return Grid(
                size = 7,
                boxRows = 0,
                boxCols = 0,
                rows = rows,
                cols = cols,
                boxes = flowers.map { flower -> flower.map { cellOf.getValue(it) }.sorted().toIntArray() },
                slants = slants,
                slots = slots,
            )
        }

        private fun indexOf(
            lists: List<IntArray>,
            cells: Int,
        ): IntArray =
            IntArray(cells).also { index ->
                lists.forEachIndexed { list, it -> it.forEach { cell -> index[cell] = list } }
            }
    }
}

data class Cage(
    val cells: List<Int>,
    val sum: Int,
)

data class Puzzle(
    val givens: List<Int>,
    val solution: List<Int>?,
    val cages: List<Cage> = emptyList(),
) {
    val grid: Grid get() = Grid.forCellCount(givens.size)

    init {
        require(solution == null || solution.size == givens.size)
    }

    val cageIndexByCell: IntArray by lazy {
        IntArray(givens.size) { NO_CAGE }.also { index ->
            cages.forEachIndexed { cage, it -> it.cells.forEach { cell -> index[cell] = cage } }
        }
    }

    val isKiller get() = cages.isNotEmpty()
    val givenCount get() = givens.count { it != 0 }
}

object PuzzleCodec {
    fun encode(puzzle: Puzzle): String =
        buildString {
            puzzle.givens.joinTo(this, "")
            append('|')
            puzzle.solution?.joinTo(this, "")
            append('|')
            puzzle.cages.joinTo(this, ";") { cage -> "${cage.sum}:${cage.cells.joinToString(",")}" }
        }

    fun decode(line: String): Puzzle {
        val (givens, solution, cages) = line.trim().split('|').let { it + List(3 - it.size) { "" } }
        return Puzzle(
            givens = givens.map { it.digitToInt() },
            solution = solution.takeIf { it.isNotEmpty() }?.map { it.digitToInt() },
            cages =
                cages.split(';').filter { it.isNotEmpty() }.map { cage ->
                    val (sum, cells) = cage.split(':')
                    Cage(cells.split(',').map { it.toInt() }, sum.toInt())
                },
        )
    }
}
