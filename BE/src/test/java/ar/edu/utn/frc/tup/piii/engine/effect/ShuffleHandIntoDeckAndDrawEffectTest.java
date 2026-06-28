package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ShuffleHandIntoDeckAndDrawEffectTest {

    private static final Card CARD_A = Card.builder().id("a").name("CardA").build();
    private static final Card CARD_B = Card.builder().id("b").name("CardB").build();
    private static final Card CARD_C = Card.builder().id("c").name("CardC").build();
    private static final Card CARD_D = Card.builder().id("d").name("CardD").build();
    private static final Card CARD_E = Card.builder().id("e").name("CardE").build();

    /** No-op shuffler: deck order is preserved so assertions are deterministic. */
    private static final DeckShuffler NOOP_SHUFFLER = deck -> { };

    private static PlayerState sideWithHandAndDeck(List<Card> hand, List<Card> deckCards) {
        return PlayerState.builder()
                .hand(new ArrayList<>(hand))
                .deckPile(new ArrayDeque<>(deckCards))
                .discardPile(new ArrayList<>())
                .build();
    }

    private static AttackContext contextWithDefenderSide(PlayerState defenderSide) {
        return AttackContext.builder()
                .attacker(CardInPlay.builder().build())
                .defender(CardInPlay.builder().build())
                .defenderSide(defenderSide)
                .selectedTargets(List.of())
                .build();
    }

    @Test
    @DisplayName("DEFENDER: hand shuffled into deck, draws drawCount cards back")
    void defender_shufflesHandAndDraws() {
        // hand = [A, B]; deck = [C, D, E]
        // After shuffle (noop): deck = [C, D, E, A, B] (addAll appends in iteration order)
        // Draw 4 → hand = [C, D, E, A]; deck = [B]
        PlayerState defSide = sideWithHandAndDeck(
                List.of(CARD_A, CARD_B), List.of(CARD_C, CARD_D, CARD_E));
        AttackContext ctx = contextWithDefenderSide(defSide);

        new ShuffleHandIntoDeckAndDrawEffect(Target.DEFENDER, 4, NOOP_SHUFFLER)
                .applyPostDamage(ctx);

        assertThat(defSide.getHand()).containsExactly(CARD_C, CARD_D, CARD_E, CARD_A);
        assertThat(new ArrayList<>(defSide.getDeckPile())).containsExactly(CARD_B);
    }

    @Test
    @DisplayName("ATTACKER: same mechanic applied to the attacker's side")
    void attacker_shufflesHandAndDraws() {
        PlayerState atkSide = sideWithHandAndDeck(
                List.of(CARD_A), List.of(CARD_B, CARD_C));
        AttackContext ctx = AttackContext.builder()
                .attacker(CardInPlay.builder().build())
                .defender(CardInPlay.builder().build())
                .attackerSide(atkSide)
                .selectedTargets(List.of())
                .build();

        new ShuffleHandIntoDeckAndDrawEffect(Target.ATTACKER, 2, NOOP_SHUFFLER)
                .applyPostDamage(ctx);

        // deck after merge = [B, C, A]; draw 2 → hand = [B, C]; deck = [A]
        assertThat(atkSide.getHand()).containsExactly(CARD_B, CARD_C);
        assertThat(new ArrayList<>(atkSide.getDeckPile())).containsExactly(CARD_A);
    }

    @Test
    @DisplayName("Deck runs out before drawCount: draws whatever is available, no exception")
    void deckExhausted_drawsLess() {
        PlayerState defSide = sideWithHandAndDeck(List.of(CARD_A), List.of(CARD_B));
        AttackContext ctx = contextWithDefenderSide(defSide);

        // drawCount=4 but only 2 cards total (A+B); draws both
        new ShuffleHandIntoDeckAndDrawEffect(Target.DEFENDER, 4, NOOP_SHUFFLER)
                .applyPostDamage(ctx);

        assertThat(defSide.getHand()).hasSize(2);
        assertThat(defSide.getDeckPile()).isEmpty();
    }

    @Test
    @DisplayName("Empty hand: deck unchanged except shuffle, then draws drawCount normally")
    void emptyHand_drawsFromExistingDeck() {
        // hand empty; deck = [A, B, C]
        PlayerState defSide = sideWithHandAndDeck(List.of(), List.of(CARD_A, CARD_B, CARD_C));
        AttackContext ctx = contextWithDefenderSide(defSide);

        new ShuffleHandIntoDeckAndDrawEffect(Target.DEFENDER, 2, NOOP_SHUFFLER)
                .applyPostDamage(ctx);

        assertThat(defSide.getHand()).containsExactly(CARD_A, CARD_B);
        assertThat(new ArrayList<>(defSide.getDeckPile())).containsExactly(CARD_C);
    }

    @Test
    @DisplayName("Null side: no-op, no NPE")
    void nullSide_isNoOp() {
        AttackContext ctx = contextWithDefenderSide(null);

        new ShuffleHandIntoDeckAndDrawEffect(Target.DEFENDER, 4, NOOP_SHUFFLER)
                .applyPostDamage(ctx);
        // no exception expected
    }

    @Test
    @DisplayName("drawCount <= 0 throws IllegalArgumentException at construction")
    void invalidDrawCount_throwsAtConstruction() {
        assertThatThrownBy(() ->
                new ShuffleHandIntoDeckAndDrawEffect(Target.DEFENDER, 0, NOOP_SHUFFLER))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                new ShuffleHandIntoDeckAndDrawEffect(Target.DEFENDER, -1, NOOP_SHUFFLER))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Unsupported target throws IllegalArgumentException")
    void rejectsUnsupportedTarget() {
        PlayerState defSide = sideWithHandAndDeck(List.of(CARD_A), List.of(CARD_B));
        AttackContext ctx = contextWithDefenderSide(defSide);

        assertThatThrownBy(() ->
                new ShuffleHandIntoDeckAndDrawEffect(Target.BOTH_ACTIVE, 4, NOOP_SHUFFLER)
                        .applyPostDamage(ctx))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("BOTH_ACTIVE");
    }
}
