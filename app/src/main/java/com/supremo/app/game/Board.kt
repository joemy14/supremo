package com.supremo.app.game

/** A square on the board. Columns run 0–8 (left to right), rows 0–7 (top to bottom). */
data class Position(val col: Int, val row: Int) {
    fun isOnBoard(): Boolean = col in 0 until Board.COLS && row in 0 until Board.ROWS
    fun neighbors(): List<Position> = listOf(
        Position(col + 1, row), Position(col - 1, row),
        Position(col, row + 1), Position(col, row - 1)
    ).filter { it.isOnBoard() }
}

class Board {

    companion object {
        const val COLS = 9
        const val ROWS = 8

        /** Rows where the computer may place pieces at the start (top). */
        val COMPUTER_SETUP_ROWS = 0..2
        /** Rows where the player may place pieces at the start (bottom). */
        val PLAYER_SETUP_ROWS = 5..7
    }

    private val squares = mutableMapOf<Position, Piece>()

    fun pieceAt(pos: Position): Piece? = squares[pos]

    fun place(pos: Position, piece: Piece) {
        require(pos.isOnBoard()) { "Position $pos is off the board" }
        squares[pos] = piece
    }

    fun remove(pos: Position) {
        squares.remove(pos)
    }

    fun move(from: Position, to: Position) {
        val piece = squares.remove(from) ?: error("No piece at $from")
        squares[to] = piece
    }

    fun piecesOf(side: Side): Map<Position, Piece> =
        squares.filter { it.value.side == side }

    /**
     * Checks a full setup for one side: 21 pieces, the exact rank counts,
     * and every piece inside that side's three setup rows.
     * Returns null if valid, otherwise a message explaining the problem.
     */
    fun validateSetup(side: Side): String? {
        val mine = piecesOf(side)
        val allowedRows = if (side == Side.PLAYER) PLAYER_SETUP_ROWS else COMPUTER_SETUP_ROWS

        if (mine.size != STANDARD_ARMY.values.sum()) {
            return "Expected ${STANDARD_ARMY.values.sum()} pieces, found ${mine.size}."
        }

        val counts = mine.values.groupingBy { it.rank }.eachCount()
        for ((rank, expected) in STANDARD_ARMY) {
            val actual = counts[rank] ?: 0
            if (actual != expected) {
                return "${rank.label}: expected $expected, found $actual."
            }
        }

        val outside = mine.keys.firstOrNull { it.row !in allowedRows }
        if (outside != null) {
            return "Piece at $outside is outside the setup rows."
        }
        return null
    }

    /** True if a Flag has reached the far edge of the board for the given side. */
    fun hasFlagReachedFarEdge(side: Side): Boolean {
        val farRow = if (side == Side.PLAYER) 0 else ROWS - 1
        return piecesOf(side).any { (pos, piece) ->
            piece.rank == Rank.FLAG && pos.row == farRow
        }
    }

    fun copy(): Board {
        val b = Board()
        squares.forEach { (pos, piece) -> b.squares[pos] = piece }
        return b
    }
}
