package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Voltorb (xy1-44) — Destiny Burst: when KO'd by an attack, flip a coin —
 * heads: 5 damage counters to the attacker; tails: no effect.
 */
class DestinyBurstHookTest {

    private final DestinyBurstHook hook = new DestinyBurstHook();

    @Test
    @DisplayName("heads → 5 damage counters placed on attacker")
    void onDefenderTookDamage_knockedOut_heads_placesCounters() {
        CardInPlay attacker = pokemon("Charizard");
        PassiveContext ctx = PassiveContext.builder()
                .attacker(attacker)
                .defender(voltorb())
                .damageApplied(60)
                .wasKnockedOut(true)
                .coinFlipper(() -> true)
                .build();

        hook.onDefenderTookDamage(ctx);

        assertThat(attacker.getDamageCounters()).isEqualTo(5);
    }

    @Test
    @DisplayName("tails → attacker is unaffected")
    void onDefenderTookDamage_knockedOut_tails_noEffect() {
        CardInPlay attacker = pokemon("Charizard");
        PassiveContext ctx = PassiveContext.builder()
                .attacker(attacker)
                .defender(voltorb())
                .damageApplied(60)
                .wasKnockedOut(true)
                .coinFlipper(() -> false)
                .build();

        hook.onDefenderTookDamage(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("not knocked out → hook does nothing regardless of flip")
    void onDefenderTookDamage_notKnockedOut_doesNothing() {
        CardInPlay attacker = pokemon("Charizard");
        PassiveContext ctx = PassiveContext.builder()
                .attacker(attacker)
                .defender(voltorb())
                .damageApplied(30)
                .wasKnockedOut(false)
                .coinFlipper(() -> true)
                .build();

        hook.onDefenderTookDamage(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("null coinFlipper → no NPE, no counters")
    void onDefenderTookDamage_nullFlipper_isSafe() {
        CardInPlay attacker = pokemon("Charizard");
        PassiveContext ctx = PassiveContext.builder()
                .attacker(attacker)
                .defender(voltorb())
                .damageApplied(60)
                .wasKnockedOut(true)
                .coinFlipper(null)
                .build();

        hook.onDefenderTookDamage(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
    }

    // -------------------------------------------------------------------------

    private static CardInPlay voltorb() {
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-44").name("Voltorb").type(CardType.POKEMON_BASICO).build())
                .build();
    }

    private static CardInPlay pokemon(String name) {
        return CardInPlay.builder()
                .card(Card.builder().id("test-1").name(name).type(CardType.POKEMON_BASICO).build())
                .build();
    }
}
