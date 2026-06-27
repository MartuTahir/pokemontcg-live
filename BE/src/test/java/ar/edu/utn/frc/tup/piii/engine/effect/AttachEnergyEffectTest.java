package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("AttachEnergyEffect — adjuntar energía desde deck/discard (#467)")
class AttachEnergyEffectTest {

    /** DeckShuffler que registra cuántas veces se invocó. */
    private final int[] shuffleCount = {0};
    private final DeckShuffler recordingShuffler = deck -> shuffleCount[0]++;

    @Nested
    @DisplayName("DECK_SEARCH -> SELF (Flame Charge / Energy Glide)")
    class DeckSearchSelf {

        @Test
        @DisplayName("busca la energía del tipo en el mazo, la adjunta al activo y baraja")
        void searchesAttachesAndShuffles() {
            CardInPlay attacker = pokemon("xy1-27");
            PlayerState side = side(attacker,
                    deck(pokemonCard("p"), basicEnergy("w", ElementType.WATER), basicEnergy("f", ElementType.FIRE)),
                    discard());
            AttackContext ctx = ctx(attacker, side, List.of());

            new AttachEnergyEffect(EnergySource.DECK_SEARCH, ElementType.FIRE, AttachDestination.SELF, recordingShuffler)
                    .applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).containsExactly("f");
            assertThat(side.getDeckPile()).extracting(Card::getId).containsExactly("p", "w");
            assertThat(shuffleCount[0]).isEqualTo(1);
        }

