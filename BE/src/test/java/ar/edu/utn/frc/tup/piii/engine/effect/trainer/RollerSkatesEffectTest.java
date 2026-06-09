package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Roller Skates (xy1-125): flip a coin, draw 3 on heads. Uses a scripted
 * {@link CoinFlipper} double so the branch is deterministic (RNF-04).
 */
class RollerSkatesEffectTest {

    private static final CoinFlipper HEADS = () -> true;
    private static final CoinFlipper TAILS = () -> false;

    @Test
    @DisplayName("xy1-125 — declara su id de carta como clave del registry")
    void cardId_isRollerSkates() {
        assertThat(new RollerSkatesEffect(HEADS).cardId()).isEqualTo("xy1-125");
    }

    @Test
    @DisplayName("xy1-125 — cara: roba 3 cartas")
    void apply_heads_draws3() {
        PlayerState player = playerWith(deck("d1", "d2", "d3", "d4"));

        new RollerSkatesEffect(HEADS).apply(gameWith(player), EffectContext.none());

        assertThat(player.getHand()).extracting(Card::getId).containsExactly("d1", "d2", "d3");
        assertThat(player.getDeckPile()).extracting(Card::getId).containsExactly("d4");
    }

    @Test
    @DisplayName("xy1-125 — cruz: no roba nada (no-op)")
    void apply_tails_drawsNothing() {
        PlayerState player = playerWith(deck("d1", "d2", "d3"));

        new RollerSkatesEffect(TAILS).apply(gameWith(player), EffectContext.none());

        assertThat(player.getHand()).isEmpty();
        assertThat(player.getDeckPile()).hasSize(3);
    }

    @Test
    @DisplayName("xy1-125 — cara con mazo corto: roba lo que puede sin fallar")
    void apply_heads_stopsWhenDeckRunsOut() {
        PlayerState player = playerWith(deck("d1"));

        new RollerSkatesEffect(HEADS).apply(gameWith(player), EffectContext.none());

        assertThat(player.getHand()).extracting(Card::getId).containsExactly("d1");
        assertThat(player.getDeckPile()).isEmpty();
    }

    // ----- helpers -----

    private PlayerState playerWith(Deque<Card> deck) {
        return PlayerState.builder().hand(new ArrayList<>()).deckPile(deck).build();
    }

    private GameState gameWith(PlayerState current) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }

    private static Deque<Card> deck(String... ids) {
        Deque<Card> deck = new ArrayDeque<>();
        for (String id : ids) {
            deck.add(Card.builder().id(id).build());
        }
        return deck;
    }
}
