package ar.edu.utn.frc.tup.piii.engine.attack;

import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Resolves a validated {@link AttackAction}: computes damage, applies it as
 * counters, runs the knock-out aftermath and publishes the resulting match
 * events (Observer, RF-06).
 *
 * <p>Extracted from {@code DefaultGameEngine} (#199): the facade only validates
 * and dispatches, so the whole {@code damage → knock-out → events} chain — and
 * its coupling to those packages — lives here instead of inflating the engine's
 * imports and {@code CouplingBetweenObjects}.</p>
 */
@FunctionalInterface
public interface AttackProcessor {

    /**
     * Resolves an already-validated attack against the current {@link GameState},
     * mutating it with the damage/KO outcome and notifying listeners.
     *
     * @param state  the current game state (mutated in place)
     * @param action the validated attack to resolve
     * @return {@link ValidationResult#ok()} once the attack has been applied
     */
    ValidationResult process(GameState state, AttackAction action);
}
