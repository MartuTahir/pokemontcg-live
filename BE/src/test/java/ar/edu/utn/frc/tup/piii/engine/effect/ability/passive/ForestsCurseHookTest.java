package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Trevenant (xy1-55) — Forest's Curse: while Trevenant is Active, the opponent
 * cannot play Item Trainer cards.
 */
class ForestsCurseHookTest {

    private final ForestsCurseHook hook = new ForestsCurseHook();

    @Test
    @DisplayName("blocksOpponentItem always returns true")
    void blocksOpponentItem_alwaysTrue() {
        PassiveContext ctx = PassiveContext.builder()
                .defender(trevenant())
                .build();

        assertThat(hook.blocksOpponentItem(ctx)).isTrue();
    }

    @Test
    @DisplayName("blocksConditionOn returns false — Forest's Curse does not protect from conditions")
    void blocksConditionOn_alwaysFalse() {
        PassiveContext ctx = PassiveContext.builder()
                .defender(trevenant())
                .build();

        assertThat(hook.blocksConditionOn(ctx, trevenant(), StatusCondition.PARALIZADO)).isFalse();
    }

    // -------------------------------------------------------------------------

    private static CardInPlay trevenant() {
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-55").name("Trevenant").type(CardType.POKEMON_BASICO).build())
                .build();
    }
}
