package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Orchestrates the turn phases ({@code DRAW -> MAIN -> ATTACK -> BETWEEN_TURNS})
 * and the state transitions of a match (State pattern, RNF-04 / RF-01b).
 *
 * <p>Knows its collaborators (RuleValidator, StatusEffectManager,
 * VictoryConditionChecker) only through their interfaces. Coverage target ≥ 80%.</p>
 */
public interface TurnManager {

    /**
     * Begins the current player's turn at the {@code DRAW} phase, applying the
     * mandatory draw (and the turn-1 exception for the starting player, RF-01b).
     *
     * @param state current match state, mutated in place
     */
    void startTurn(GameState state);

    /**
     * Advances to the next phase within the current turn.
     *
     * @param state current match state, mutated in place
     */
    void advancePhase(GameState state);

    /**
     * Runs the {@code BETWEEN_TURNS} processing (RF-01e order, then KO and
     * victory checks) and passes the turn to the opponent.
     *
     * @param state current match state, mutated in place
     */
    void endTurn(GameState state);
}
