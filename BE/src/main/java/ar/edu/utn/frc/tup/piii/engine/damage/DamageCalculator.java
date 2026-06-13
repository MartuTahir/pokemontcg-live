package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import java.util.List;

/**
 * Implements the exact damage-calculation sequence of RF-01c: base damage,
 * attacker modifiers, weakness (×2), resistance (−20), defender modifiers and
 * damage counters.
 *
 * <p>High-level engine component called by the game-engine facade (#103) once an
 * attack action has been approved by the {@code RuleValidator}. Internally it
 * delegates the per-step resolution to an {@link AttackPipeline} (Chain of
 * Responsibility, RNF-04), so this contract stays free of pipeline plumbing
 * (Dependency Inversion). Coverage target ≥ 90% (architecture.md).</p>
 */
@FunctionalInterface
public interface DamageCalculator {

    /**
     * Resolves the active attacker's chosen attack against the opponent's active
     * Pokémon, following RF-01c. Returns both the defender damage and the
     * attacker self-damage (RF-01c step 2), so the facade can apply each to the
     * board. The {@code selectedTargets} (#101) are carried to the attack's
     * effect step; this contract does not validate them (that is the
     * {@code RuleValidator}'s job).
     *
     * @param state           current match state; read-only for this computation
     * @param attack          the attack the active Pokémon is using
     * @param selectedTargets the targets the player declared for the attack
     * @return the defender and attacker damage to apply (HP, multiples of 10)
     */
    AttackResolution compute(GameState state, Attack attack, List<TargetRef> selectedTargets);

    /**
     * Convenience overload returning only the defender damage in HP, with no
     * selected targets. Kept for callers that do not need the attacker
     * self-damage.
     *
     * @param state  current match state; read-only for this computation
     * @param attack the attack the active Pokémon is using (must belong to it)
     * @return the resulting defender damage in HP (already a multiple of 10)
     */
    default int compute(GameState state, Attack attack) {
        return compute(state, attack, List.of()).defenderDamage();
    }
}
