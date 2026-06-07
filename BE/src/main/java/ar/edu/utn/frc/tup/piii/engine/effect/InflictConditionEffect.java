package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;

/**
 * Attack effect that leaves a special condition on the Defending Pokémon after
 * damage (RF-01c step 7), e.g. "El Pokémon Defensor pasa a estar Envenenado".
 * One instance per (attack, condition) pair registered in the
 * {@link AttackEffectRegistry}.
 *
 * <p>Delegates to the {@link StatusEffectManager} so the RF-01e compatibility
 * rules (mutual exclusions, replacements) stay in their single source of
 * truth — this strategy knows nothing about them.</p>
 */
public class InflictConditionEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffects;
    private final StatusCondition condition;

    public InflictConditionEffect(StatusEffectManager statusEffects, StatusCondition condition) {
        this.statusEffects = statusEffects;
        this.condition = condition;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        statusEffects.apply(ctx.getDefender(), condition);
    }
}
