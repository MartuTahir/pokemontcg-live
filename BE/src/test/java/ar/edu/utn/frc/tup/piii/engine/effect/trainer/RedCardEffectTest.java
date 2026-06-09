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
 * Red Card (xy1-124): the opponent shuffles their hand into their deck and draws
 * 4. Acts on the opponent of the current player; the current player is untouched.
 */
class RedCardEffectTest {

    private final boolean[] shuffled = {false};
    private final DeckShuffler shuffler = deck -> shuffled[0] = true;
    private final RedCardEffect effect = new RedCardEffect(shuffler);

    @Test
    @DisplayName("xy1-124 — declara su id de carta como clave del registry")
    void cardId_isRedCard() {
        assertThat(effect.cardId()).isEqualTo("xy1-124");
    }

    @Test
    @DisplayName("xy1-124 — el rival mezcla su mano en el mazo, baraja y roba 4")
    void apply_opponentShufflesHandAndDraws4() {
        PlayerState me = PlayerState.builder()
                .hand(new ArrayList<>(List.of(card("mine"))))
                .build();
        PlayerState opponent = PlayerState.builder()
                .hand(new ArrayList<>(List.of(card("o1"), card("o2"))))
                .deckPile(deck("d1", "d2", "d3", "d4", "d5"))
                .build();

        effect.apply(gameWith(me, opponent), EffectContext.none());

        assertThat(shuffled[0]).isTrue();
        assertThat(opponent.getHand()).extracting(Card::getId)
                .containsExactly("d1", "d2", "d3", "d4"); // top 4 (no-op shuffle)
        assertThat(opponent.getDeckPile()).extracting(Card::getId)
                .containsExactly("d5", "o1", "o2");
        assertThat(me.getHand()).as("el jugador actual no se toca")
                .extracting(Card::getId).containsExactly("mine");
    }

    // ----- helpers -----

    private GameState gameWith(PlayerState current, PlayerState opponent) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        players.put(Player.TWO, opponent);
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
