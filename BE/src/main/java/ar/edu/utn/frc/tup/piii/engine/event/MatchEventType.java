package ar.edu.utn.frc.tup.piii.engine.event;

/**
 * Kinds of relevant match events broadcast to both clients (RF-06, Observer).
 */
public enum MatchEventType {

    // RF-01a — match setup (#303).
    MULLIGAN_DECLARED,
    COIN_FLIP_RESOLVED,
    MATCH_SETUP_COMPLETED,

    TURN_STARTED,
    ATTACK_RESOLVED,
    CONDITION_APPLIED,
    KNOCKOUT,
    PRIZE_TAKEN,
    MATCH_FINISHED
}
