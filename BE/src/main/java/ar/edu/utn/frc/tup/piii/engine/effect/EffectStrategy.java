package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Strategy (RNF-04) that encapsulates the side effect of a Trainer card
 * (Objeto, Partidario, Estadio, Herramienta) or of an attack's effect text
 * (RF-01c step 7). One implementation per card or attack effect.
 *
 * <p>The engine selects the right strategy through an external registry keyed
 * by card or attack identifier, so adding a new card means adding a new
 * implementation — never modifying the engine (Open/Closed Principle).</p>
 *
 * <p><b>Why this name stays generic (#102):</b> this is the root contract for
 * every effect that operates on the whole {@code GameState} — Trainer cards
 * today ({@link TrainerEffectStrategy}), abilities or other state-wide effects
 * tomorrow. Scope-specific naming lives one level down: the Trainer registry is
 * {@link TrainerEffectRegistry}, parallel to {@link AttackEffectRegistry} for
 * {@link AttackEffectStrategy} (a deliberately separate contract over
 * {@code AttackContext}).</p>
 *
 * <p>Implementations read the actor from the given {@link GameState} (e.g.
 * {@code state.getCurrentPlayer()}) and the player's chosen target(s) from the
 * {@link EffectContext} (#101). Effects that need no selection ignore the
 * context; single-target effects use {@code context.resolvePrimary(state)}.
 * Target legality is validated upstream by the {@code RuleValidator} (#59) —
 * strategies stay best-effort and degrade safely on missing targets.</p>
 */
@FunctionalInterface
public interface EffectStrategy {

    /**
     * Applies this strategy's effect to the current match state.
     *
     * @param state   current match state, mutated in place
     * @param context the player's declared selections for this effect; never
     *                {@code null} — {@link EffectContext#none()} when the
     *                effect requires no choice
     */
    void apply(GameState state, EffectContext context);
}
