package com.supremo.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.supremo.app.data.Progress
import com.supremo.app.game.Ai
import com.supremo.app.game.Board
import com.supremo.app.game.Combat
import com.supremo.app.game.Game
import com.supremo.app.game.MoveResult
import com.supremo.app.game.Outcome
import com.supremo.app.game.Piece
import com.supremo.app.game.Position
import com.supremo.app.game.Rank
import com.supremo.app.game.STANDARD_ARMY
import com.supremo.app.game.Side
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Phase { SETUP, PLAY, OVER }

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val progress = Progress(application)

    var game = Game()
        private set

    var phase by mutableStateOf(Phase.SETUP)
        private set

    /** Bumped whenever the board changes, so the grid redraws. */
    var version by mutableStateOf(0)
        private set

    var message by mutableStateOf(AnnotatedString(""))
        private set

    var banner by mutableStateOf(false)
        private set

    var selected by mutableStateOf<Position?>(null)
        private set

    var legal by mutableStateOf<List<Position>>(emptyList())
        private set

    var pickedRank by mutableStateOf<Rank?>(null)
        private set

    var remaining by mutableStateOf<Map<Rank, Int>>(STANDARD_ARMY)
        private set

    var flashing by mutableStateOf<Set<Position>>(emptySet())
        private set

    var arrived by mutableStateOf<Position?>(null)
        private set

    var level by mutableStateOf(progress.level)
        private set

    var wins by mutableStateOf(progress.wins)
        private set

    var losses by mutableStateOf(progress.losses)
        private set

    var best by mutableStateOf(progress.best)
        private set

    var dark by mutableStateOf(progress.dark)
        private set

    var showGuide by mutableStateOf(false)
        private set

    init {
        newSetup()
    }

    fun newSetup() {
        game = Game()
        Ai(level).placeArmy(game.board, Side.COMPUTER)
        remaining = STANDARD_ARMY.toMap()
        pickedRank = null
        selected = null
        legal = emptyList()
        flashing = emptySet()
        arrived = null
        phase = Phase.SETUP
        say(AnnotatedString(levelHint()), false)
        bump()
    }

    private fun levelHint(): String {
        val how = when (level) {
            1 -> "moves randomly"
            2 -> "looks 1 move ahead"
            else -> "looks 2 moves ahead"
        }
        return "Level $level: computer $how. Place your pieces in the bottom three rows."
    }

    fun pickRank(rank: Rank) {
        if (phase != Phase.SETUP) return
        if ((remaining[rank] ?: 0) > 0) {
            pickedRank = if (pickedRank == rank) null else rank
        }
    }

    fun tapSetup(pos: Position) {
        if (phase != Phase.SETUP || pos.row !in Board.PLAYER_SETUP_ROWS) return

        val existing = game.board.pieceAt(pos)
        if (existing != null) {
            game.board.remove(pos)
            remaining = remaining + (existing.rank to (remaining[existing.rank] ?: 0) + 1)
        } else {
            val rank = pickedRank ?: return
            val left = remaining[rank] ?: 0
            if (left == 0) return
            game.board.place(pos, Piece(Side.PLAYER, rank))
            remaining = remaining + (rank to left - 1)
            if (left - 1 == 0) pickedRank = null
        }
        bump()
    }

    fun autoPlace() {
        if (phase != Phase.SETUP) return
        game.board.piecesOf(Side.PLAYER).keys.toList().forEach { game.board.remove(it) }
        val cells = Board.PLAYER_SETUP_ROWS
            .flatMap { r -> (0 until Board.COLS).map { c -> Position(c, r) } }
            .shuffled()
        val ranks = STANDARD_ARMY.flatMap { (rank, n) -> List(n) { rank } }.shuffled()
        ranks.forEachIndexed { i, rank -> game.board.place(cells[i], Piece(Side.PLAYER, rank)) }
        remaining = STANDARD_ARMY.keys.associateWith { 0 }
        pickedRank = null
        say(AnnotatedString("Army placed randomly. Tap a piece to remove it, or press Auto place again."), false)
        bump()
    }

    fun startGame() {
        val error = game.start()
        if (error != null) {
            say(AnnotatedString(error), true)
            return
        }
        phase = Phase.PLAY
        say(AnnotatedString("Your move."), false)
        bump()
    }

    fun tapBoard(pos: Position) {
        if (phase != Phase.PLAY) return

        val from = selected
        if (from != null && pos in legal) {
            playerMove(from, pos)
            return
        }

        if (game.board.pieceAt(pos)?.side == Side.PLAYER) {
            selected = pos
            legal = game.legalMoves(pos)
        } else {
            selected = null
            legal = emptyList()
        }
        bump()
    }

    private fun playerMove(from: Position, to: Position) {
        selected = null
        legal = emptyList()
        val parts = mutableListOf<AnnotatedString>()

        val first = game.move(from, to)
        if (first is MoveResult.Challenge) parts += describe(first)
        animate(setOf(from, to), to)
        game.winner?.let { finish(it, parts); return }

        val move = Ai(level).chooseMove(game.board)
        if (move == null) {
            finish(Side.PLAYER, parts)
            return
        }

        val reply = game.move(move.first, move.second)
        if (reply is MoveResult.Challenge) parts += describe(reply)
        animate(setOf(move.first, move.second), move.second)
        game.winner?.let { finish(it, parts); return }

        say(joined(parts, AnnotatedString("Your move.")), true)
        bump()
    }

    /** Flashes the squares involved and pops the piece that landed. */
    private fun animate(squares: Set<Position>, landing: Position) {
        flashing = squares
        arrived = landing.takeIf { game.board.pieceAt(it) != null }
        bump()
        viewModelScope.launch {
            delay(700)
            flashing = emptySet()
            arrived = null
        }
    }

    private fun finish(winner: Side, parts: List<AnnotatedString>) {
        phase = Phase.OVER
        selected = null
        legal = emptyList()

        val tail = buildAnnotatedString {
            if (winner == Side.PLAYER) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Victory!") }
                append(" Next game is level ${level + 1}.")
            } else {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("The computer wins.") }
                append(" Difficulty resets to level 1.")
            }
        }

        if (winner == Side.PLAYER) {
            wins++
            level++
        } else {
            losses++
            level = 1
        }
        best = maxOf(best, level)
        progress.level = level
        progress.wins = wins
        progress.losses = losses
        progress.best = best

        say(joined(parts, tail), true)
        bump()
    }

    private fun describe(r: MoveResult.Challenge): AnnotatedString {
        val mine = r.attacker.side == Side.PLAYER
        val who = if (mine) "You" else "The computer"
        val attacker = if (mine) "your ${r.attacker.rank.label}" else "an enemy piece"
        return buildAnnotatedString {
            append("$who attacked with $attacker ")
            when (r.outcome) {
                Outcome.ATTACKER_WINS -> {
                    append("and won. Eaten piece: a ")
                    bold(r.defender.rank.label)
                    append(if (r.defender.rank == Rank.FLAG) ". The flag was captured!" else ".")
                }
                Outcome.DEFENDER_WINS -> {
                    append("and lost. Eaten piece: a ")
                    bold(r.attacker.rank.label)
                    append(".")
                }
                Outcome.BOTH_REMOVED -> {
                    append("; both were removed. Eaten pieces: ")
                    bold(r.attacker.rank.label)
                    append(" and ")
                    bold(r.defender.rank.label)
                    append(".")
                }
            }
        }
    }

    private fun joined(parts: List<AnnotatedString>, tail: AnnotatedString? = null): AnnotatedString =
        buildAnnotatedString {
            (parts + listOfNotNull(tail)).forEachIndexed { i, p ->
                if (i > 0) append("\n")
                append(p)
            }
        }

    private fun say(text: AnnotatedString, isBanner: Boolean) {
        message = text
        banner = isBanner
    }

    fun openGuide() { showGuide = true }
    fun closeGuide() { showGuide = false }

    fun toggleDark() {
        dark = !dark
        progress.dark = dark
    }

    /** One row per rank: name, what it beats, and what beats it. The Flag is left out. */
    fun guideRows(): List<Triple<String, String, String>> =
        Rank.entries.filter { it != Rank.FLAG }.map { r ->
            val others = Rank.entries.filter { it != Rank.FLAG && it != r }
            val beatsList = others.filter { Combat.beats(r, it) }.joinToString(", ") { it.label }
            val beatenBy = others.filter { Combat.beats(it, r) }.joinToString(", ") { it.label }
            Triple(r.label, beatsList.ifEmpty { "—" }, beatenBy.ifEmpty { "—" })
        }

    private fun bump() {
        version++
    }
}

private fun AnnotatedString.Builder.bold(text: String) {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text) }
}