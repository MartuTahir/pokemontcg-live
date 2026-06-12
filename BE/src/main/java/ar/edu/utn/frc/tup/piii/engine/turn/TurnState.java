package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * One phase of a turn modelled as a State-pattern state (GoF, RNF-04 / RF-01b).
 * Each concrete state owns two things: the automatic effect of entering its
 * phase ({@link #onEnter}) and the single legal forward transition
 * ({@link #next}). Illegal transitions are rejected by the state itself, so the
 * {@link DefaultTurnManager} never has to encode the phase order in a {@code switch}.
 *
 * <p>States are stateless singletons (flyweights): all per-match data lives in
 * the {@link GameState} they receive, never in the state object.</p>
 */
interface TurnState {

    /** The {@link TurnPhase} this state represents. */
    TurnPhase phase();

    /**
     * Runs the automatic effect of entering this phase, mutating the state in
     * place (e.g. the mandatory draw in DRAW, the between-turns processing in
     * BETWEEN_TURNS). MAIN and ATTACK have no automatic effect.
     *
     * @param state   current match state, mutated in place
     * @param context the collaborators the phase may need
     */
    void onEnter(GameState state, TurnContext context);

    /**
     * The next phase reached by {@code advancePhase}.
     *
     * @return the following {@link TurnState}
     * @throws IllegalStateException if no forward transition is legal from this
     *         phase (ATTACK and BETWEEN_TURNS end the turn via {@code endTurn},
     *         not {@code advancePhase})
     */
    TurnState next();
}
