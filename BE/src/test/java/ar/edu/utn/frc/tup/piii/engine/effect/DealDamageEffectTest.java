package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DealDamageEffectTest {

    // ── ATTACKER (recoil) ────────────────────────────────────────────────────

    @Test
    @DisplayName("ATTACKER — acumula en additionalAttackerDamage")
    void attacker_accumulatesAdditionalDamage() {
        CardInPlay attacker = pokemon(100);
        AttackContext ctx = context(attacker, pokemon(100), List.of(), List.of());

        new DealDamageEffect(Target.ATTACKER, 10).applyPostDamage(ctx);

        assertThat(ctx.getAdditionalAttackerDamage()).isEqualTo(10);
        assertThat(attacker.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("ATTACKER — se acumula sobre daño previo (ej. confusion + recoil)")
    void attacker_accumulatesOnTopOfExistingDamage() {
        CardInPlay attacker = pokemon(100);
        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(pokemon(100))
                .additionalAttackerDamage(30)
                .attackerBench(new java.util.ArrayList<>())
                .oppBench(new java.util.ArrayList<>())
                .build();

        new DealDamageEffect(Target.ATTACKER, 20).applyPostDamage(ctx);

        assertThat(ctx.getAdditionalAttackerDamage()).isEqualTo(50);
    }

    // ── OWN_BENCH ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("OWN_BENCH — aplica counters a cada slot no-null de la banca propia")
    void ownBench_appliesCountersToAllNonNullSlots() {
        CardInPlay bench1 = pokemon(60);
        CardInPlay bench2 = pokemon(80);
        AttackContext ctx = context(pokemon(100), pokemon(100), Arrays.asList(bench1, null, bench2), List.of());

        new DealDamageEffect(Target.OWN_BENCH, 10).applyPostDamage(ctx);

        assertThat(bench1.getDamageCounters()).isEqualTo(1);
        assertThat(bench2.getDamageCounters()).isEqualTo(1);
    }

    @Test
    @DisplayName("OWN_BENCH — no toca al activo ni a la banca rival")
    void ownBench_doesNotTouchActiveOrOppBench() {
        CardInPlay attacker = pokemon(100);
        CardInPlay defender = pokemon(100);
        CardInPlay oppBench  = pokemon(60);
        AttackContext ctx = context(attacker, defender, List.of(), List.of(oppBench));

        new DealDamageEffect(Target.OWN_BENCH, 10).applyPostDamage(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
        assertThat(defender.getDamageCounters()).isZero();
        assertThat(oppBench.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("OWN_BENCH — banca vacía no produce error")
    void ownBench_emptyBench_isNoOp() {
        AttackContext ctx = context(pokemon(100), pokemon(100), List.of(), List.of());
        new DealDamageEffect(Target.OWN_BENCH, 10).applyPostDamage(ctx);
    }

    @Test
    @DisplayName("OWN_BENCH — slots null son ignorados sin NPE")
    void ownBench_nullSlots_areSkipped() {
        AttackContext ctx = context(pokemon(100), pokemon(100),
                Arrays.asList(null, null, null), List.of());
        new DealDamageEffect(Target.OWN_BENCH, 10).applyPostDamage(ctx);
    }

    // ── OPP_BENCH ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("OPP_BENCH — aplica counters a cada slot no-null de la banca rival")
    void oppBench_appliesCountersToAllNonNullSlots() {
        CardInPlay opp1 = pokemon(60);
        CardInPlay opp2 = pokemon(80);
        AttackContext ctx = context(pokemon(100), pokemon(100), List.of(), Arrays.asList(opp1, null, opp2));

        new DealDamageEffect(Target.OPP_BENCH, 20).applyPostDamage(ctx);

        assertThat(opp1.getDamageCounters()).isEqualTo(2);
        assertThat(opp2.getDamageCounters()).isEqualTo(2);
    }

    @Test
    @DisplayName("OPP_BENCH — no toca al activo ni a la banca propia")
    void oppBench_doesNotTouchActiveOrOwnBench() {
        CardInPlay attacker = pokemon(100);
        CardInPlay defender = pokemon(100);
        CardInPlay ownBench = pokemon(60);
        AttackContext ctx = context(attacker, defender, List.of(ownBench), List.of());

        new DealDamageEffect(Target.OPP_BENCH, 20).applyPostDamage(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
        assertThat(defender.getDamageCounters()).isZero();
        assertThat(ownBench.getDamageCounters()).isZero();
    }

    // ── Validaciones del constructor ─────────────────────────────────────────

    @Test
    @DisplayName("Constructor rechaza Target.DEFENDER")
    void constructor_rejectsDefenderTarget() {
        assertThatThrownBy(() -> new DealDamageEffect(Target.DEFENDER, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Constructor rechaza Target.BOTH_ACTIVE")
    void constructor_rejectsBothActiveTarget() {
        assertThatThrownBy(() -> new DealDamageEffect(Target.BOTH_ACTIVE, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Constructor rechaza amount no múltiplo de 10")
    void constructor_rejectsNonMultipleOfTen() {
        assertThatThrownBy(() -> new DealDamageEffect(Target.ATTACKER, 15))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Constructor rechaza amount cero o negativo")
    void constructor_rejectsZeroOrNegativeAmount() {
        assertThatThrownBy(() -> new DealDamageEffect(Target.ATTACKER, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DealDamageEffect(Target.ATTACKER, -10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op")
    void otherHooks_areNoOp() {
        CardInPlay attacker = pokemon(100);
        AttackContext ctx = context(attacker, pokemon(100), List.of(), List.of());

        DealDamageEffect effect = new DealDamageEffect(Target.ATTACKER, 10);
        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
        assertThat(ctx.getAdditionalAttackerDamage()).isZero();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private static CardInPlay pokemon(int hp) {
        return CardInPlay.builder()
                .card(Card.builder().hp(hp).build())
                .build();
    }

    private static AttackContext context(
            CardInPlay attacker, CardInPlay defender,
            List<CardInPlay> ownBench, List<CardInPlay> oppBench) {
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attackerBench(new java.util.ArrayList<>(ownBench))
                .oppBench(new java.util.ArrayList<>(oppBench))
                .build();
    }
}
