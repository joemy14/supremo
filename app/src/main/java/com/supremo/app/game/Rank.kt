package com.supremo.app.game

enum class Side { PLAYER, COMPUTER }

/**
 * Ranks ordered from weakest to strongest for normal challenges.
 * FLAG and SPY have special handling in Combat.kt.
 */
enum class Rank(val label: String, val strength: Int) {
    FLAG("Flag", 0),
    SPY("Spy", 0),
    PRIVATE("Private", 1),
    SERGEANT("Sergeant", 2),
    LIEUTENANT_2("2nd Lieutenant", 3),
    LIEUTENANT_1("1st Lieutenant", 4),
    CAPTAIN("Captain", 5),
    MAJOR("Major", 6),
    LT_COLONEL("Lieutenant Colonel", 7),
    COLONEL("Colonel", 8),
    GENERAL_1("1-Star General", 9),
    GENERAL_2("2-Star General", 10),
    GENERAL_3("3-Star General", 11),
    GENERAL_4("4-Star General", 12),
    GENERAL_5("5-Star General", 13);

    /** Officers are everything from Sergeant upward. */
    val isOfficer: Boolean get() = strength >= SERGEANT.strength
}

data class Piece(
    val side: Side,
    val rank: Rank,
    val revealed: Boolean = false
)

/** The exact number of each rank in one army (21 total). */
val STANDARD_ARMY: Map<Rank, Int> = mapOf(
    Rank.FLAG to 1,
    Rank.SPY to 2,
    Rank.PRIVATE to 6,
    Rank.SERGEANT to 1,
    Rank.LIEUTENANT_2 to 1,
    Rank.LIEUTENANT_1 to 1,
    Rank.CAPTAIN to 1,
    Rank.MAJOR to 1,
    Rank.LT_COLONEL to 1,
    Rank.COLONEL to 1,
    Rank.GENERAL_1 to 1,
    Rank.GENERAL_2 to 1,
    Rank.GENERAL_3 to 1,
    Rank.GENERAL_4 to 1,
    Rank.GENERAL_5 to 1
)
