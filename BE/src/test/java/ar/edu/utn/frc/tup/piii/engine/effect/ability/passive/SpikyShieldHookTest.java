package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Chesnaught (xy1-14) — Spiky Shield: places 3 damage counters on the attacker when
 * Chesnaught takes damage from an attack.
 */
class SpikyShieldHookTest {

    private final SpikyShieldHook hook = new SpikyShieldHook();

    @Test
    @DisplayName("attacker takes 3 damage counters when Chesnaught is damaged")
    void onDefenderTookDamage_placeThreeCountersOnAttacker() {
        CardInPlay attacker = pokemon("Pikachu");
        PassiveContext ctx = PassiveContext.builder()
                .attacker(attacker)
                .defender(chesnaught())
                .damageApplied(30)
                .build();

        hook.onDefenderTookDamage(ctx);

        assertThat(attacker.getDamageCounters()).isEqualTo(3);
    }

    @Test
    @DisplayName("no damage applied → attacker is not touched")
    void onDefenderTookDamage_zeroDamage_doesNothing() {
        CardInPlay attacker = pokemon("Pikachu");
        PassiveContext ctx = PassiveContext.builder()
                .attacker(attacker)
                .defender(chesnaught())
                .damageApplied(0)
                .build();

        hook.onDefenderTookDamage(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("null attacker → no NPE, nothing happens")
    void onDefenderTookDamage_nullAttacker_isSafe() {
        PassiveContext ctx = PassiveContext.builder()
                .attacker(null)
                .defender(chesnaught())
                .damageApplied(10)
                .build();

        hook.onDefenderTookDamage(ctx);
        // no exception expected
    }

    // -------------------------------------------------------------------------

    private static CardInPlay chesnaught() {
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-14").name("Chesnaught").type(CardType.POKEMON_BASICO).build())
                .build();
    }

    private static CardInPlay pokemon(String name) {
        return CardInPlay.builder()
                .card(Card.builder().id("test-1").name(name).type(CardType.POKEMON_BASICO).build())
                .build();
    }
}
