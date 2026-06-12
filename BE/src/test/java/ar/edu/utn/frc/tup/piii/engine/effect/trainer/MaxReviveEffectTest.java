package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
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
 * Max Revive (xy1-120): put a Pokémon from the discard pile on top of the deck
 * (no shuffle). Best-effort: it recovers the first Pokémon found in the discard.
 */
class MaxReviveEffectTest {

    private final MaxReviveEffect effect = new MaxReviveEffect();

    @Test
    @DisplayName("xy1-120 — declara su id de carta como clave del registry")
    void cardId_isMaxRevive() {
        assertThat(effect.cardId()).isEqualTo("xy1-120");
    }

    @Test
    @DisplayName("xy1-120 — recupera el primer Pokémon del descarte al tope del mazo")
    void apply_movesPokemonFromDiscardToTopOfDeck() {
        PlayerState player = PlayerState.builder()
                .discardPile(new ArrayList<>(List.of(
                        energy("e1"), pokemon("xy1-5"), pokemon("xy1-6"))))
                .deckPile(deck("d1"))
                .build();

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(player.getDeckPile().peekFirst().getId())
                .as("queda en el tope del mazo").isEqualTo("xy1-5");
        assertThat(player.getDeckPile()).extracting(Card::getId).containsExactly("xy1-5", "d1");
        assertThat(player.getDiscardPile()).extracting(Card::getId)
                .containsExactly("e1", "xy1-6"); // solo el primer Pokémon se mueve
    }

    @Test
    @DisplayName("xy1-120 — descarte sin Pokémon: no-op seguro")
    void apply_isNoOp_whenNoPokemonInDiscard() {
        PlayerState player = PlayerState.builder()
                .discardPile(new ArrayList<>(List.of(energy("e1"))))
                .deckPile(deck("d1"))
                .build();

        assertThatCode(() -> effect.apply(gameWith(player), EffectContext.none()))
                .doesNotThrowAnyException();
        assertThat(player.getDeckPile()).extracting(Card::getId).containsExactly("d1");
        assertThat(player.getDiscardPile()).extracting(Card::getId).containsExactly("e1");
    }

    // ----- helpers -----

    private GameState gameWith(PlayerState current) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }

    private static Card energy(String id) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).build();
    }

    private static Card pokemon(String id) {
        return Card.builder().id(id).type(CardType.POKEMON_BASICO).build();
    }

    private static Deque<Card> deck(String... ids) {
        Deque<Card> deck = new ArrayDeque<>();
        for (String id : ids) {
            deck.add(Card.builder().id(id).build());
        }
        return deck;
    }
}
