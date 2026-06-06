package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;

/**
 * Step 4 of RF-01c: attack prerequisites (extra conditions the attack requires
 * to be usable). No-op for now: it lets the chain continue unchanged.
 *
 * <p>TODO (#91): evaluate the attack's prerequisites and abort when unmet.</p>
 */
public class AttackPrerequisitesHandler implements AttackHandler {

    @Override
    public void handle(AttackContext ctx) {
        // No-op: see #91. Intentionally does not read or mutate the context.
    }
}
