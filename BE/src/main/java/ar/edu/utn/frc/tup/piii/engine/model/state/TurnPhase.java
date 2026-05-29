package ar.edu.utn.frc.tup.piii.engine.model.state;

/**
 * Phases of a single turn, in strict order (State pattern, RNF-04).
 *
 * <p>Order and rules defined in RF-01b. The {@code TurnManager} controls the
 * transitions {@code DRAW -> MAIN -> ATTACK -> BETWEEN_TURNS}.</p>
 */
public enum TurnPhase {

    /** Mandatory draw of 1 card (RF-01b fase 1). The starting player skips it on turn 1. */
    DRAW,

    /** Optional actions in any order (RF-01b fase 2). */
    MAIN,

    /** Attack with the Active Pokémon; ends the turn automatically (RF-01b fase 3). */
    ATTACK,

    /** Special conditions are processed, then KO and victory checks (RF-01b entre turnos). */
    BETWEEN_TURNS
}
