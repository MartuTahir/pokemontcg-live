package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;

/**
 * Step 2 of RF-01c: Confusion check. No-op for now: it lets the chain continue
 * unchanged.
 *
 * <p>TODO (#91): integrate with StatusEffectManager + CoinFlipper — a Confused
 * attacker flips a coin; on tails the attack fails and it hits itself.</p>
 */
public class ConfusionCheckHandler implements AttackHandler {

    @Override
    public void handle(AttackContext ctx) {
        // No-op: see #91. Intentionally does not read or mutate the context.
    }
}
