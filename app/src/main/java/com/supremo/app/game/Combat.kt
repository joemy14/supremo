package com.supremo.app.game

enum class Outcome {
    ATTACKER_WINS,   // defender removed, attacker keeps its square
    DEFENDER_WINS,   // attacker removed, defender keeps its square
    BOTH_REMOVED     // equal ranks: both pieces removed
}

object Combat {

    /** True if an attacking piece of rank [a] beats a defending piece of rank [b]. */
    private fun beats(a: Rank, b: Rank): Boolean = when {
        // Any piece captures the Flag.
        b == Rank.FLAG -> true
        // A Flag can't win a challenge against a piece other than a Flag.
        a == Rank.FLAG -> false
        // Spies beat every officer, but lose to a Private.
        a == Rank.SPY -> b.isOfficer
        // Only a Private beats a Spy.
        b == Rank.SPY -> a == Rank.PRIVATE
        // Everything else: higher strength wins.
        else -> a.strength > b.strength
    }

    /** Resolves a challenge. Any piece captures the Flag, otherwise equal ranks remove each other. */
    fun resolve(attacker: Rank, defender: Rank): Outcome = when {
        defender == Rank.FLAG -> Outcome.ATTACKER_WINS
        attacker == defender -> Outcome.BOTH_REMOVED
        beats(attacker, defender) -> Outcome.ATTACKER_WINS
        beats(defender, attacker) -> Outcome.DEFENDER_WINS
        else -> Outcome.BOTH_REMOVED
    }

    /** A challenge that captures the Flag ends the game. */
    fun capturesFlag(attacker: Rank, defender: Rank, outcome: Outcome): Boolean =
        defender == Rank.FLAG && outcome == Outcome.ATTACKER_WINS
}
