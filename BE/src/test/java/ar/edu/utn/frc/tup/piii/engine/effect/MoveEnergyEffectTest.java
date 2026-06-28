package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("MoveEnergyEffect — mover una energía Activo -> banca del mismo lado (#467)")
class MoveEnergyEffectTest {

    @Nested
    @DisplayName("Side.OWN — Y Cyclone")
    class Own {

        @Test
        @DisplayName("mueve la primera energía del activo propio al benchado elegido")
        void movesFirstEnergyToChosenOwnBench() {
            CardInPlay attacker = pokemonWith(energy("e1"), energy("e2"));
            CardInPlay benchTarget = pokemonWith();
            AttackContext ctx = context(attacker, pokemonWith(),
                    Arrays.asList(pokemonWith(), benchTarget), List.of(),
                    List.of(TargetRef.bench(Player.ONE, 1)));

            new MoveEnergyEffect(MoveEnergyEffect.Side.OWN).applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).containsExactly("e2");
            assertThat(benchTarget.getAttachedEnergies()).extracting(Card::getId).containsExactly("e1");
        }

        @Test
        @DisplayName("activo sin energía es no-op (no rompe ni inventa cartas)")
        void noEnergyOnActiveIsNoOp() {
            CardInPlay attacker = pokemonWith();
            CardInPlay benchTarget = pokemonWith();
            AttackContext ctx = context(attacker, pokemonWith(),
                    List.of(benchTarget), List.of(),
                    List.of(TargetRef.bench(Player.ONE, 0)));

            new MoveEnergyEffect(MoveEnergyEffect.Side.OWN).applyPostDamage(ctx);

            assertThat(benchTarget.getAttachedEnergies()).isEmpty();
        }

        @Test
        @DisplayName("sin destino elegido es no-op y la energía queda en el activo")
        void noSelectionKeepsEnergyOnActive() {
            CardInPlay attacker = pokemonWith(energy("e1"));
            CardInPlay benchTarget = pokemonWith();
            AttackContext ctx = context(attacker, pokemonWith(),
                    List.of(benchTarget), List.of(), List.of());

            new MoveEnergyEffect(MoveEnergyEffect.Side.OWN).applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).containsExactly("e1");
            assertThat(benchTarget.getAttachedEnergies()).isEmpty();
        }

        @Test
        @DisplayName("slot de banca vacío (null) es no-op, no pierde la energía")
        void nullBenchSlotKeepsEnergy() {
            CardInPlay attacker = pokemonWith(energy("e1"));
            AttackContext ctx = context(attacker, pokemonWith(),
                    Arrays.asList((CardInPlay) null), List.of(),
                    List.of(TargetRef.bench(Player.ONE, 0)));

            new MoveEnergyEffect(MoveEnergyEffect.Side.OWN).applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).containsExactly("e1");
        }

        @Test
        @DisplayName("índice de banca fuera de rango es no-op")
        void outOfRangeBenchIndexIsNoOp() {
            CardInPlay attacker = pokemonWith(energy("e1"));
            CardInPlay benchTarget = pokemonWith();
            AttackContext ctx = context(attacker, pokemonWith(),
                    List.of(benchTarget), List.of(),
                    List.of(TargetRef.bench(Player.ONE, 5)));

            new MoveEnergyEffect(MoveEnergyEffect.Side.OWN).applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).containsExactly("e1");
            assertThat(benchTarget.getAttachedEnergies()).isEmpty();
        }

        @Test
        @DisplayName("un target al Activo (no banca) es no-op")
        void activeTargetIsNoOp() {
            CardInPlay attacker = pokemonWith(energy("e1"));
            CardInPlay benchTarget = pokemonWith();
            AttackContext ctx = context(attacker, pokemonWith(),
                    List.of(benchTarget), List.of(),
                    List.of(TargetRef.active(Player.ONE)));

            new MoveEnergyEffect(MoveEnergyEffect.Side.OWN).applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).containsExactly("e1");
            assertThat(benchTarget.getAttachedEnergies()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Side.OPPONENT — Tricky Steps")
    class Opponent {

        @Test
        @DisplayName("mueve la primera energía del activo rival a su banca elegida")
        void movesFirstEnergyToChosenOppBench() {
            CardInPlay defender = pokemonWith(energy("d1"), energy("d2"));
            CardInPlay oppBenchTarget = pokemonWith();
            AttackContext ctx = context(pokemonWith(), defender,
                    List.of(), List.of(oppBenchTarget),
                    List.of(TargetRef.bench(Player.TWO, 0)));

            new MoveEnergyEffect(MoveEnergyEffect.Side.OPPONENT).applyPostDamage(ctx);

            assertThat(defender.getAttachedEnergies()).extracting(Card::getId).containsExactly("d2");
            assertThat(oppBenchTarget.getAttachedEnergies()).extracting(Card::getId).containsExactly("d1");
        }

        @Test
        @DisplayName("\"you may\" declinado (sin selección) es no-op")
        void mayDeclineIsNoOp() {
            CardInPlay defender = pokemonWith(energy("d1"));
            CardInPlay oppBenchTarget = pokemonWith();
            AttackContext ctx = context(pokemonWith(), defender,
                    List.of(), List.of(oppBenchTarget), List.of());

            new MoveEnergyEffect(MoveEnergyEffect.Side.OPPONENT).applyPostDamage(ctx);

            assertThat(defender.getAttachedEnergies()).extracting(Card::getId).containsExactly("d1");
            assertThat(oppBenchTarget.getAttachedEnergies()).isEmpty();
        }

        @Test
        @DisplayName("no toca la banca propia")
        void doesNotTouchOwnBench() {
            CardInPlay defender = pokemonWith(energy("d1"));
            CardInPlay ownBench = pokemonWith();
            CardInPlay oppBenchTarget = pokemonWith();
            AttackContext ctx = context(pokemonWith(), defender,
                    List.of(ownBench), List.of(oppBenchTarget),
                    List.of(TargetRef.bench(Player.TWO, 0)));

            new MoveEnergyEffect(MoveEnergyEffect.Side.OPPONENT).applyPostDamage(ctx);

            assertThat(ownBench.getAttachedEnergies()).isEmpty();
            assertThat(oppBenchTarget.getAttachedEnergies()).extracting(Card::getId).containsExactly("d1");
        }
    }

    // --- fixtures ---

    private static Card energy(String id) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).elementType(ElementType.DARKNESS).build();
    }

    private static CardInPlay pokemonWith(Card... energies) {
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-1").type(CardType.POKEMON_BASICO).build())
                .attachedEnergies(new ArrayList<>(List.of(energies)))
                .build();
    }

    private static AttackContext context(
            CardInPlay attacker, CardInPlay defender,
            List<CardInPlay> attackerBench, List<CardInPlay> oppBench,
            List<TargetRef> selectedTargets) {
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attackerBench(new ArrayList<>(attackerBench))
                .oppBench(new ArrayList<>(oppBench))
                .selectedTargets(selectedTargets)
                .build();
    }
}
