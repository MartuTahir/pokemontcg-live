package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@link RandomDeckShuffler} reorders the deck in place and, under a fixed seed,
 * does so deterministically — the property that lets matches be reproducible
 * (RNF-04). It must preserve every card (a shuffle loses nothing).
 */
class RandomDeckShufflerTest {

    @Test
    @DisplayName("baraja in place y conserva todas las cartas (sin perder ni duplicar)")
    void shuffle_preservesAllCards() {
        Deque<Card> deck = deckOf("xy1-1", "xy1-2", "xy1-3", "xy1-4", "xy1-5");

        new RandomDeckShuffler(new Random(42)).shuffle(deck);

        assertThat(deck).extracting(Card::getId)
                .containsExactlyInAnyOrder("xy1-1", "xy1-2", "xy1-3", "xy1-4", "xy1-5");
    }

    @Test
    @DisplayName("con la misma semilla produce el mismo orden (determinista)")
    void shuffle_isDeterministicUnderSameSeed() {
        Deque<Card> a = deckOf("xy1-1", "xy1-2", "xy1-3", "xy1-4", "xy1-5");
        Deque<Card> b = deckOf("xy1-1", "xy1-2", "xy1-3", "xy1-4", "xy1-5");

        new RandomDeckShuffler(new Random(7)).shuffle(a);
        new RandomDeckShuffler(new Random(7)).shuffle(b);

        assertThat(a).extracting(Card::getId).isEqualTo(idsOf(b));
    }

    @Test
    @DisplayName("mazo vacío: no falla y queda vacío")
    void shuffle_isSafeOnEmptyDeck() {
        Deque<Card> deck = new ArrayDeque<>();

        new RandomDeckShuffler(new Random()).shuffle(deck);

        assertThat(deck).isEmpty();
    }

    private static Deque<Card> deckOf(String... ids) {
        Deque<Card> deck = new ArrayDeque<>();
        for (String id : ids) {
            deck.add(Card.builder().id(id).build());
        }
        return deck;
    }

    private static List<String> idsOf(Deque<Card> deck) {
        return deck.stream().map(Card::getId).toList();
    }
}
