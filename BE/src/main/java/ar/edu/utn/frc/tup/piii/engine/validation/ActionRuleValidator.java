package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Resource/board rule check for a single {@link PlayerAction} subtype (RF-01b,
 * layer 2). Each implementation owns the rules of exactly one action — bench
 * space, evolution timing, per-turn limits, retreat cost, attack blockers — and
 * reads the action payload plus the per-player state.
 *
 * <p>Extracted from {@code DefaultRuleValidator} (#199, Strategy): the validator
 * stays a thin dispatcher that runs the turn/phase layer and delegates here, so
 * no single class concentrates every rule (PMD {@code GodClass}).</p>
 *
 * @param <A> the action subtype this validator handles
 */
@FunctionalInterface
public interface ActionRuleValidator<A extends PlayerAction> {

    /**
     * Validates the resource/board layer of an action whose turn/phase legality
     * has already been checked by {@code DefaultRuleValidator}.
     *
     * @param state  the current game state (read-only; never mutated, RF-03)
     * @param action the action to validate
     * @return {@link ValidationResult#ok()} if legal, otherwise the reason
     */
    ValidationResult validate(GameState state, A action);
}
