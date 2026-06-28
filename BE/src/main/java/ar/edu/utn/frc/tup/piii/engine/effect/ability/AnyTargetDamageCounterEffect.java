package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectException;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Places a fixed number of damage counters on any target chosen by the player
 * (ACTIVE or BENCH, either side). No Weakness/Resistance applied (#505).
 *
 * <p>This is an ability-side leaf: it consumes {@link EffectContext} (not
 * {@code AttackContext}), so it cannot enter the attack damage pipeline.
 * KOs from counter overflow are detected naturally at end-of-phase by the
 * {@code KnockoutResolver}, consistent with the existing bench-damage precedent.</p>
 */
public final class AnyTargetDamageCounterEffect implements AbilityEffectStrategy {

    private final int counters;

    /**
     * @param counters fixed number of damage counters to place (must be &gt; 0)
     */
    public AnyTargetDamageCounterEffect(int counters) {
        if (counters <= 0) {
            throw new IllegalArgumentException(
                    "AnyTargetDamageCounterEffect requires counters > 0, got: " + counters);
        }
        this.counters = counters;
    }

    @Override
    public void apply(GameState state, EffectContext ctx) {
        CardInPlay target = ctx.primaryTarget()
                .flatMap(ref -> EffectContext.resolve(state, ref))
                .orElseThrow(() -> new AbilityEffectException(
                        "Water Shuriken requires a target slot."));
        target.setDamageCounters(target.getDamageCounters() + counters);
    }
}
