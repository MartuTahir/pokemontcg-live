package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@DisplayName("EnergyTransfer — primitivas de zona para la familia ATTACH_ENERGY (#467)")
class EnergyTransferTest {

    @Nested
    @DisplayName("isEnergy")
    class IsEnergy {

        @ParameterizedTest
        @EnumSource(value = CardType.class, names = {"ENERGIA_BASICA", "ENERGIA_ESPECIAL"})
        @DisplayName("reconoce energías básicas y especiales como energía")
        void recognizesBasicAndSpecialEnergy(CardType type) {
            assertThat(EnergyTransfer.isEnergy(card("e", type, null))).isTrue();
        }

        @ParameterizedTest
        @EnumSource(value = CardType.class, names = {"POKEMON_BASICO", "ENTRENADOR_OBJETO"})
        @DisplayName("no reconoce Pokémon ni Entrenadores como energía")
        void rejectsNonEnergy(CardType type) {
            assertThat(EnergyTransfer.isEnergy(card("c", type, null))).isFalse();
        }

        @Test
        @DisplayName("null no es energía")
        void nullIsNotEnergy() {
            assertThat(EnergyTransfer.isEnergy(null)).isFalse();
        }
    }

    @Nested
    @DisplayName("isBasicEnergy")
    class IsBasicEnergy {

        @Test
        @DisplayName("básica del elemento pedido coincide")
        void basicOfWantedElementMatches() {
            assertThat(EnergyTransfer.isBasicEnergy(basicEnergy("f", ElementType.FIRE), ElementType.FIRE))
                    .isTrue();
        }

        @Test
        @DisplayName("básica de otro elemento no coincide")
        void basicOfOtherElementDoesNotMatch() {
            assertThat(EnergyTransfer.isBasicEnergy(basicEnergy("f", ElementType.FIRE), ElementType.WATER))
                    .isFalse();
        }

        @Test
        @DisplayName("element null acepta cualquier energía básica")
        void nullElementMatchesAnyBasic() {
            assertThat(EnergyTransfer.isBasicEnergy(basicEnergy("f", ElementType.FIRE), null)).isTrue();
        }

        @Test
        @DisplayName("una energía especial nunca es básica, ni con element null")
        void specialEnergyIsNeverBasic() {
            assertThat(EnergyTransfer.isBasicEnergy(card("s", CardType.ENERGIA_ESPECIAL, null), null))
                    .isFalse();
        }

        @Test
        @DisplayName("null no es energía básica")
        void nullIsNotBasic() {
            assertThat(EnergyTransfer.isBasicEnergy(null, null)).isFalse();
        }
    }

    @Nested
    @DisplayName("takeBasicEnergy")
    class TakeBasicEnergy {

        @Test
        @DisplayName("saca la primera básica del elemento pedido y la quita de la zona")
        void takesFirstMatchingAndRemovesIt() {
            List<Card> discard = new ArrayList<>(List.of(
                    basicEnergy("w1", ElementType.WATER),
                    basicEnergy("f1", ElementType.FIRE),
                    basicEnergy("f2", ElementType.FIRE)));

            Optional<Card> taken = EnergyTransfer.takeBasicEnergy(discard, ElementType.FIRE);

            assertThat(taken).map(Card::getId).contains("f1");
            assertThat(discard).extracting(Card::getId).containsExactly("w1", "f2");
        }

        @Test
        @DisplayName("element null saca la primera energía básica cualquiera")
        void nullElementTakesFirstBasic() {
            List<Card> discard = new ArrayList<>(List.of(
                    basicEnergy("w1", ElementType.WATER),
                    basicEnergy("f1", ElementType.FIRE)));

            Optional<Card> taken = EnergyTransfer.takeBasicEnergy(discard, null);

            assertThat(taken).map(Card::getId).contains("w1");
            assertThat(discard).extracting(Card::getId).containsExactly("f1");
        }

        @Test
        @DisplayName("saltea especiales y no-energías; toma la básica que coincide")
        void skipsSpecialAndNonEnergy() {
            List<Card> discard = new ArrayList<>(List.of(
                    card("p", CardType.POKEMON_BASICO, null),
                    card("s", CardType.ENERGIA_ESPECIAL, null),
                    basicEnergy("l1", ElementType.LIGHTNING)));

            Optional<Card> taken = EnergyTransfer.takeBasicEnergy(discard, ElementType.LIGHTNING);

            assertThat(taken).map(Card::getId).contains("l1");
            assertThat(discard).extracting(Card::getId).containsExactly("p", "s");
        }

        @Test
        @DisplayName("sin coincidencia devuelve vacío y no modifica la zona")
        void noMatchReturnsEmptyAndLeavesZoneIntact() {
            List<Card> discard = new ArrayList<>(List.of(basicEnergy("w1", ElementType.WATER)));

            Optional<Card> taken = EnergyTransfer.takeBasicEnergy(discard, ElementType.FIRE);

            assertThat(taken).isEmpty();
            assertThat(discard).extracting(Card::getId).containsExactly("w1");
        }

