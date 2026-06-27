package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CancelDefenderModifiersEffectTest {

    @Test
    @DisplayName("cancelAll setea allDefenderEffectsCancelled (implica Weakness y Resistance)")
    void cancelAll_setsAllFlag() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(false, false, true).applyCancelModifiers(ctx);

        assertThat(ctx.isAllDefenderEffectsCancelled()).isTrue();
    }

    @Test
    @DisplayName("cancelResistance setea solo resistanceCancelled")
    void cancelResistance_setsOnlyResistance() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(false, true, false).applyCancelModifiers(ctx);

        assertThat(ctx.isResistanceCancelled()).isTrue();
        assertThat(ctx.isWeaknessCancelled()).isFalse();
        assertThat(ctx.isAllDefenderEffectsCancelled()).isFalse();
    }

    @Test
    @DisplayName("cancelWeakness setea solo weaknessCancelled")
    void cancelWeakness_setsOnlyWeakness() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(true, false, false).applyCancelModifiers(ctx);

        assertThat(ctx.isWeaknessCancelled()).isTrue();
        assertThat(ctx.isResistanceCancelled()).isFalse();
        assertThat(ctx.isAllDefenderEffectsCancelled()).isFalse();
    }

    @Test
    @DisplayName("cancelWeakness + cancelResistance setea ambos flags puntuales")
    void cancelWeaknessAndResistance_setsBoth() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(true, true, false).applyCancelModifiers(ctx);

        assertThat(ctx.isWeaknessCancelled()).isTrue();
        assertThat(ctx.isResistanceCancelled()).isTrue();
        assertThat(ctx.isAllDefenderEffectsCancelled()).isFalse();
    }

    @Test
    @DisplayName("cancelAll tiene prioridad: setea el flag global aunque vengan los puntuales")
    void cancelAll_takesPrecedence() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(true, true, true).applyCancelModifiers(ctx);

        assertThat(ctx.isAllDefenderEffectsCancelled()).isTrue();
    }

    @Test
    @DisplayName("applySelections y applyPostDamage son no-op para esta leaf")
    void otherHooks_areNoOp() {
        AttackContext ctx = AttackContext.builder().build();
        CancelDefenderModifiersEffect effect = new CancelDefenderModifiersEffect(true, true, true);

        effect.applySelections(ctx);
        effect.applyPostDamage(ctx);

        assertThat(ctx.isWeaknessCancelled()).isFalse();
        assertThat(ctx.isResistanceCancelled()).isFalse();
        assertThat(ctx.isAllDefenderEffectsCancelled()).isFalse();
    }
}
