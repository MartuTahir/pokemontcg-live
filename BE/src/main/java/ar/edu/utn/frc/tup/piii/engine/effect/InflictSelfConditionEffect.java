package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;

/**
 * Post-damage effect for attacks that leave the attacking Pokemon affected by a
 * Special Condition.
 */
public class InflictSelfConditionEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffects;
    private final StatusCondition condition;

    public InflictSelfConditionEffect(StatusEffectManager statusEffects, StatusCondition condition) {
        this.statusEffects = statusEffects;
        this.condition = condition;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        statusEffects.apply(ctx.getAttacker(), condition);
    }
}
