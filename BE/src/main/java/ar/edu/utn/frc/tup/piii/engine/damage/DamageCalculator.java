package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Implements the exact damage-calculation sequence of RF-01c: base damage,
 * attacker modifiers, weakness (×2), resistance (−20), defender modifiers and
 * damage counters.
 *
 * <p>High-level engine component called by the {@code TurnManager} once an
 * attack action has been approved by the {@code RuleValidator}. Internally it
 * delegates the per-step resolution to an {@link AttackPipeline} (Chain of
 * Responsibility, RNF-04), so this contract stays free of pipeline plumbing
 * (Dependency Inversion). Coverage target ≥ 90% (architecture.md).</p>
 */
public interface DamageCalculator {

    /**
     * Computes the final damage of the active attacker's chosen attack against
     * the opponent's active Pokémon in the given state, following RF-01c.
     *
     * @param state  current match state; read-only for this computation
     * @param attack the attack the active Pokémon is using (must belong to it)
     * @return the resulting damage in HP (already a multiple of 10, RF-01c)
     */
    int compute(GameState state, Attack attack);
}
