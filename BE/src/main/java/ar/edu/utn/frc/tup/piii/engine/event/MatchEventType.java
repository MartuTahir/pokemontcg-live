package ar.edu.utn.frc.tup.piii.engine.event;

/**
 * Kinds of relevant match events broadcast to both clients (RF-06, Observer).
 */
public enum MatchEventType {

    // RF-01a — interactive match setup (#349).
    /** Asks a specific player to choose HEADS or TAILS (15 s timeout). */
    COIN_FLIP_QUESTION,
    MULLIGAN_DECLARED,
    MULLIGAN_BONUS_DRAWN,
    COIN_FLIP_RESOLVED,
    /** Asks the coin-flip winner to decide who takes the first turn (15 s timeout). */
    CHOOSE_STARTER_QUESTION,
    /** Both players may now place their Active Pokémon (30 s timeout). */
    SETUP_PLACEMENT_START,
    MATCH_SETUP_COMPLETED,

    TURN_STARTED,
    ATTACK_RESOLVED,
    CONDITION_APPLIED,
    KNOCKOUT,
    PRIZE_TAKEN,
    MATCH_FINISHED
}
