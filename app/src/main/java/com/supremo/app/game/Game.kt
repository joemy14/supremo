package com.supremo.app.game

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

    var turn: Side = Side.PLAYER
        private set

    var winner: Side? = null
        private set

    val isOver: Boolean get() = winner != null

    fun start(): String? {
        board.validateSetup(Side.PLAYER)?.let { return "Your setup: $it" }
        board.validateSetup(Side.COMPUTER)?.let { return "Computer setup: $it" }
        turn = Side.PLAYER
        winner = null
        return null
    }

    fun legalMoves(from: Position): List<Position> {
        val piece = board.pieceAt(from) ?: return emptyList()
        if (isOver || piece.side != turn) return emptyList()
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
                }
                Outcome.DEFENDER_WINS -> board.remove(from)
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

        if (board.hasFlagReachedFarEdge(piece.side)) {
            winner = piece.side
        }

        if (!isOver) {
            turn = if (turn == Side.PLAYER) Side.COMPUTER else Side.PLAYER
        }
        return result
    }
}