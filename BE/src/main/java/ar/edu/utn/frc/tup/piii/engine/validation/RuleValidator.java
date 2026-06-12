package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Validates every player action against the current game state and the rules
 * (RF-01). The backend is the single source of truth: no action is executed
 * until this approves it (RF-03).
 *
 * <p>Core engine component, coverage target ≥ 90% (architecture.md).</p>
 */
@FunctionalInterface
public interface RuleValidator {

    /**
     * Checks whether an action is legal in the given state.
     *
     * @param state  current match state
     * @param action the action the player is attempting
     * @return {@link ValidationResult#ok()} if legal, otherwise an invalid
     *         result with an actionable message (RNF-06)
     */
    ValidationResult validate(GameState state, PlayerAction action);
}
