package ar.edu.utn.frc.tup.piii.engine.model.state;

/**
 * Lifecycle states of a match (State pattern, RNF-04).
 *
 * <p>Transitions are driven by the {@code TurnManager}. See docs/product.md
 * ({@code MatchState}) and RF-03.</p>
 */
public enum MatchState {

    /** Created by one player, waiting for a second to join. */
    WAITING,

    /** Both connected: mulligan, initial placement and prize dealing (RF-01a). */
    SETUP,

    /** Match in progress; the turn cycles through {@link TurnPhase}. */
    ACTIVE,

    /** A winner has been determined (RF-01f). */
    FINISHED
}
