package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;

/**
 * Post-damage effect for attacks that apply the same Special Condition to both
 * Active Pokemon.
 */
public class InflictBothActiveConditionEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffects;
    private final StatusCondition condition;

    public InflictBothActiveConditionEffect(StatusEffectManager statusEffects, StatusCondition condition) {
        this.statusEffects = statusEffects;
        this.condition = condition;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        statusEffects.apply(ctx.getAttacker(), condition);
        statusEffects.apply(ctx.getDefender(), condition);
    }
}