        @Test
        @DisplayName("sin energía del tipo no adjunta nada pero igual baraja")
        void noMatchStillShuffles() {
            CardInPlay attacker = pokemon("xy1-27");
            PlayerState side = side(attacker, deck(basicEnergy("w", ElementType.WATER)), discard());
            AttackContext ctx = ctx(attacker, side, List.of());

            new AttachEnergyEffect(EnergySource.DECK_SEARCH, ElementType.FIRE, AttachDestination.SELF, recordingShuffler)
                    .applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).isEmpty();
            assertThat(side.getDeckPile()).hasSize(1);
            assertThat(shuffleCount[0]).isEqualTo(1);
        }

        @Test
        @DisplayName("attackerSide null es no-op (no baraja)")
        void nullSideIsNoOp() {
            CardInPlay attacker = pokemon("xy1-27");
            AttackContext ctx = AttackContext.builder().attacker(attacker).build();

            new AttachEnergyEffect(EnergySource.DECK_SEARCH, ElementType.FIRE, AttachDestination.SELF, recordingShuffler)
                    .applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).isEmpty();
            assertThat(shuffleCount[0]).isZero();
        }
    }

    @Nested
    @DisplayName("DECK_SEARCH -> SELECTED (Gather Energy / Geomancy)")
    class DeckSearchSelected {

        @Test
        @DisplayName("Gather Energy — cualquier básica (type null) al Pokémon elegido")
        void anyBasicToChosenPokemon() {
            CardInPlay benchTarget = pokemon("b0");
            PlayerState side = side(pokemon("xy1-89"),
                    deck(pokemonCard("p"), basicEnergy("g", ElementType.GRASS)),
                    discard());
            side.getBench().add(benchTarget);
            AttackContext ctx = ctx(side.getActivePokemon(), side, List.of(TargetRef.bench(Player.ONE, 0)));

            new AttachEnergyEffect(EnergySource.DECK_SEARCH, null, AttachDestination.SELECTED, recordingShuffler)
                    .applyPostDamage(ctx);

            assertThat(benchTarget.getAttachedEnergies()).extracting(Card::getId).containsExactly("g");
            assertThat(shuffleCount[0]).isEqualTo(1);
        }

        @Test
        @DisplayName("Geomancy — una Fairy a cada uno de los 2 benchados, baraja una sola vez")
        void geomancyAttachesOnePerTargetShufflesOnce() {
            CardInPlay b0 = pokemon("b0");
            CardInPlay b1 = pokemon("b1");
            PlayerState side = side(pokemon("xy1-96"),
                    deck(basicEnergy("y1", ElementType.FAIRY), basicEnergy("y2", ElementType.FAIRY), basicEnergy("w", ElementType.WATER)),
                    discard());
            side.getBench().addAll(List.of(b0, b1));
            AttackContext ctx = ctx(side.getActivePokemon(), side,
                    List.of(TargetRef.bench(Player.ONE, 0), TargetRef.bench(Player.ONE, 1)));

            new AttachEnergyEffect(EnergySource.DECK_SEARCH, ElementType.FAIRY, AttachDestination.SELECTED, recordingShuffler)
                    .applyPostDamage(ctx);

            assertThat(b0.getAttachedEnergies()).extracting(Card::getId).containsExactly("y1");
            assertThat(b1.getAttachedEnergies()).extracting(Card::getId).containsExactly("y2");
            assertThat(side.getDeckPile()).extracting(Card::getId).containsExactly("w");
            assertThat(shuffleCount[0]).isEqualTo(1);
        }

        @Test
        @DisplayName("Geomancy con una sola Fairy: el primero recibe, el segundo no")
        void geomancyPartialWhenDeckShort() {
            CardInPlay b0 = pokemon("b0");
            CardInPlay b1 = pokemon("b1");
            PlayerState side = side(pokemon("xy1-96"), deck(basicEnergy("y1", ElementType.FAIRY)), discard());
            side.getBench().addAll(List.of(b0, b1));
            AttackContext ctx = ctx(side.getActivePokemon(), side,
                    List.of(TargetRef.bench(Player.ONE, 0), TargetRef.bench(Player.ONE, 1)));

            new AttachEnergyEffect(EnergySource.DECK_SEARCH, ElementType.FAIRY, AttachDestination.SELECTED, recordingShuffler)
                    .applyPostDamage(ctx);

            assertThat(b0.getAttachedEnergies()).extracting(Card::getId).containsExactly("y1");
            assertThat(b1.getAttachedEnergies()).isEmpty();
        }

        @Test
        @DisplayName("sin selección no adjunta nada (no baraja: no se buscó en el mazo)")
        void noSelectionNoOp() {
            PlayerState side = side(pokemon("xy1-89"), deck(basicEnergy("g", ElementType.GRASS)), discard());
            AttackContext ctx = ctx(side.getActivePokemon(), side, List.of());

            new AttachEnergyEffect(EnergySource.DECK_SEARCH, null, AttachDestination.SELECTED, recordingShuffler)
                    .applyPostDamage(ctx);

            assertThat(side.getDeckPile()).hasSize(1);
            assertThat(shuffleCount[0]).isZero();
        }
    }

    @Nested
    @DisplayName("DISCARD -> SELECTED (Oblivion Wing)")
    class DiscardSelected {

        @Test
        @DisplayName("adjunta la energía del descarte al benchado elegido y NO baraja")
        void attachesFromDiscardNoShuffle() {
            CardInPlay benchTarget = pokemon("b0");
            PlayerState side = side(pokemon("xy1-78"), deck(),
                    discard(basicEnergy("d", ElementType.DARKNESS), pokemonCard("p")));
            side.getBench().add(benchTarget);
            AttackContext ctx = ctx(side.getActivePokemon(), side, List.of(TargetRef.bench(Player.ONE, 0)));

            new AttachEnergyEffect(EnergySource.DISCARD, ElementType.DARKNESS, AttachDestination.SELECTED, null)
                    .applyPostDamage(ctx);

            assertThat(benchTarget.getAttachedEnergies()).extracting(Card::getId).containsExactly("d");
            assertThat(side.getDiscardPile()).extracting(Card::getId).containsExactly("p");
            assertThat(shuffleCount[0]).isZero();
        }

        @Test
        @DisplayName("sin esa energía en el descarte no adjunta nada")
        void noMatchingEnergyNoOp() {
            CardInPlay benchTarget = pokemon("b0");
            PlayerState side = side(pokemon("xy1-78"), deck(), discard(basicEnergy("w", ElementType.WATER)));
            side.getBench().add(benchTarget);
            AttackContext ctx = ctx(side.getActivePokemon(), side, List.of(TargetRef.bench(Player.ONE, 0)));

            new AttachEnergyEffect(EnergySource.DISCARD, ElementType.DARKNESS, AttachDestination.SELECTED, null)
                    .applyPostDamage(ctx);

            assertThat(benchTarget.getAttachedEnergies()).isEmpty();
            assertThat(side.getDiscardPile()).extracting(Card::getId).containsExactly("w");
        }
    }

    @Nested
    @DisplayName("DECK_TOP -> SELF (Dig Out)")
    class DeckTopSelf {

        @Test
        @DisplayName("si el tope es la energía del tipo, la adjunta y la saca del mazo")
        void topIsMatchingEnergyAttaches() {
            CardInPlay attacker = pokemon("xy1-60");
            PlayerState side = side(attacker,
                    deck(basicEnergy("ft", ElementType.FIGHTING), pokemonCard("p")), discard());
            AttackContext ctx = ctx(attacker, side, List.of());

            new AttachEnergyEffect(EnergySource.DECK_TOP, ElementType.FIGHTING, AttachDestination.SELF, null)
                    .applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).containsExactly("ft");
            assertThat(side.getDeckPile()).extracting(Card::getId).containsExactly("p");
            assertThat(side.getDiscardPile()).isEmpty();
        }

        @Test
        @DisplayName("si el tope NO es esa energía, va al descarte y no se adjunta nada")
        void topNotMatchingGoesToDiscard() {
            CardInPlay attacker = pokemon("xy1-60");
            PlayerState side = side(attacker,
                    deck(basicEnergy("w", ElementType.WATER), pokemonCard("p")), discard());
            AttackContext ctx = ctx(attacker, side, List.of());

            new AttachEnergyEffect(EnergySource.DECK_TOP, ElementType.FIGHTING, AttachDestination.SELF, null)
                    .applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).isEmpty();
            assertThat(side.getDiscardPile()).extracting(Card::getId).containsExactly("w");
            assertThat(side.getDeckPile()).extracting(Card::getId).containsExactly("p");
        }

        @Test
        @DisplayName("mazo vacío es no-op")
        void emptyDeckNoOp() {
            CardInPlay attacker = pokemon("xy1-60");
            PlayerState side = side(attacker, deck(), discard());
            AttackContext ctx = ctx(attacker, side, List.of());

            new AttachEnergyEffect(EnergySource.DECK_TOP, ElementType.FIGHTING, AttachDestination.SELF, null)
                    .applyPostDamage(ctx);

            assertThat(attacker.getAttachedEnergies()).isEmpty();
            assertThat(side.getDiscardPile()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Constructor")
    class Constructor {

        @Test
        @DisplayName("DECK_SEARCH sin DeckShuffler lanza IllegalArgumentException")
        void deckSearchRequiresShuffler() {
            assertThatThrownBy(() ->
                    new AttachEnergyEffect(EnergySource.DECK_SEARCH, ElementType.FIRE, AttachDestination.SELF, null))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("DISCARD y DECK_TOP no requieren DeckShuffler")
        void discardAndDeckTopAllowNullShuffler() {
            new AttachEnergyEffect(EnergySource.DISCARD, ElementType.WATER, AttachDestination.SELECTED, null);
            new AttachEnergyEffect(EnergySource.DECK_TOP, ElementType.FIGHTING, AttachDestination.SELF, null);
        }
    }

    @Test
    @DisplayName("EnergyTransfer.attach rechaza energía null (sanity de la primitiva)")
    void attachRejectsNullEnergy() {
        assertThatNullPointerException()
                .isThrownBy(() -> EnergyTransfer.attach(pokemon("x"), null));
    }

    // --- fixtures ---

    private static Card pokemonCard(String id) {
        return Card.builder().id(id).type(CardType.POKEMON_BASICO).build();
    }

    private static Card basicEnergy(String id, ElementType element) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).elementType(element).build();
    }

    private static CardInPlay pokemon(String id) {
        return CardInPlay.builder()
                .card(pokemonCard(id))
                .attachedEnergies(new ArrayList<>())
                .build();
    }

    private static java.util.Deque<Card> deck(Card... cards) {
        return new ArrayDeque<>(Arrays.asList(cards));
    }

    private static List<Card> discard(Card... cards) {
        return new ArrayList<>(Arrays.asList(cards));
    }

    private static PlayerState side(CardInPlay active, java.util.Deque<Card> deck, List<Card> discard) {
        return PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>())
                .deckPile(deck)
                .discardPile(discard)
                .build();
    }

    private static AttackContext ctx(CardInPlay attacker, PlayerState side, List<TargetRef> selected) {
        return AttackContext.builder()
                .attacker(attacker)
                .attackerSide(side)
                .selectedTargets(selected)
                .build();
    }
}
