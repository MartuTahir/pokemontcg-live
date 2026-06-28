package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.DefaultMatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DrawUntilHandSizeEffectTest {

    private final DefaultMatchEventPublisher events = new DefaultMatchEventPublisher();
    private final List<MatchEvent> published = new ArrayList<>();
    private final DrawUntilHandSizeEffect effect = new DrawUntilHandSizeEffect(events, 6);

    DrawUntilHandSizeEffectTest() {
        events.register(published::add);
    }

    @Test
    void emptyHandDrawsUntilTargetSize() {
        GameState state = stateWithHandAndDeck(List.of(), cards("d", 8));

        effect.apply(state, EffectContext.none());

        PlayerState board = state.getPlayers().get(Player.ONE);
        assertThat(board.getHand()).extracting(Card::getId)
                .containsExactly("d0", "d1", "d2", "d3", "d4", "d5");
        assertThat(board.getDeckPile()).extracting(Card::getId)
                .containsExactly("d6", "d7");
        assertThat(published).containsExactly(new CardDrawnEvent(Player.ONE, 6));
    }

    @Test
    void handAlreadyAtTargetSizeIsNoOp() {
        GameState state = stateWithHandAndDeck(cards("h", 6), cards("d", 2));

        effect.apply(state, EffectContext.none());

        PlayerState board = state.getPlayers().get(Player.ONE);
        assertThat(board.getHand()).extracting(Card::getId)
                .containsExactly("h0", "h1", "h2", "h3", "h4", "h5");
        assertThat(board.getDeckPile()).extracting(Card::getId)
                .containsExactly("d0", "d1");
        assertThat(published).isEmpty();
    }

    @Test
    void deckWithFewerCardsThanNeededDrawsAllAvailableCards() {
        GameState state = stateWithHandAndDeck(cards("h", 2), cards("d", 3));

        effect.apply(state, EffectContext.none());

        PlayerState board = state.getPlayers().get(Player.ONE);
        assertThat(board.getHand()).extracting(Card::getId)
                .containsExactly("h0", "h1", "d0", "d1", "d2");
        assertThat(board.getDeckPile()).isEmpty();
        assertThat(published).containsExactly(new CardDrawnEvent(Player.ONE, 3));
    }

    @Test
    void emptyDeckDoesNotFail() {
        GameState state = stateWithHandAndDeck(cards("h", 2), List.of());

        effect.apply(state, EffectContext.none());

        PlayerState board = state.getPlayers().get(Player.ONE);
        assertThat(board.getHand()).extracting(Card::getId).containsExactly("h0", "h1");
        assertThat(board.getDeckPile()).isEmpty();
        assertThat(published).isEmpty();
    }

    private static GameState stateWithHandAndDeck(List<Card> hand, List<Card> deck) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .hand(new ArrayList<>(hand))
                .deckPile(new ArrayDeque<>(deck))
                .build());
        players.put(Player.TWO, PlayerState.builder().build());
        return GameState.builder()
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
    }

    private static List<Card> cards(String prefix, int amount) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < amount; i++) {
            cards.add(Card.builder().id(prefix + i).name(prefix + i).build());
        }
        return cards;
    }
}