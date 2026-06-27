package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BenchTargetDamageEffectTest {

    // ── Happy path ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("aplica counters al slot de banca elegido")
    void appliesCountersToBenchSlot() {
        CardInPlay bench0 = pokemon(80);
        CardInPlay bench1 = pokemon(60);
        AttackContext ctx = context(pokemon(100), pokemon(100), List.of(), List.of(bench0, bench1),
                List.of(TargetRef.bench(Player.TWO, 1)));

        new BenchTargetDamageEffect(30).applyPostDamage(ctx);

        assertThat(bench0.getDamageCounters()).isZero();
        assertThat(bench1.getDamageCounters()).isEqualTo(3);
    }

    @Test
    @DisplayName("no toca al activo ni a la banca propia")
    void doesNotTouchActiveOrOwnBench() {
        CardInPlay attacker = pokemon(100);
        CardInPlay defender = pokemon(100);
        CardInPlay ownBench = pokemon(60);
        CardInPlay oppBench = pokemon(60);
        AttackContext ctx = context(attacker, defender, List.of(ownBench), List.of(oppBench),
                List.of(TargetRef.bench(Player.TWO, 0)));

        new BenchTargetDamageEffect(30).applyPostDamage(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
        assertThat(defender.getDamageCounters()).isZero();
        assertThat(ownBench.getDamageCounters()).isZero();
        assertThat(oppBench.getDamageCounters()).isEqualTo(3);
    }

    @Test
    @DisplayName("primer slot de bench — index 0")
    void appliesCountersToFirstBenchSlot() {
        CardInPlay bench0 = pokemon(100);
        AttackContext ctx = context(pokemon(100), pokemon(100), List.of(), List.of(bench0),
                List.of(TargetRef.bench(Player.TWO, 0)));

        new BenchTargetDamageEffect(10).applyPostDamage(ctx);

        assertThat(bench0.getDamageCounters()).isEqualTo(1);
    }

    // ── Edge / defensive cases ───────────────────────────────────────────────

    @Test
    @DisplayName("selectedTargets vacío — no-op")
    void emptyTargets_isNoOp() {
        CardInPlay bench0 = pokemon(80);
        AttackContext ctx = context(pokemon(100), pokemon(100), List.of(), List.of(bench0), List.of());

        new BenchTargetDamageEffect(30).applyPostDamage(ctx);

        assertThat(bench0.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("target ACTIVE en lugar de BENCH — no-op (validación de RuleValidator)")
    void activeTarget_isNoOp() {
        CardInPlay defender = pokemon(100);
        AttackContext ctx = context(pokemon(100), defender, List.of(), List.of(),
                List.of(TargetRef.active(Player.TWO)));

        new BenchTargetDamageEffect(30).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("benchIndex fuera de rango — no-op")
    void outOfRangeBenchIndex_isNoOp() {
        AttackContext ctx = context(pokemon(100), pokemon(100), List.of(), List.of(pokemon(80)),
                List.of(TargetRef.bench(Player.TWO, 5)));

        new BenchTargetDamageEffect(30).applyPostDamage(ctx);
        // no exception, no effect
    }

    @Test
    @DisplayName("banca del oponente vacía con índice 0 — no-op")
    void emptyOppBench_isNoOp() {
        AttackContext ctx = context(pokemon(100), pokemon(100), List.of(), List.of(),
                List.of(TargetRef.bench(Player.TWO, 0)));

        new BenchTargetDamageEffect(30).applyPostDamage(ctx);
        // no exception
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op")
    void otherHooks_areNoOp() {
        CardInPlay bench0 = pokemon(80);
        AttackContext ctx = context(pokemon(100), pokemon(100), List.of(), List.of(bench0),
                List.of(TargetRef.bench(Player.TWO, 0)));

        BenchTargetDamageEffect effect = new BenchTargetDamageEffect(30);
        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(bench0.getDamageCounters()).isZero();
    }

    // ── Constructor validation ────────────────────────────────────────────────

    @Test
    @DisplayName("constructor rechaza amount no múltiplo de 10")
    void constructor_rejectsNonMultipleOfTen() {
        assertThatThrownBy(() -> new BenchTargetDamageEffect(15))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("constructor rechaza amount cero o negativo")
    void constructor_rejectsZeroOrNegative() {
        assertThatThrownBy(() -> new BenchTargetDamageEffect(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BenchTargetDamageEffect(-30))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static CardInPlay pokemon(int hp) {
        return CardInPlay.builder()
                .card(Card.builder().hp(hp).build())
                .build();
    }

    private static AttackContext context(CardInPlay attacker, CardInPlay defender,
                                         List<CardInPlay> ownBench, List<CardInPlay> oppBench,
                                         List<TargetRef> targets) {
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attackerBench(new ArrayList<>(ownBench))
                .oppBench(new ArrayList<>(oppBench))
                .selectedTargets(targets)
                .build();
    }
}
