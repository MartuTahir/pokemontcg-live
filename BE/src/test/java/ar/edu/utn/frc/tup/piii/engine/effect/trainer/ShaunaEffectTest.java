package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Shauna (xy1-127): shuffle your hand into your deck, then draw 5. The deck is
 * shuffled through the injected {@link DeckShuffler}; tests use a no-op shuffler
 * so the post-shuffle order (and therefore the exact draw) is asserted.
 */
class ShaunaEffectTest {

    private final boolean[] shuffled = {false};
    private final DeckShuffler shuffler = deck -> shuffled[0] = true;
    private final ShaunaEffect effect = new ShaunaEffect(shuffler);

    @Test
    @DisplayName("xy1-127 — declara su id de carta como clave del registry")
    void cardId_isShauna() {
        assertThat(effect.cardId()).isEqualTo("xy1-127");
    }

    @Test
    @DisplayName("xy1-127 — mezcla la mano en el mazo, baraja y roba 5")
    void apply_shufflesHandIntoDeckAndDraws5() {
        PlayerState player = playerWith(
                new ArrayList<>(List.of(card("h1"), card("h2"))),
                deck("d1", "d2", "d3", "d4", "d5", "d6", "d7"));

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(shuffled[0]).as("debe barajar el mazo").isTrue();
        assertThat(player.getHand()).extracting(Card::getId)
                .containsExactly("d1", "d2", "d3", "d4", "d5"); // top 5 (no-op shuffle)
        assertThat(player.getDeckPile()).extracting(Card::getId)
                .containsExactly("d6", "d7", "h1", "h2"); // remainder + old hand at tail
    }

    @Test
    @DisplayName("xy1-127 — si el mazo se queda sin cartas, roba lo que puede sin fallar")
    void apply_stopsWhenDeckRunsOut() {
        PlayerState player = playerWith(new ArrayList<>(List.of(card("h1"))), deck("d1", "d2"));

        effect.apply(gameWith(player), EffectContext.none());

        // deck after = d1,d2,h1 (3 cards) -> draw all 3, hand has 3, deck empty.
        assertThat(player.getHand()).extracting(Card::getId).containsExactly("d1", "d2", "h1");
        assertThat(player.getDeckPile()).isEmpty();
    }

    // ----- helpers -----

    private PlayerState playerWith(List<Card> hand, Deque<Card> deck) {
        return PlayerState.builder().hand(hand).deckPile(deck).build();
    }

    private GameState gameWith(PlayerState current) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }

    private static Card card(String id) {
        return Card.builder().id(id).build();
    }

    private static Deque<Card> deck(String... ids) {
        Deque<Card> deck = new ArrayDeque<>();
        for (String id : ids) {
            deck.add(card(id));
        }
        return deck;
    }
}
