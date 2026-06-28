package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerDamageCounter;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerEnergyAttached;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipForEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import org.mockito.ArgumentCaptor;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The leaf reads heads from its {@link FlipSource} and accumulates
 * {@code damagePerHead × heads} into {@code extraBaseDamage} (#468). Each
 * {@code FlipSource} variant is exercised against a scripted coin so the
 * outcome is deterministic.
 */
class DamageTimesHeadsEffectTest {

    @Test
    @DisplayName("FixedFlips(N) — heads del scripted × damagePerHead va a extraBaseDamage")
    void fixedFlips_addsHeadsTimesDamagePerHead() {
        CoinFlipper coin = scripted(List.of(true, false, true, true)); // 3 heads
        DamageTimesHeadsEffect effect =
                new DamageTimesHeadsEffect(coin, new FlipSource.FixedFlips(4), 10);
        AttackContext ctx = AttackContext.builder().build();

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("FixedFlips con 0 heads → extraBaseDamage queda en 0")
    void fixedFlips_allTails_keepsContextZero() {
        CoinFlipper coin = scripted(List.of(false, false));
        DamageTimesHeadsEffect effect =
                new DamageTimesHeadsEffect(coin, new FlipSource.FixedFlips(2), 30);
        AttackContext ctx = AttackContext.builder().build();

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isZero();
    }

    @Test
    @DisplayName("FlipUntilTails — cuenta el streak de heads hasta el primer tails")
    void flipUntilTails_countsHeadStreak() {
        CoinFlipper coin = scripted(List.of(true, true, true, false));
        DamageTimesHeadsEffect effect =
                new DamageTimesHeadsEffect(coin, new FlipSource.FlipUntilTails(), 30);
        AttackContext ctx = AttackContext.builder().build();

        effect.applyDamageModifier(ctx);

        // 3 heads before the first tails → 3 × 30 = 90
        assertThat(ctx.getExtraBaseDamage()).isEqualTo(90);
    }

    @Test
    @DisplayName("FlipPerCondition(PerEnergyAttached) — Rhyperior con 3 Fighting → 3 flips")
    void flipPerCondition_perEnergyAttached() {
        CardInPlay attacker = CardInPlay.builder()
                .card(Card.builder().build())
                .attachedEnergies(energies(ElementType.FIGHTING, ElementType.FIGHTING, ElementType.FIGHTING))
                .build();
        AttackContext ctx = AttackContext.builder().attacker(attacker).build();
        CoinFlipper coin = scripted(List.of(true, false, true)); // 2 heads of 3 flips
        DamageTimesHeadsEffect effect = new DamageTimesHeadsEffect(coin,
                new FlipSource.FlipPerCondition(new PerEnergyAttached(Target.ATTACKER, ElementType.FIGHTING)),
                50);

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isEqualTo(100);
    }

    @Test
    @DisplayName("FlipPerCondition(PerDamageCounter) — Tauros con 4 counters → 4 flips")
    void flipPerCondition_perDamageCounter() {
        CardInPlay attacker = CardInPlay.builder()
                .card(Card.builder().build())
                .damageCounters(4)
                .build();
        AttackContext ctx = AttackContext.builder().attacker(attacker).build();
        CoinFlipper coin = scripted(List.of(true, true, false, true)); // 3 heads of 4 flips
        DamageTimesHeadsEffect effect = new DamageTimesHeadsEffect(coin,
                new FlipSource.FlipPerCondition(new PerDamageCounter(Target.ATTACKER)), 30);

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isEqualTo(90);
    }

    @Test
    @DisplayName("Acumula sobre extraBaseDamage existente (no reemplaza)")
    void accumulatesOverExistingExtraDamage() {
        CoinFlipper coin = scripted(List.of(true, true));
        DamageTimesHeadsEffect effect =
                new DamageTimesHeadsEffect(coin, new FlipSource.FixedFlips(2), 20);
        AttackContext ctx = AttackContext.builder().extraBaseDamage(50).build();

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isEqualTo(50 + 40);
    }

    @Test
    @DisplayName("damagePerHead inválido (negativo o no múltiplo de 10) → IllegalArgumentException")
    void damagePerHead_invalid_throws() {
        CoinFlipper coin = () -> false;

        assertThatThrownBy(() -> new DamageTimesHeadsEffect(coin, new FlipSource.FixedFlips(1), 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DamageTimesHeadsEffect(coin, new FlipSource.FixedFlips(1), 15))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DamageTimesHeadsEffect(coin, new FlipSource.FixedFlips(1), -10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Argumentos null en el constructor → IllegalArgumentException")
    void nullArgs_throw() {
        assertThatThrownBy(() -> new DamageTimesHeadsEffect(null, new FlipSource.FixedFlips(1), 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DamageTimesHeadsEffect(() -> false, null, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static List<Card> energies(ElementType... types) {
        List<Card> list = new ArrayList<>();
        for (ElementType t : types) {
            list.add(Card.builder().elementType(t).build());
        }
        return list;
    }

    @Test
    @DisplayName("Con publisher: publica CoinFlipForEffectEvent con tally = heads")
    void publishesCoinFlipEvent_whenPublisherProvided() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        CoinFlipper coin = scripted(List.of(true, true, false));
        DamageTimesHeadsEffect effect = new DamageTimesHeadsEffect(
                coin, new FlipSource.FixedFlips(3), 20, publisher);
        AttackContext ctx = AttackContext.builder()
                .attackerOwner(Player.ONE)
                .attack(Attack.builder().name("Coin Toss").build())
                .build();

        effect.applyDamageModifier(ctx);

        ArgumentCaptor<CoinFlipForEffectEvent> captor = ArgumentCaptor.forClass(CoinFlipForEffectEvent.class);
        verify(publisher).publish(captor.capture());
        CoinFlipForEffectEvent event = captor.getValue();
        assertThat(event.player()).isEqualTo(Player.ONE);
        assertThat(event.attackName()).isEqualTo("Coin Toss");
        assertThat(event.tally()).isEqualTo(2);
    }

    private static CoinFlipper scripted(List<Boolean> sequence) {
        Iterator<Boolean> it = sequence.iterator();
        return () -> {
            if (!it.hasNext()) {
                throw new IllegalStateException("scripted coin exhausted");
            }
            return it.next();
        };
    }
}
