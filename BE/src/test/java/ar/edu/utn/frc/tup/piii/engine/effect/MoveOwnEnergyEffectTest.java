package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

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

class MoveOwnEnergyEffectTest {

    // ── Happy path ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("mueve la primera energía del activo al bench elegido")
    void movesFirstEnergyFromActiveToChosenBench() {
        Card fireEnergy = energy(ElementType.FIRE);
        CardInPlay attacker = pokemonWith(fireEnergy);
        CardInPlay bench0 = pokemon();
        AttackContext ctx = context(attacker, pokemon(), List.of(bench0), List.of(),
                List.of(TargetRef.bench(Player.ONE, 0)));

        new MoveOwnEnergyEffect().applyPostDamage(ctx);

        assertThat(attacker.getAttachedEnergies()).isEmpty();
        assertThat(bench0.getAttachedEnergies()).containsExactly(fireEnergy);
    }

    @Test
    @DisplayName("con múltiples energías, mueve solo la primera")
    void withMultipleEnergies_movesOnlyFirst() {
        Card fire = energy(ElementType.FIRE);
        Card water = energy(ElementType.WATER);
        CardInPlay attacker = pokemonWith(fire, water);
        CardInPlay bench0 = pokemon();
        AttackContext ctx = context(attacker, pokemon(), List.of(bench0), List.of(),
                List.of(TargetRef.bench(Player.ONE, 0)));

        new MoveOwnEnergyEffect().applyPostDamage(ctx);

        assertThat(attacker.getAttachedEnergies()).containsExactly(water);
        assertThat(bench0.getAttachedEnergies()).containsExactly(fire);
    }

    @Test
    @DisplayName("elige el segundo slot de bench correctamente")
    void targetSecondBenchSlot() {
        Card fire = energy(ElementType.FIRE);
        CardInPlay attacker = pokemonWith(fire);
        CardInPlay bench0 = pokemon();
        CardInPlay bench1 = pokemon();
        AttackContext ctx = context(attacker, pokemon(), List.of(bench0, bench1), List.of(),
                List.of(TargetRef.bench(Player.ONE, 1)));

        new MoveOwnEnergyEffect().applyPostDamage(ctx);

        assertThat(attacker.getAttachedEnergies()).isEmpty();
        assertThat(bench0.getAttachedEnergies()).isEmpty();
        assertThat(bench1.getAttachedEnergies()).containsExactly(fire);
    }

    // ── Edge / defensive cases ────────────────────────────────────────────────

    @Test
    @DisplayName("activo sin energías — no-op")
    void activeWithNoEnergy_isNoOp() {
        CardInPlay attacker = pokemon();
        CardInPlay bench0 = pokemon();
        AttackContext ctx = context(attacker, pokemon(), List.of(bench0), List.of(),
                List.of(TargetRef.bench(Player.ONE, 0)));

        new MoveOwnEnergyEffect().applyPostDamage(ctx);

        assertThat(attacker.getAttachedEnergies()).isEmpty();
        assertThat(bench0.getAttachedEnergies()).isEmpty();
    }

    @Test
    @DisplayName("selectedTargets vacío — no-op")
    void emptyTargets_isNoOp() {
        Card fire = energy(ElementType.FIRE);
        CardInPlay attacker = pokemonWith(fire);
        AttackContext ctx = context(attacker, pokemon(), List.of(), List.of(), List.of());

        new MoveOwnEnergyEffect().applyPostDamage(ctx);

        assertThat(attacker.getAttachedEnergies()).containsExactly(fire);
    }

    @Test
    @DisplayName("benchIndex fuera de rango — no-op, activo conserva la energía")
    void outOfRangeBenchIndex_isNoOp() {
        Card fire = energy(ElementType.FIRE);
        CardInPlay attacker = pokemonWith(fire);
        AttackContext ctx = context(attacker, pokemon(), List.of(pokemon()), List.of(),
                List.of(TargetRef.bench(Player.ONE, 9)));

        new MoveOwnEnergyEffect().applyPostDamage(ctx);

        assertThat(attacker.getAttachedEnergies()).containsExactly(fire);
    }

    @Test
    @DisplayName("no toca al oponente ni a la banca rival")
    void doesNotTouchOpponentOrOppBench() {
        Card fire = energy(ElementType.FIRE);
        CardInPlay attacker = pokemonWith(fire);
        CardInPlay defender = pokemonWith(energy(ElementType.WATER));
        CardInPlay oppBench = pokemonWith(energy(ElementType.LIGHTNING));
        CardInPlay bench0 = pokemon();
        AttackContext ctx = context(attacker, defender, List.of(bench0), List.of(oppBench),
                List.of(TargetRef.bench(Player.ONE, 0)));

        new MoveOwnEnergyEffect().applyPostDamage(ctx);

        assertThat(defender.getAttachedEnergies()).hasSize(1);
        assertThat(oppBench.getAttachedEnergies()).hasSize(1);
        assertThat(bench0.getAttachedEnergies()).containsExactly(fire);
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op")
    void otherHooks_areNoOp() {
        Card fire = energy(ElementType.FIRE);
        CardInPlay attacker = pokemonWith(fire);
        CardInPlay bench0 = pokemon();
        AttackContext ctx = context(attacker, pokemon(), List.of(bench0), List.of(),
                List.of(TargetRef.bench(Player.ONE, 0)));

        MoveOwnEnergyEffect effect = new MoveOwnEnergyEffect();
        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(attacker.getAttachedEnergies()).containsExactly(fire);
        assertThat(bench0.getAttachedEnergies()).isEmpty();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static Card energy(ElementType type) {
        return Card.builder().id(type.name().toLowerCase() + "-energy")
                .name(type.name() + " Energy").elementType(type).build();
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
