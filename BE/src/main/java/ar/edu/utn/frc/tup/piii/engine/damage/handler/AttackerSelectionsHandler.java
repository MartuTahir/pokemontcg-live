package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;

/**
 * Step 3 of RF-01c: attacker selections (choices the attack asks the attacker
 * to make). No-op for now: it lets the chain continue unchanged.
 *
 * <p>TODO (#91): resolve the attacker's required selections for the attack.</p>
 */
public class AttackerSelectionsHandler implements AttackHandler {

    @Override
    public void handle(AttackContext ctx) {
        // No-op: see #91. Intentionally does not read or mutate the context.
    }
}
