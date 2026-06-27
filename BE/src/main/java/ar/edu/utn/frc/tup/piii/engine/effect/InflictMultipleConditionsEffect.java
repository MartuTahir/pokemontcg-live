package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.List;

/**
 * Post-damage effect that applies several Special Conditions to the Defending
 * Pokemon in printed order.
 */
public class InflictMultipleConditionsEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffects;
    private final List<StatusCondition> conditions;

    public InflictMultipleConditionsEffect(
            StatusEffectManager statusEffects,
            List<StatusCondition> conditions) {
        this.statusEffects = statusEffects;
        this.conditions = List.copyOf(conditions);
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        for (StatusCondition condition : conditions) {
            statusEffects.apply(ctx.getDefender(), condition);
        }
    }
}
