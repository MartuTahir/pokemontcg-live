package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;

/**
 * Post-damage attack effect that applies one Special Condition to the Defending
 * Pokemon only when a coin flip is heads.
 */
public class CoinFlipConditionEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffects;
    private final CoinFlipper coinFlipper;
    private final StatusCondition condition;

    public CoinFlipConditionEffect(
            StatusEffectManager statusEffects,
            CoinFlipper coinFlipper,
            StatusCondition condition) {
        this.statusEffects = statusEffects;
        this.coinFlipper = coinFlipper;
        this.condition = condition;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        if (coinFlipper.flip()) {
            statusEffects.apply(ctx.getDefender(), condition);
        }
    }
}
