package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Contractual test for the RF-01c steps that are still no-ops (steps 3, 5 and
 * 7 — pending #91 paths for selections, modifier cancellation and post-damage
 * effects). Each must leave the context untouched: it neither aborts the chain
 * nor changes the running damage nor writes self-damage.
 *
 * <p>Steps 2 ({@code ConfusionCheckHandler}) and 4 ({@code AttackPrerequisitesHandler})
 * are no longer no-ops; their behaviour is pinned in their own dedicated tests.</p>
 */
class NoOpHandlersTest {

    private static final List<AttackHandler> NO_OPS = List.of(
            new AttackerSelectionsHandler(),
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
