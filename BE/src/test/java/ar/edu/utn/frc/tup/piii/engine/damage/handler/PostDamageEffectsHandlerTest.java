package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RF-01c step 7. The handler owns no effect rule itself: it resolves the
 * attack's {@link AttackEffectStrategy} by name and invokes only the
 * post-damage hook (where condition-inflicting strategies delegate to the
 * {@code StatusEffectManager}). Attacks without a registered strategy fall
 * through the {@code NoEffect} null-object and leave the context untouched.
 */
class PostDamageEffectsHandlerTest {

    @Test
    @DisplayName("Ataque sin strategy registrada → ctx intacto")
    void unregisteredAttack_leavesContextUntouched() {
        AttackEffectRegistry emptyRegistry = new AttackEffectRegistry(Map.of());
        AttackContext ctx = contextFor("Tackle", 50);

        new PostDamageEffectsHandler(emptyRegistry).handle(ctx);

        assertThat(ctx.isAborted()).isFalse();
        assertThat(ctx.getDamage()).isEqualTo(50);
        assertThat(ctx.getAdditionalAttackerDamage()).isZero();
    }

    @Test
    @DisplayName("Strategy registrada → invoca applyPostDamage con el ctx correcto, y solo ese hook")
    void registeredAttack_invokesOnlyThePostDamageHookWithTheContext() {
        RecordingStrategy strategy = new RecordingStrategy();
        AttackEffectRegistry registry =
                new AttackEffectRegistry(Map.of("Poison Sting", strategy));
        AttackContext ctx = contextFor("Poison Sting", 30);

        new PostDamageEffectsHandler(registry).handle(ctx);

        assertThat(strategy.postDamageCtx).isSameAs(ctx);
        assertThat(strategy.selectionsCtx).isNull();
        assertThat(strategy.cancelModifiersCtx).isNull();
    }

    // --- helpers ------------------------------------------------------------

    private static AttackContext contextFor(String attackName, int damage) {
        return AttackContext.builder()
                .attack(Attack.builder().name(attackName).build())
                .damage(damage)
                .build();
    }

    /** Records which hooks ran and with which context. */
    private static final class RecordingStrategy implements AttackEffectStrategy {
        private AttackContext selectionsCtx;
        private AttackContext cancelModifiersCtx;
        private AttackContext postDamageCtx;

        @Override
        public void applySelections(AttackContext ctx) {
            this.selectionsCtx = ctx;
        }

        @Override
        public void applyCancelModifiers(AttackContext ctx) {
            this.cancelModifiersCtx = ctx;
        }

        @Override
        public void applyPostDamage(AttackContext ctx) {
            this.postDamageCtx = ctx;
        }
    }
}