        @Test
        @DisplayName("funciona sobre el mazo (Deque), no solo el descarte")
        void worksOverDeck() {
            Deque<Card> deck = new ArrayDeque<>(List.of(
                    card("p", CardType.POKEMON_BASICO, null),
                    basicEnergy("g1", ElementType.GRASS)));

            Optional<Card> taken = EnergyTransfer.takeBasicEnergy(deck, ElementType.GRASS);

            assertThat(taken).map(Card::getId).contains("g1");
            assertThat(deck).extracting(Card::getId).containsExactly("p");
        }

        @Test
        @DisplayName("zona null o vacía devuelve vacío")
        void nullOrEmptyZoneReturnsEmpty() {
            assertThat(EnergyTransfer.takeBasicEnergy(null, ElementType.FIRE)).isEmpty();
            assertThat(EnergyTransfer.takeBasicEnergy(new ArrayList<>(), ElementType.FIRE)).isEmpty();
        }
    }

    @Nested
    @DisplayName("pollTopCard")
    class PollTopCard {

        @Test
        @DisplayName("saca y devuelve la carta de arriba (extremo de robo)")
        void removesAndReturnsTop() {
            Deque<Card> deck = new ArrayDeque<>(List.of(
                    card("top", CardType.POKEMON_BASICO, null),
                    card("mid", CardType.POKEMON_BASICO, null),
                    basicEnergy("bottom", ElementType.FIRE)));

            Optional<Card> top = EnergyTransfer.pollTopCard(deck);

            assertThat(top).map(Card::getId).contains("top");
            assertThat(deck).extracting(Card::getId).containsExactly("mid", "bottom");
        }

        @Test
        @DisplayName("mazo vacío o null devuelve vacío")
        void emptyOrNullDeckReturnsEmpty() {
            assertThat(EnergyTransfer.pollTopCard(new ArrayDeque<>())).isEmpty();
            assertThat(EnergyTransfer.pollTopCard(null)).isEmpty();
        }
    }

    @Nested
    @DisplayName("detachFirstEnergy")
    class DetachFirstEnergy {

        @Test
        @DisplayName("quita y devuelve la primera energía adherida")
        void detachesFirstAttached() {
            CardInPlay pokemon = pokemonWithEnergies(
                    basicEnergy("e1", ElementType.PSYCHIC),
                    basicEnergy("e2", ElementType.PSYCHIC));

            Optional<Card> moved = EnergyTransfer.detachFirstEnergy(pokemon);

            assertThat(moved).map(Card::getId).contains("e1");
            assertThat(pokemon.getAttachedEnergies()).extracting(Card::getId).containsExactly("e2");
        }

        @Test
        @DisplayName("Pokémon sin energías devuelve vacío")
        void noEnergyReturnsEmpty() {
            CardInPlay pokemon = pokemonWithEnergies();

            assertThat(EnergyTransfer.detachFirstEnergy(pokemon)).isEmpty();
        }

        @Test
        @DisplayName("Pokémon null devuelve vacío")
        void nullPokemonReturnsEmpty() {
            assertThat(EnergyTransfer.detachFirstEnergy(null)).isEmpty();
        }
    }

    @Nested
    @DisplayName("attach")
    class Attach {

        @Test
        @DisplayName("agrega la energía a la pila de adheridas del Pokémon")
        void attachesEnergyToPokemon() {
            CardInPlay pokemon = pokemonWithEnergies(basicEnergy("e1", ElementType.METAL));

            EnergyTransfer.attach(pokemon, basicEnergy("e2", ElementType.METAL));

            assertThat(pokemon.getAttachedEnergies()).extracting(Card::getId)
                    .containsExactly("e1", "e2");
        }

        @Test
        @DisplayName("destino null lanza NPE")
        void nullDestinationThrows() {
            assertThatNullPointerException()
                    .isThrownBy(() -> EnergyTransfer.attach(null, basicEnergy("e", ElementType.FIRE)));
        }

        @Test
        @DisplayName("energía null lanza NPE")
        void nullEnergyThrows() {
            assertThatNullPointerException()
                    .isThrownBy(() -> EnergyTransfer.attach(pokemonWithEnergies(), null));
        }
    }

    // --- fixtures ---

    private static Card card(String id, CardType type, ElementType element) {
        return Card.builder().id(id).type(type).elementType(element).build();
    }

    private static Card basicEnergy(String id, ElementType element) {
        return card(id, CardType.ENERGIA_BASICA, element);
    }

    private static CardInPlay pokemonWithEnergies(Card... energies) {
        return CardInPlay.builder()
                .card(card("xy1-1", CardType.POKEMON_BASICO, null))
                .attachedEnergies(new ArrayList<>(List.of(energies)))
                .build();
    }
}
