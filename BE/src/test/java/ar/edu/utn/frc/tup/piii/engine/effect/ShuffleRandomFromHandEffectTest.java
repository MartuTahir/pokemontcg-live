package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ShuffleRandomFromHandEffectTest {

    private static final Card CARD_A = Card.builder().id("a").name("CardA").build();
    private static final Card CARD_B = Card.builder().id("b").name("CardB").build();
    private static final Card CARD_C = Card.builder().id("c").name("CardC").build();

    /** Always picks index 0 for deterministic tests. */
    private static final RandomPicker FIRST_PICKER = bound -> 0;
    /** No-op shuffler keeps deck order intact so we can assert exact deck content. */
    private static final DeckShuffler NOOP_SHUFFLER = deck -> { };

    private static PlayerState sideWithHand(Card... handCards) {
        return PlayerState.builder()
                .hand(new ArrayList<>(List.of(handCards)))
                .deckPile(new ArrayDeque<>())
                .discardPile(new ArrayList<>())
                .build();
    }

    private static PlayerState sideWithHandAndDeck(List<Card> hand, Deque<Card> deck) {
        return PlayerState.builder()
                .hand(new ArrayList<>(hand))
                .deckPile(deck)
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
    @DisplayName("DEFENDER: picker returns 0 → first card moves from hand into deck")
    void defender_pickerZero_firstCardMovedToDeck() {
        PlayerState defSide = sideWithHand(CARD_A, CARD_B, CARD_C);
        AttackContext ctx = contextWithDefenderSide(defSide);

        new ShuffleRandomFromHandEffect(Target.DEFENDER, NOOP_SHUFFLER, FIRST_PICKER)
                .applyPostDamage(ctx);

        assertThat(defSide.getHand()).containsExactly(CARD_B, CARD_C);
        assertThat(defSide.getDeckPile()).containsExactly(CARD_A);
    }

    @Test
    @DisplayName("ATTACKER: card is removed from attacker's hand and inserted into deck")
    void attacker_pickerZero_firstCardMovedToDeck() {
        PlayerState atkSide = sideWithHand(CARD_A, CARD_B);
        AttackContext ctx = AttackContext.builder()
                .attacker(CardInPlay.builder().build())
                .defender(CardInPlay.builder().build())
                .attackerSide(atkSide)
                .selectedTargets(List.of())
                .build();

        new ShuffleRandomFromHandEffect(Target.ATTACKER, NOOP_SHUFFLER, FIRST_PICKER)
                .applyPostDamage(ctx);

        assertThat(atkSide.getHand()).containsExactly(CARD_B);
        assertThat(atkSide.getDeckPile()).containsExactly(CARD_A);
    }

    @Test
    @DisplayName("Empty hand: no-op, deck unchanged")
    void emptyHand_isNoOp() {
        PlayerState defSide = sideWithHand();
        AttackContext ctx = contextWithDefenderSide(defSide);

        new ShuffleRandomFromHandEffect(Target.DEFENDER, NOOP_SHUFFLER, FIRST_PICKER)
                .applyPostDamage(ctx);

        assertThat(defSide.getHand()).isEmpty();
        assertThat(defSide.getDeckPile()).isEmpty();
    }

    @Test
    @DisplayName("Null defender side: no-op, no NPE")
    void nullSide_isNoOp() {
        AttackContext ctx = contextWithDefenderSide(null);

        new ShuffleRandomFromHandEffect(Target.DEFENDER, NOOP_SHUFFLER, FIRST_PICKER)
                .applyPostDamage(ctx);
        // no exception expected
    }

    @Test
    @DisplayName("Unsupported target throws IllegalArgumentException")
    void rejectsUnsupportedTarget() {
        PlayerState defSide = sideWithHand(CARD_A);
        AttackContext ctx = contextWithDefenderSide(defSide);

        assertThatThrownBy(() ->
                new ShuffleRandomFromHandEffect(Target.BOTH_ACTIVE, NOOP_SHUFFLER, FIRST_PICKER)
                        .applyPostDamage(ctx))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("BOTH_ACTIVE");
    }

    @Test
    @DisplayName("Shuffler is invoked: after shuffling, deck order reflects shuffler behaviour")
    void shufflerInvoked() {
        // Shuffler that reverses the deck (deterministic, detectable)
        DeckShuffler reverseShuffler = deck -> {
            List<Card> list = new ArrayList<>(deck);
            java.util.Collections.reverse(list);
            deck.clear();
            deck.addAll(list);
        };

        Deque<Card> existingDeck = new ArrayDeque<>(List.of(CARD_B));
        PlayerState defSide = sideWithHandAndDeck(List.of(CARD_A, CARD_C), existingDeck);
        AttackContext ctx = contextWithDefenderSide(defSide);

        new ShuffleRandomFromHandEffect(Target.DEFENDER, reverseShuffler, FIRST_PICKER)
                .applyPostDamage(ctx);

        // hand had [A, C]; picker chose index 0 (A); deck was [B] + add A → [B, A];
        // reverseShuffler flips to [A, B]
        assertThat(defSide.getHand()).containsExactly(CARD_C);
        assertThat(new ArrayList<>(defSide.getDeckPile())).containsExactly(CARD_A, CARD_B);
    }
}
