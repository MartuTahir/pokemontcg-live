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
 * RF-01c step 5.5. The handler owns no damage rule itself: it resolves the
 * attack's {@link AttackEffectStrategy} by name and invokes only the
 * conditional-damage hook. Attacks without a registered strategy fall through
 * the {@code NoEffect} null-object and leave the context untouched.
 */
class DamageModifiersHandlerTest {

    @Test
    @DisplayName("Ataque sin strategy registrada → ctx intacto, extraBaseDamage 0")
    void unregisteredAttack_leavesContextUntouched() {
        AttackEffectRegistry emptyRegistry = new AttackEffectRegistry(Map.of());
        AttackContext ctx = contextFor("Tackle", 50);

        new DamageModifiersHandler(emptyRegistry).handle(ctx);

        assertThat(ctx.isAborted()).isFalse();
        assertThat(ctx.getExtraBaseDamage()).isZero();
    }

    @Test
    @DisplayName("Strategy registrada → invoca applyDamageModifier con el ctx correcto, y solo ese hook")
    void registeredAttack_invokesOnlyTheDamageModifierHookWithTheContext() {
        RecordingStrategy strategy = new RecordingStrategy();
        AttackEffectRegistry registry =
                new AttackEffectRegistry(Map.of("Blaze Ball", strategy));
        AttackContext ctx = contextFor("Blaze Ball", 0);

        new DamageModifiersHandler(registry).handle(ctx);

        assertThat(strategy.damageModifierCtx).isSameAs(ctx);
        assertThat(strategy.selectionsCtx).isNull();
        assertThat(strategy.cancelModifiersCtx).isNull();
        assertThat(strategy.postDamageCtx).isNull();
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
        private AttackContext damageModifierCtx;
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
        public void applyDamageModifier(AttackContext ctx) {
            this.damageModifierCtx = ctx;
        }

        @Override
        public void applyPostDamage(AttackContext ctx) {
            this.postDamageCtx = ctx;
        }
    }
}
