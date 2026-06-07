package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tripwire for RF-01c steps that are still no-ops. The list is empty since #83
 * completed the pipeline: steps 2 and 4 (confusion check, attack
 * prerequisites) and steps 3, 5 and 7 (selections, modifier cancellation,
 * post-damage effects) all have dedicated behavioural tests now. Add any
 * future no-op step here so its pass-through contract stays pinned.
 */
class NoOpHandlersTest {

    // All RF-01c steps implemented (#60 + #83): nothing left to pin here.
    private static final List<AttackHandler> NO_OPS = List.of();

    @Test
    void noOpHandlersLeaveTheContextUntouched() {
        for (AttackHandler handler : NO_OPS) {
            AttackContext ctx = AttackContext.builder().damage(50).build();

            handler.handle(ctx);

            assertThat(ctx.isAborted())
                    .as("%s must not abort the chain", handler.getClass().getSimpleName())
                    .isFalse();
            assertThat(ctx.getDamage())
                    .as("%s must not change the running damage", handler.getClass().getSimpleName())
                    .isEqualTo(50);
            assertThat(ctx.getAdditionalAttackerDamage())
                    .as("%s must not touch self-damage", handler.getClass().getSimpleName())
                    .isZero();
        }
    }
}
