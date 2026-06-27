package ar.edu.utn.frc.tup.piii.engine.damage;

import java.util.ArrayList;
import java.util.List;

/**
 * Default {@link AttackPipeline} (RF-01c, Chain of Responsibility, RNF-04).
 *
 * <p>Runs the ordered handlers over a fresh {@link AttackContext}, stopping as
 * soon as a handler aborts the chain (e.g. step 1 when the energy cost is not
 * met). An aborted attack deals no damage; otherwise the damage computed by the
 * chain (step 6) is returned. The handler list is supplied in order via the
 * constructor, so adding or reordering steps never touches this class
 * (Open/Closed).</p>
 */
public class DefaultAttackPipeline implements AttackPipeline {

    private final List<AttackHandler> handlers;

    public DefaultAttackPipeline(List<AttackHandler> handlers) {
        this.handlers = List.copyOf(handlers);
    }

    @Override
    public AttackContext resolveContext(AttackContextInputs inputs) {
        AttackContext ctx = AttackContext.builder()
                .attacker(inputs.getAttacker())
                .defender(inputs.getDefender())
                .attack(inputs.getAttack())
                .selectedTargets(inputs.getSelectedTargets())
                .activeStadium(inputs.getActiveStadium())
                .attackerOwner(inputs.getAttackerOwner())
                .attackerBench(new ArrayList<>(inputs.getAttackerBench()))
                .oppBench(new ArrayList<>(inputs.getOppBench()))
                .attackerSide(inputs.getAttackerSide())
                .defenderSide(inputs.getDefenderSide())
                .build();

        for (AttackHandler handler : handlers) {
            if (ctx.isAborted()) {
                break;
            }
            handler.handle(ctx);
        }

        return ctx;
    }
}
