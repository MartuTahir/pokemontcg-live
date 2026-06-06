package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;

/**
 * Step 5 of RF-01c: cancel modifiers (effects that nullify weakness, damage
 * boosts, etc. before damage is computed). No-op for now: it lets the chain
 * continue unchanged.
 *
 * <p>TODO (#91): apply any active modifier-cancelling effects.</p>
 */
public class CancelModifiersHandler implements AttackHandler {

    @Override
    public void handle(AttackContext ctx) {
        // No-op: see #91. Intentionally does not read or mutate the context.
    }
}
