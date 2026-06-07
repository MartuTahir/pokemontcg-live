package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;

/**
 * Step 2 of RF-01c. When the attacker is {@link StatusCondition#CONFUNDIDO},
 * flip a coin: heads continues the chain unchanged, tails aborts the attack
 * and the attacker takes 30 HP of self-damage (3 damage counters, RF-01e).
 *
 * <p>Reuses the engine's {@link CoinFlipper} so the same scripted double can
 * drive the burn/sleep flips of {@code StatusEffectManager} and the confusion
 * flip here under test.</p>
 */
public class ConfusionCheckHandler implements AttackHandler {

    /** RF-01e: confusion self-hit on tails is 3 damage counters (30 HP). */
    private static final int CONFUSION_SELF_DAMAGE = 30;

    private final CoinFlipper coinFlipper;

    public ConfusionCheckHandler(CoinFlipper coinFlipper) {
        this.coinFlipper = coinFlipper;
    }

    @Override
    public void handle(AttackContext ctx) {
        if (!ctx.getAttacker().getConditions().contains(StatusCondition.CONFUNDIDO)) {
            return;
        }
        if (coinFlipper.flip()) {
            return; // heads: the attack proceeds normally.
        }
        ctx.setAborted(true);
        ctx.setAdditionalAttackerDamage(CONFUSION_SELF_DAMAGE);
    }
}
