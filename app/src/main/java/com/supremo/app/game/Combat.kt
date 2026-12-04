package com.supremo.app.game

enum class Outcome {
    ATTACKER_WINS,   // defender removed, attacker moves onto the square
    DEFENDER_WINS,   // attacker removed, defender keeps its square
    BOTH_REMOVED     // equal ranks: both removed
}

object Combat {

    /** True if an attacking piece of rank [a] beats a defending piece of rank [b]. */
    fun beats(a: Rank, b: Rank): Boolean = when {
        b == Rank.FLAG -> true              // any piece captures the Flag
        a == Rank.FLAG -> false             // the Flag can't attack
        a == Rank.SPY -> b.isOfficer        // Spies beat officers
        b == Rank.SPY -> a == Rank.PRIVATE  // only a Private beats a Spy
        else -> a.strength > b.strength
    }

    fun resolve(attacker: Rank, defender: Rank): Outcome = when {
        defender == Rank.FLAG -> Outcome.ATTACKER_WINS
        attacker == defender -> Outcome.BOTH_REMOVED
        beats(attacker, defender) -> Outcome.ATTACKER_WINS
        beats(defender, attacker) -> Outcome.DEFENDER_WINS
        else -> Outcome.BOTH_REMOVED
    }

    fun capturesFlag(attacker: Rank, defender: Rank, outcome: Outcome): Boolean =
        defender == Rank.FLAG && outcome == Outcome.ATTACKER_WINS
}