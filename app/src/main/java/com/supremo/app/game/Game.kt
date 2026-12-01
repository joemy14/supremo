package com.supremo.app.game

/** What happened after a player tried to move. The UI uses this to animate and show reveals. */
sealed interface MoveResult {
    data class Moved(val from: Position, val to: Position) : MoveResult

    data class Challenge(
        val from: Position,
        val to: Position,
        val attacker: Piece,
        val defender: Piece,
        val outcome: Outcome
    ) : MoveResult

    data class Illegal(val reason: String) : MoveResult
}

class Game(val board: Board = Board()) {

    /** The player always moves first. */
    var turn: Side = Side.PLAYER
        private set

    var winner: Side? = null
        private set

    val isOver: Boolean get() = winner != null

    /**
     * Checks both armies before the first move.
     * Returns null if the game can start, otherwise a message describing the problem.
     */
    fun start(): String? {
        board.validateSetup(Side.PLAYER)?.let { return "Your setup: $it" }
        board.validateSetup(Side.COMPUTER)?.let { return "Computer setup: $it" }
        turn = Side.PLAYER
        winner = null
        return null
    }

    /** Squares the piece at [from] may move to. Empty if it isn't the current side's piece. */
    fun legalMoves(from: Position): List<Position> {
        val piece = board.pieceAt(from) ?: return emptyList()
        if (isOver || piece.side != turn) return emptyList()
        // A piece can move to an empty square or challenge an enemy piece, but never onto its own side.
        return from.neighbors().filter { to ->
            board.pieceAt(to)?.side != piece.side
        }
    }

    fun move(from: Position, to: Position): MoveResult {
        if (isOver) return MoveResult.Illegal("The game is over.")
        val piece = board.pieceAt(from)
            ?: return MoveResult.Illegal("There is no piece on that square.")
        if (piece.side != turn) return MoveResult.Illegal("That piece doesn't belong to the side to move.")
        if (to !in legalMoves(from)) return MoveResult.Illegal("That move isn't allowed.")

        val target = board.pieceAt(to)
        val result: MoveResult

        if (target == null) {
            board.move(from, to)
            result = MoveResult.Moved(from, to)
        } else {
            val outcome = Combat.resolve(piece.rank, target.rank)
            when (outcome) {
                Outcome.ATTACKER_WINS -> {
                    board.remove(to)
                    board.move(from, to)
                    board.place(to, piece.copy(revealed = true))
                }
                Outcome.DEFENDER_WINS -> {
                    board.remove(from)
                    board.place(to, target.copy(revealed = true))
                }
                Outcome.BOTH_REMOVED -> {
                    board.remove(from)
                    board.remove(to)
                }
            }
            result = MoveResult.Challenge(from, to, piece, target, outcome)

            if (Combat.capturesFlag(piece.rank, target.rank, outcome)) {
                winner = piece.side
            }
        }

        // Second win condition: the mover's Flag reached the far edge.
        if (board.hasFlagReachedFarEdge(piece.side)) {
            winner = piece.side
        }

        if (!isOver) {
            turn = if (turn == Side.PLAYER) Side.COMPUTER else Side.PLAYER
        }
        return result
    }
}
