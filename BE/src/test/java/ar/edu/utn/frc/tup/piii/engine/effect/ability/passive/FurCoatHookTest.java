package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Furfrou (xy1-114) — Fur Coat: reduces incoming damage by 20 after W/R, floor 0.
 */
class FurCoatHookTest {

    private final FurCoatHook hook = new FurCoatHook();

    @Test
    @DisplayName("damage > 20 → reduced by 20")
    void adjustIncomingDamage_above20_reducesBy20() {
        PassiveContext ctx = ctx();

        int result = hook.adjustIncomingDamage(ctx, 50);

        assertThat(result).isEqualTo(30);
    }

    @Test
    @DisplayName("damage exactly 20 → reduced to 0")
    void adjustIncomingDamage_exactly20_reducesToZero() {
        int result = hook.adjustIncomingDamage(ctx(), 20);

        assertThat(result).isZero();
    }

    @Test
    @DisplayName("damage < 20 → floored at 0, not negative")
    void adjustIncomingDamage_below20_floorsAtZero() {
        int result = hook.adjustIncomingDamage(ctx(), 10);

        assertThat(result).isZero();
    }

    @Test
    @DisplayName("damage == 0 → passes through unchanged, no event")
    void adjustIncomingDamage_zero_skipsReduction() {
        int result = hook.adjustIncomingDamage(ctx(), 0);

        assertThat(result).isZero();
    }

    @Test
    @DisplayName("negative damage → passes through unchanged")
    void adjustIncomingDamage_negative_passesThrough() {
        int result = hook.adjustIncomingDamage(ctx(), -10);

        assertThat(result).isEqualTo(-10);
    }

    // -------------------------------------------------------------------------

    private static PassiveContext ctx() {
        return PassiveContext.builder()
                .defender(furfrou())
                .build();
    }

    private static CardInPlay furfrou() {
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-114").name("Furfrou").type(CardType.POKEMON_BASICO).build())
                .build();
    }
}
