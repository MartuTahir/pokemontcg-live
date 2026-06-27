package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DrawCardsEffectTest {

    private static final Card TOP = Card.builder().id("xy1-1").name("Top").build();
    private static final Card MID = Card.builder().id("xy1-2").name("Mid").build();
    private static final Card BOTTOM = Card.builder().id("xy1-3").name("Bottom").build();

    @Test
    @DisplayName("Roba N cartas del tope del mazo a la mano y publica un CardDrawnEvent")
    void drawsFromTopOfDeckIntoHand() {
        Deque<Card> deck = deckOf(TOP, MID, BOTTOM);
        List<Card> hand = new ArrayList<>();
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.ONE, deck, hand);

        new DrawCardsEffect(events, 2).applyPostDamage(ctx);

        assertThat(hand).containsExactly(TOP, MID);
        assertThat(deck).containsExactly(BOTTOM);
        assertThat(events.drawn).containsExactly(new CardDrawnEvent(Player.ONE, 2));
    }

    @Test
    @DisplayName("Mazo más corto que amount: roba lo que haya y el evento refleja el real")
    void drawsWhatIsAvailableWhenDeckRunsShort() {
        Deque<Card> deck = deckOf(TOP);
        List<Card> hand = new ArrayList<>();
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.TWO, deck, hand);

        new DrawCardsEffect(events, 3).applyPostDamage(ctx);

        assertThat(hand).containsExactly(TOP);
        assertThat(deck).isEmpty();
        assertThat(events.drawn).containsExactly(new CardDrawnEvent(Player.TWO, 1));
    }

    @Test
    @DisplayName("Mazo vacío: no roba nada, no publica evento (el deck-out lo decide DrawState, no este leaf)")
    void emptyDeckDrawsNothingAndEmitsNoEvent() {
        Deque<Card> deck = new ArrayDeque<>();
        List<Card> hand = new ArrayList<>();
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.ONE, deck, hand);

        new DrawCardsEffect(events, 2).applyPostDamage(ctx);

        assertThat(hand).isEmpty();
        assertThat(deck).isEmpty();
        assertThat(events.drawn).isEmpty();
    }

    @Test
    @DisplayName("amount no positivo explota en construcción")
    void rejectsNonPositiveAmount() {
        RecordingPublisher events = new RecordingPublisher();

        assertThatThrownBy(() -> new DrawCardsEffect(events, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive");
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op para esta leaf")
    void otherHooks_areNoOp() {
        Deque<Card> deck = deckOf(TOP, MID);
        List<Card> hand = new ArrayList<>();
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.ONE, deck, hand);
        DrawCardsEffect effect = new DrawCardsEffect(events, 1);

        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(hand).isEmpty();
        assertThat(deck).containsExactly(TOP, MID);
        assertThat(events.drawn).isEmpty();
    }

    @Test
    @DisplayName("Sin attackerSide (pipeline sin player state): no roba, no explota, no publica")
    void nullAttackerSide_isNoOp() {
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = AttackContext.builder().attackerOwner(Player.ONE).build();

        new DrawCardsEffect(events, 2).applyPostDamage(ctx);

        assertThat(events.drawn).isEmpty();
    }

    private static Deque<Card> deckOf(Card... cards) {
        return new ArrayDeque<>(List.of(cards));
    }

    private static AttackContext context(Player owner, Deque<Card> deck, List<Card> hand) {
        return AttackContext.builder()
                .attackerOwner(owner)
                .attackerSide(PlayerState.builder().deckPile(deck).hand(hand).build())
                .build();
    }

    private static final class RecordingPublisher implements MatchEventPublisher {
        private final List<CardDrawnEvent> drawn = new ArrayList<>();

        @Override
        public void register(MatchEventListener listener) {
            // not exercised in unit tests
        }

        @Override
        public void publish(MatchEvent event) {
            if (event instanceof CardDrawnEvent draw) {
                drawn.add(draw);
            }
        }
    }
}
