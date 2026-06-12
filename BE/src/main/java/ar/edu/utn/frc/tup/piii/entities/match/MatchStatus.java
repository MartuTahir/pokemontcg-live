package ar.edu.utn.frc.tup.piii.entities.match;

/**
 * Lifecycle of a persisted {@code MatchEntity}.
 *
 * <p>Distinct from {@code engine.model.state.MatchState}, which holds the
 * runtime state of an in-flight game. {@code MatchStatus} only tracks the
 * persistence-level phase of a match row.</p>
 */
public enum MatchStatus {
    WAITING,
    SETUP,
    ACTIVE,
    FINISHED
}
