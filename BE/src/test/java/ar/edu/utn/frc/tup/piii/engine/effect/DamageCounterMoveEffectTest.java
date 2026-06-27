package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DamageCounterMoveEffectTest {

    // ── Active → Active ───────────────────────────────────────────────────────

    @Test
    @DisplayName("mueve counters del activo oponente a un bench rival")
    void movesCountersFromActiveToBench() {
        CardInPlay defender = pokemonWithCounters(3);
        CardInPlay bench0 = pokemonWithCounters(0);
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(bench0),
                List.of(TargetRef.active(Player.TWO), TargetRef.bench(Player.TWO, 0)));

        new DamageCounterMoveEffect(1).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isEqualTo(2);
        assertThat(bench0.getDamageCounters()).isEqualTo(1);
    }

    @Test
    @DisplayName("mueve counters de bench a activo rival")
    void movesCountersFromBenchToActive() {
        CardInPlay defender = pokemonWithCounters(0);
        CardInPlay bench0 = pokemonWithCounters(5);
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(bench0),
                List.of(TargetRef.bench(Player.TWO, 0), TargetRef.active(Player.TWO)));

        new DamageCounterMoveEffect(2).applyPostDamage(ctx);

        assertThat(bench0.getDamageCounters()).isEqualTo(3);
        assertThat(defender.getDamageCounters()).isEqualTo(2);
    }

    @Test
    @DisplayName("mueve counters entre dos bench del oponente")
    void movesCountersBetweenBenchSlots() {
        CardInPlay bench0 = pokemonWithCounters(4);
        CardInPlay bench1 = pokemonWithCounters(1);
        AttackContext ctx = context(pokemon(), pokemon(), List.of(), List.of(bench0, bench1),
                List.of(TargetRef.bench(Player.TWO, 0), TargetRef.bench(Player.TWO, 1)));

        new DamageCounterMoveEffect(1).applyPostDamage(ctx);

        assertThat(bench0.getDamageCounters()).isEqualTo(3);
        assertThat(bench1.getDamageCounters()).isEqualTo(2);
    }

    // ── Insufficient counters ─────────────────────────────────────────────────

    @Test
    @DisplayName("source con menos counters que count — mueve lo disponible")
    void movesAllAvailableWhenLessThanCount() {
        CardInPlay defender = pokemonWithCounters(1);
        CardInPlay bench0 = pokemonWithCounters(0);
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(bench0),
                List.of(TargetRef.active(Player.TWO), TargetRef.bench(Player.TWO, 0)));

        new DamageCounterMoveEffect(3).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isZero();
        assertThat(bench0.getDamageCounters()).isEqualTo(1);
    }

    @Test
    @DisplayName("source con 0 counters — no-op")
    void zeroSourceCounters_isNoOp() {
        CardInPlay defender = pokemonWithCounters(0);
        CardInPlay bench0 = pokemonWithCounters(2);
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(bench0),
                List.of(TargetRef.active(Player.TWO), TargetRef.bench(Player.TWO, 0)));

        new DamageCounterMoveEffect(1).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isZero();
        assertThat(bench0.getDamageCounters()).isEqualTo(2);
    }

    // ── Defensive / edge cases ────────────────────────────────────────────────

    @Test
    @DisplayName("menos de 2 targets — no-op")
    void fewerThanTwoTargets_isNoOp() {
        CardInPlay defender = pokemonWithCounters(3);
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(),
                List.of(TargetRef.active(Player.TWO)));

        new DamageCounterMoveEffect(1).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isEqualTo(3);
    }

    @Test
    @DisplayName("selectedTargets vacío — no-op")
    void emptyTargets_isNoOp() {
        CardInPlay defender = pokemonWithCounters(3);
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(), List.of());

        new DamageCounterMoveEffect(1).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isEqualTo(3);
    }

    @Test
    @DisplayName("source y destination son el mismo slot — no-op")
    void sameSourceAndDestination_isNoOp() {
        CardInPlay defender = pokemonWithCounters(3);
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(),
                List.of(TargetRef.active(Player.TWO), TargetRef.active(Player.TWO)));

        new DamageCounterMoveEffect(1).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isEqualTo(3);
    }

    @Test
    @DisplayName("benchIndex fuera de rango — no-op")
    void outOfRangeBenchIndex_isNoOp() {
        CardInPlay defender = pokemonWithCounters(3);
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(),
                List.of(TargetRef.active(Player.TWO), TargetRef.bench(Player.TWO, 5)));

        new DamageCounterMoveEffect(1).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isEqualTo(3);
    }

    @Test
    @DisplayName("no toca al atacante ni a la banca propia")
    void doesNotTouchAttackerOrOwnBench() {
        CardInPlay attacker = pokemonWithCounters(5);
        CardInPlay ownBench = pokemonWithCounters(5);
        CardInPlay defender = pokemonWithCounters(3);
        CardInPlay oppBench = pokemonWithCounters(0);
        AttackContext ctx = context(attacker, defender, List.of(ownBench), List.of(oppBench),
                List.of(TargetRef.active(Player.TWO), TargetRef.bench(Player.TWO, 0)));

        new DamageCounterMoveEffect(1).applyPostDamage(ctx);

        assertThat(attacker.getDamageCounters()).isEqualTo(5);
        assertThat(ownBench.getDamageCounters()).isEqualTo(5);
        assertThat(defender.getDamageCounters()).isEqualTo(2);
        assertThat(oppBench.getDamageCounters()).isEqualTo(1);
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op")
    void otherHooks_areNoOp() {
        CardInPlay defender = pokemonWithCounters(3);
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(pokemonWithCounters(0)),
                List.of(TargetRef.active(Player.TWO), TargetRef.bench(Player.TWO, 0)));

        DamageCounterMoveEffect effect = new DamageCounterMoveEffect(1);
        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(defender.getDamageCounters()).isEqualTo(3);
    }

    // ── Constructor validation ─────────────────────────────────────────────────

    @Test
    @DisplayName("constructor rechaza count cero o negativo")
    void constructor_rejectsZeroOrNegative() {
        assertThatThrownBy(() -> new DamageCounterMoveEffect(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DamageCounterMoveEffect(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static CardInPlay pokemon() {
        return CardInPlay.builder().card(Card.builder().hp(100).build()).build();
    }

    private static CardInPlay pokemonWithCounters(int counters) {
        return CardInPlay.builder()
                .card(Card.builder().hp(100).build())
                .damageCounters(counters)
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
