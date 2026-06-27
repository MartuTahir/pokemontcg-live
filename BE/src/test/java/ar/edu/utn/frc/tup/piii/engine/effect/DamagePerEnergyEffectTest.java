package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DamagePerEnergyEffectTest {

    // ── Active target ────────────────────────────────────────────────────────

    @Test
    @DisplayName("target ACTIVE con 3 energías → 3 × 10 = 30 daño (3 counters)")
    void activeTarget_dealsCountersPerEnergy() {
        CardInPlay defender = pokemonWith(energy(), energy(), energy());
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(),
                List.of(TargetRef.active(Player.TWO)));

        new DamagePerEnergyEffect(10).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isEqualTo(3);
    }

    @Test
    @DisplayName("target ACTIVE con 0 energías → 0 counters")
    void activeTarget_zeroEnergies_isNoOp() {
        CardInPlay defender = pokemon();
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(),
                List.of(TargetRef.active(Player.TWO)));

        new DamagePerEnergyEffect(10).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isZero();
    }

    // ── Bench target ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("target BENCH con 2 energías → 2 counters")
    void benchTarget_dealsCountersPerEnergy() {
        CardInPlay benchPokemon = pokemonWith(energy(), energy());
        AttackContext ctx = context(pokemon(), pokemon(), List.of(), List.of(benchPokemon),
                List.of(TargetRef.bench(Player.TWO, 0)));

        new DamagePerEnergyEffect(10).applyPostDamage(ctx);

        assertThat(benchPokemon.getDamageCounters()).isEqualTo(2);
    }

    @Test
    @DisplayName("target BENCH con 0 energías → 0 counters")
    void benchTarget_zeroEnergies_isNoOp() {
        CardInPlay benchPokemon = pokemon();
        AttackContext ctx = context(pokemon(), pokemon(), List.of(), List.of(benchPokemon),
                List.of(TargetRef.bench(Player.TWO, 0)));

        new DamagePerEnergyEffect(10).applyPostDamage(ctx);

        assertThat(benchPokemon.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("no toca al activo atacante ni a otros bench")
    void doesNotTouchOtherSlots() {
        CardInPlay attacker = pokemonWith(energy());
        CardInPlay defender = pokemonWith(energy());
        CardInPlay bench0 = pokemonWith(energy(), energy());
        CardInPlay bench1 = pokemon();
        AttackContext ctx = context(attacker, defender, List.of(), List.of(bench0, bench1),
                List.of(TargetRef.bench(Player.TWO, 0)));

        new DamagePerEnergyEffect(10).applyPostDamage(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
        assertThat(defender.getDamageCounters()).isZero();
        assertThat(bench1.getDamageCounters()).isZero();
        assertThat(bench0.getDamageCounters()).isEqualTo(2);
    }

    // ── Defensive / edge cases ────────────────────────────────────────────────

    @Test
    @DisplayName("selectedTargets vacío — no-op")
    void emptyTargets_isNoOp() {
        CardInPlay defender = pokemonWith(energy());
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(), List.of());

        new DamagePerEnergyEffect(10).applyPostDamage(ctx);

        assertThat(defender.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("benchIndex fuera de rango — no-op")
    void outOfRangeBenchIndex_isNoOp() {
        AttackContext ctx = context(pokemon(), pokemon(), List.of(), List.of(pokemon()),
                List.of(TargetRef.bench(Player.TWO, 9)));

        new DamagePerEnergyEffect(10).applyPostDamage(ctx);
        // no exception
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op")
    void otherHooks_areNoOp() {
        CardInPlay defender = pokemonWith(energy(), energy());
        AttackContext ctx = context(pokemon(), defender, List.of(), List.of(),
                List.of(TargetRef.active(Player.TWO)));

        DamagePerEnergyEffect effect = new DamagePerEnergyEffect(10);
        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(defender.getDamageCounters()).isZero();
    }

    // ── Constructor validation ─────────────────────────────────────────────────

    @Test
    @DisplayName("constructor rechaza damagePerEnergy no múltiplo de 10")
    void constructor_rejectsNonMultipleOfTen() {
        assertThatThrownBy(() -> new DamagePerEnergyEffect(15))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("constructor rechaza damagePerEnergy cero o negativo")
    void constructor_rejectsZeroOrNegative() {
        assertThatThrownBy(() -> new DamagePerEnergyEffect(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DamagePerEnergyEffect(-10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static Card energy() {
        return Card.builder().id("fire-energy").name("Fire Energy")
                .elementType(ElementType.FIRE).build();
    }

    private static CardInPlay pokemon() {
        return CardInPlay.builder().card(Card.builder().hp(100).build()).build();
    }

    private static CardInPlay pokemonWith(Card... energies) {
        return CardInPlay.builder()
                .card(Card.builder().hp(100).build())
                .attachedEnergies(new ArrayList<>(List.of(energies)))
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
