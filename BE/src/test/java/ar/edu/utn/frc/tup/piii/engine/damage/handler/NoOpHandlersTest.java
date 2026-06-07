package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Contractual test for the steps that are still no-ops (RF-01c steps 2, 3, 4, 5
 * and 7 — see #91). Each must leave the context untouched: it neither aborts
 * the chain nor changes the running damage.
 */
class NoOpHandlersTest {

    private static final List<AttackHandler> NO_OPS = List.of(
            new ConfusionCheckHandler(),
            new AttackerSelectionsHandler(),
            new AttackPrerequisitesHandler(),
            new CancelModifiersHandler(),
            new PostDamageEffectsHandler());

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
                    .as("%s must not touch self-damage until #91", handler.getClass().getSimpleName())
                    .isZero();
        }
    }
}
