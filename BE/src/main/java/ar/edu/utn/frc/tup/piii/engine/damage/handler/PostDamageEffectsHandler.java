package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;

/**
 * Step 7 of RF-01c: post-damage effects (special conditions inflicted, energy
 * discards, bench damage, healing, ...). Runs after damage is computed. No-op
 * for now: it lets the chain continue unchanged.
 *
 * <p>TODO (#91): apply the attack's post-damage effects.</p>
 */
public class PostDamageEffectsHandler implements AttackHandler {

    @Override
    public void handle(AttackContext ctx) {
        // No-op: see #91. Intentionally does not read or mutate the context.
    }
}
