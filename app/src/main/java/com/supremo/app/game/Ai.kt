package com.supremo.app.game

import kotlin.random.Random

class Ai(
    private val difficulty: Int,
    private val random: Random = Random.Default
) {

    companion object {
        private const val WIN_SCORE = 100_000
    }

    /** Places the computer's 21 pieces. Smarter placement at higher levels. */
    fun placeArmy(board: Board, side: Side) {
        val rows = if (side == Side.COMPUTER) Board.COMPUTER_SETUP_ROWS else Board.PLAYER_SETUP_ROWS
        val backRow = if (side == Side.COMPUTER) rows.first else rows.last
        val frontRow = if (side == Side.COMPUTER) rows.last else rows.first

        val positions = rows.flatMap { r -> (0 until Board.COLS).map { c -> Position(c, r) } }
            .toMutableList()
        val ranks = STANDARD_ARMY.flatMap { (rank, count) -> List(count) { rank } }.toMutableList()
        val placed = mutableMapOf<Position, Rank>()

        if (difficulty >= 2) {
            // Flag in the back row, away from the front line.
            val flagPos = Position(random.nextInt(Board.COLS), backRow)
            placed[flagPos] = Rank.FLAG
            ranks.remove(Rank.FLAG)
            positions.remove(flagPos)

            // Spies in the front row.
            repeat(2) {
                val spyPos = positions.filter { it.row == frontRow }.random(random)
                placed[spyPos] = Rank.SPY
                ranks.remove(Rank.SPY)
                positions.remove(spyPos)
            }
        }

        if (difficulty >= 3) {
            // Guard the Flag with Privates in the squares beside it.
            val flagPos = placed.entries.first { it.value == Rank.FLAG }.key
            flagPos.neighbors()
                .filter { it in positions }
                .take(2)
                .forEach { guard ->
                    placed[guard] = Rank.PRIVATE
                    ranks.remove(Rank.PRIVATE)
                    positions.remove(guard)
                }
        }

        // Everything else is shuffled into the remaining squares.
        positions.shuffle(random)
        ranks.shuffle(random)
        ranks.zip(positions.take(ranks.size)).forEach { (rank, pos) ->
            placed[pos] = rank
        }

        placed.forEach { (pos, rank) -> board.place(pos, Piece(side, rank)) }
    }

    /** Picks the computer's move for the current board. Null if it has no legal moves. */
    fun chooseMove(board: Board): Pair<Position, Position>? {
        val moves = allMoves(board, Side.COMPUTER)
        if (moves.isEmpty()) return null
        if (difficulty == 1) return moves.random(random)

        // Level 2 looks one move ahead. Level 3 and up look two moves ahead.
        val depth = if (difficulty == 2) 1 else 2

        var bestMove = moves.first()
        var bestScore = Int.MIN_VALUE
        for (move in moves.shuffled(random)) {
            val (next, winner) = simulate(board, move.first, move.second)
            val score = when (winner) {
                Side.COMPUTER -> WIN_SCORE
                Side.PLAYER -> -WIN_SCORE
                null -> search(next, depth - 1, Side.PLAYER)
            }
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
        }
        return bestMove
    }

    /** Scores a position from the computer's point of view. [toMove] is whose turn it is. */
    private fun search(board: Board, depth: Int, toMove: Side): Int {
        if (depth == 0) return evaluate(board)
        val moves = allMoves(board, toMove)
        if (moves.isEmpty()) return if (toMove == Side.COMPUTER) -WIN_SCORE else WIN_SCORE

        val scores = moves.map { (from, to) ->
            val (next, winner) = simulate(board, from, to)
            when (winner) {
                Side.COMPUTER -> WIN_SCORE
                Side.PLAYER -> -WIN_SCORE
                null -> search(next, depth - 1, other(toMove))
            }
        }
        return if (toMove == Side.COMPUTER) scores.max() else scores.min()
    }

    /** Scores material and Flag progress. Unrevealed enemy pieces count as Privates. */
    private fun evaluate(board: Board): Int {
        var score = 0
        for ((_, piece) in board.piecesOf(Side.COMPUTER)) {
            score += value(piece.rank)
        }
        for ((_, piece) in board.piecesOf(Side.PLAYER)) {
            score -= if (piece.revealed) value(piece.rank) else value(Rank.PRIVATE)
        }
        // Reward a Flag that is getting closer to the player's far edge.
        board.piecesOf(Side.COMPUTER).forEach { (pos, piece) ->
            if (piece.rank == Rank.FLAG) score += pos.row * 5
        }
        return score
    }

    private fun value(rank: Rank): Int = when (rank) {
        Rank.FLAG -> 0
        Rank.SPY -> 3
        else -> rank.strength
    }

    private fun other(side: Side): Side =
        if (side == Side.COMPUTER) Side.PLAYER else Side.COMPUTER

    private fun allMoves(board: Board, side: Side): List<Pair<Position, Position>> =
        board.piecesOf(side).keys.flatMap { from ->
            from.neighbors()
                .filter { board.pieceAt(it)?.side != side }
                .map { to -> from to to }
        }

    /**
     * Applies a move to a copy of the board using the same rules as Game.move.
     * Returns the new board and the winner, if the move ended the game.
     */
    private fun simulate(board: Board, from: Position, to: Position): Pair<Board, Side?> {
        val copy = board.copy()
        val mover = copy.pieceAt(from) ?: return copy to null
        val target = copy.pieceAt(to)
        var winner: Side? = null

        if (target == null) {
            copy.move(from, to)
        } else {
            when (Combat.resolve(mover.rank, target.rank)) {
                Outcome.ATTACKER_WINS -> {
                    copy.remove(to)
                    copy.move(from, to)
                }
                Outcome.DEFENDER_WINS -> copy.remove(from)
                Outcome.BOTH_REMOVED -> {
                    copy.remove(from)
                    copy.remove(to)
                }
            }
            if (Combat.capturesFlag(mover.rank, target.rank,
                    Combat.resolve(mover.rank, target.rank))) {
                winner = mover.side
            }
        }

        if (copy.hasFlagReachedFarEdge(mover.side)) winner = mover.side
        return copy to winner
    }
}
