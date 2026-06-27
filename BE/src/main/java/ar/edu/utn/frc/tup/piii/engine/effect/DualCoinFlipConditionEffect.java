package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;

/**
 * Post-damage effect for attacks whose text applies one condition on heads and
 * another on tails.
 */
public class DualCoinFlipConditionEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffects;
    private final CoinFlipper coinFlipper;
    private final StatusCondition headsCondition;
    private final StatusCondition tailsCondition;

    public DualCoinFlipConditionEffect(
            StatusEffectManager statusEffects,
            CoinFlipper coinFlipper,
            StatusCondition headsCondition,
            StatusCondition tailsCondition) {
        this.statusEffects = statusEffects;
        this.coinFlipper = coinFlipper;
        this.headsCondition = headsCondition;
        this.tailsCondition = tailsCondition;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        statusEffects.apply(ctx.getDefender(), coinFlipper.flip() ? headsCondition : tailsCondition);
    }
}
