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

class DiscardTopOfDeckEffectTest {

    private static final Card CARD_A = Card.builder().id("a").name("CardA").build();
    private static final Card CARD_B = Card.builder().id("b").name("CardB").build();
    private static final Card CARD_C = Card.builder().id("c").name("CardC").build();

    private static AttackContext contextWithSides(PlayerState attackerSide, PlayerState defenderSide) {
        return AttackContext.builder()
                .attacker(CardInPlay.builder().build())
                .defender(CardInPlay.builder().build())
                .attackerSide(attackerSide)
                .defenderSide(defenderSide)
                .selectedTargets(List.of())
                .build();
    }

    private static PlayerState sideWithDeck(Card... cards) {
        Deque<Card> deck = new ArrayDeque<>(List.of(cards));
        return PlayerState.builder()
                .deckPile(deck)
                .discardPile(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("DEFENDER: discards top 1 card from the defender's deck")
    void defender_discardsTopCard() {
        PlayerState defSide = sideWithDeck(CARD_A, CARD_B);
        AttackContext ctx = contextWithSides(null, defSide);

        new DiscardTopOfDeckEffect(Target.DEFENDER, 1).applyPostDamage(ctx);

        assertThat(defSide.getDiscardPile()).containsExactly(CARD_A);
        assertThat(defSide.getDeckPile()).containsExactly(CARD_B);
    }

    @Test
    @DisplayName("ATTACKER: discards top 1 card from the attacker's deck")
    void attacker_discardsTopCard() {
        PlayerState atkSide = sideWithDeck(CARD_A, CARD_B);
        AttackContext ctx = contextWithSides(atkSide, null);

        new DiscardTopOfDeckEffect(Target.ATTACKER, 1).applyPostDamage(ctx);

        assertThat(atkSide.getDiscardPile()).containsExactly(CARD_A);
        assertThat(atkSide.getDeckPile()).containsExactly(CARD_B);
    }

    @Test
    @DisplayName("amount=2 discards the top 2 cards in order")
    void amount2_discardsTopTwo() {
        PlayerState defSide = sideWithDeck(CARD_A, CARD_B, CARD_C);
        AttackContext ctx = contextWithSides(null, defSide);

        new DiscardTopOfDeckEffect(Target.DEFENDER, 2).applyPostDamage(ctx);

        assertThat(defSide.getDiscardPile()).containsExactly(CARD_A, CARD_B);
        assertThat(defSide.getDeckPile()).containsExactly(CARD_C);
    }

    @Test
    @DisplayName("Empty deck: no cards discarded, no exception thrown")
    void emptyDeck_noOp() {
        PlayerState defSide = sideWithDeck();
        AttackContext ctx = contextWithSides(null, defSide);

        new DiscardTopOfDeckEffect(Target.DEFENDER, 1).applyPostDamage(ctx);

        assertThat(defSide.getDiscardPile()).isEmpty();
    }

    @Test
    @DisplayName("Deck smaller than amount: discards what's available without throwing")
    void fewerCardsThanAmount_discardsAll() {
        PlayerState defSide = sideWithDeck(CARD_A);
        AttackContext ctx = contextWithSides(null, defSide);

        new DiscardTopOfDeckEffect(Target.DEFENDER, 3).applyPostDamage(ctx);

        assertThat(defSide.getDiscardPile()).containsExactly(CARD_A);
        assertThat(defSide.getDeckPile()).isEmpty();
    }

    @Test
    @DisplayName("Null defender side: no-op, no NPE")
    void nullSide_isNoOp() {
        AttackContext ctx = contextWithSides(null, null);

        new DiscardTopOfDeckEffect(Target.DEFENDER, 1).applyPostDamage(ctx);
        // no exception expected
    }

    @Test
    @DisplayName("amount <= 0 throws IllegalArgumentException at construction")
    void invalidAmount_throwsAtConstruction() {
        assertThatThrownBy(() -> new DiscardTopOfDeckEffect(Target.DEFENDER, 0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new DiscardTopOfDeckEffect(Target.DEFENDER, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Unsupported target throws IllegalArgumentException")
    void rejectsUnsupportedTarget() {
        PlayerState side = sideWithDeck(CARD_A);
        AttackContext ctx = contextWithSides(side, null);

        assertThatThrownBy(() ->
                new DiscardTopOfDeckEffect(Target.BOTH_ACTIVE, 1).applyPostDamage(ctx))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("BOTH_ACTIVE");
    }
}
