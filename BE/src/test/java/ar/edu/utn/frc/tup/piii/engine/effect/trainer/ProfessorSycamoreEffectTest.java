package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Professor Sycamore (xy1-122): discards the current player's hand and draws 7,
 * acting only on the actor read from the {@link GameState}.
 */
class ProfessorSycamoreEffectTest {

    private final ProfessorSycamoreEffect effect = new ProfessorSycamoreEffect();

    @Test
    @DisplayName("xy1-122 — declara su id de carta como clave del registry")
    void cardId_isProfessorSycamore() {
        assertThat(effect.cardId()).isEqualTo("xy1-122");
    }

    @Test
    @DisplayName("xy1-122 — descarta la mano y roba 7 del tope del mazo")
    void apply_discardsHandAndDrawsSeven() {
        PlayerState player = playerWith(
                new ArrayList<>(List.of(card("xy1-10"), card("xy1-11"))),
                new ArrayDeque<>(deck(8)));
        GameState state = gameWith(player);

        effect.apply(state, EffectContext.none());

        assertThat(player.getHand()).hasSize(7);
        assertThat(player.getDiscardPile()).extracting(Card::getId).containsExactly("xy1-10", "xy1-11");
        assertThat(player.getDeckPile()).hasSize(1);
    }

    @Test
    @DisplayName("xy1-122 — con menos de 7 en el mazo, roba lo que haya y no falla")
    void apply_drawsAvailable_whenDeckSmallerThanSeven() {
        PlayerState player = playerWith(
                new ArrayList<>(List.of(card("xy1-10"))),
                new ArrayDeque<>(deck(3)));
        GameState state = gameWith(player);

        effect.apply(state, EffectContext.none());

        assertThat(player.getHand()).hasSize(3);
        assertThat(player.getDeckPile()).isEmpty();
        assertThat(player.getDiscardPile()).extracting(Card::getId).containsExactly("xy1-10");
    }

    // ----- helpers -----

    private PlayerState playerWith(List<Card> hand, ArrayDeque<Card> deck) {
        return PlayerState.builder()
                .hand(hand)
                .deckPile(deck)
                .discardPile(new ArrayList<>())
                .build();
    }

    private GameState gameWith(PlayerState current) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }

    private List<Card> deck(int size) {
        return IntStream.range(0, size).mapToObj(i -> card("xy1-d" + i)).collect(Collectors.toList());
    }

    private Card card(String id) {
        return Card.builder().id(id).build();
    }
}
