package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipForEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * The decorator flips N coins and invokes the inner {@code applyPostDamage}
 * once per heads (Lapras Seafaring) or once per tails (Malamar Mental Trash),
 * configurable via {@link FlipNPerEffectEffect.Side} (#468).
 */
class FlipNPerEffectEffectTest {

    @Test
    @DisplayName("Side HEADS — el inner corre tantas veces como heads salieron")
    void heads_runsInnerOncePerHead() {
        AtomicInteger calls = new AtomicInteger();
        AttackEffectStrategy inner = countingInner(calls);
        CoinFlipper coin = scripted(List.of(true, false, true)); // 2 heads
        FlipNPerEffectEffect effect = new FlipNPerEffectEffect(
                coin, 3, inner, FlipNPerEffectEffect.Side.HEADS);

        effect.applyPostDamage(AttackContext.builder().build());

        assertThat(calls.get()).isEqualTo(2);
    }

    @Test
    @DisplayName("Side TAILS — el inner corre tantas veces como tails (Malamar Mental Trash)")
    void tails_runsInnerOncePerTail() {
        AtomicInteger calls = new AtomicInteger();
        CoinFlipper coin = scripted(List.of(false, true, false, false)); // 3 tails
        FlipNPerEffectEffect effect = new FlipNPerEffectEffect(
                coin, 4, countingInner(calls), FlipNPerEffectEffect.Side.TAILS);

        effect.applyPostDamage(AttackContext.builder().build());

        assertThat(calls.get()).isEqualTo(3);
    }

    @Test
    @DisplayName("Cero hits del lado configurado → el inner no se invoca")
    void noMatchingFlips_innerNeverCalled() {
        AtomicInteger calls = new AtomicInteger();
        CoinFlipper coin = scripted(List.of(false, false, false));
        FlipNPerEffectEffect effect = new FlipNPerEffectEffect(
                coin, 3, countingInner(calls), FlipNPerEffectEffect.Side.HEADS);

        effect.applyPostDamage(AttackContext.builder().build());

        assertThat(calls.get()).isZero();
    }

    @Test
    @DisplayName("Hook applyDamageModifier no dispara el inner — FLIP_PER_X vive en post-damage")
    void doesNothingOnDamageModifierHook() {
        AtomicInteger calls = new AtomicInteger();
        CoinFlipper coin = () -> true;
        FlipNPerEffectEffect effect = new FlipNPerEffectEffect(
                coin, 3, countingInner(calls), FlipNPerEffectEffect.Side.HEADS);

        effect.applyDamageModifier(AttackContext.builder().build());

        assertThat(calls.get()).isZero();
    }

    @Test
    @DisplayName("Argumentos inválidos en el constructor → IllegalArgumentException")
    void invalidArgs_throw() {
        AttackEffectStrategy inner = countingInner(new AtomicInteger());
        CoinFlipper coin = () -> false;

        assertThatThrownBy(() -> new FlipNPerEffectEffect(null, 1, inner, FlipNPerEffectEffect.Side.HEADS))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FlipNPerEffectEffect(coin, 0, inner, FlipNPerEffectEffect.Side.HEADS))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FlipNPerEffectEffect(coin, -1, inner, FlipNPerEffectEffect.Side.HEADS))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FlipNPerEffectEffect(coin, 1, null, FlipNPerEffectEffect.Side.HEADS))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FlipNPerEffectEffect(coin, 1, inner, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Con publisher: publica un HEADS/TAILS por flip y el tally del lado configurado")
    void publishesPerFlipResults_whenPublisherProvided() {
        AtomicInteger calls = new AtomicInteger();
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        CoinFlipper coin = scripted(List.of(true, false, true));
        FlipNPerEffectEffect effect = new FlipNPerEffectEffect(
                coin, 3, countingInner(calls), FlipNPerEffectEffect.Side.HEADS, publisher);
        AttackContext ctx = AttackContext.builder()
                .attackerOwner(Player.ONE)
                .attack(Attack.builder().name("Multi Flip").build())
                .build();

        effect.applyPostDamage(ctx);

        ArgumentCaptor<CoinFlipForEffectEvent> captor = ArgumentCaptor.forClass(CoinFlipForEffectEvent.class);
        verify(publisher).publish(captor.capture());
        CoinFlipForEffectEvent event = captor.getValue();
        assertThat(event.player()).isEqualTo(Player.ONE);
        assertThat(event.attackName()).isEqualTo("Multi Flip");
        assertThat(event.flipResults()).containsExactlyInAnyOrder("HEADS", "HEADS", "TAILS");
        assertThat(event.tally()).isEqualTo(2);
    }

    private static AttackEffectStrategy countingInner(AtomicInteger counter) {
        return new AttackEffectStrategy() {
            @Override
            public void applyPostDamage(AttackContext ctx) {
                counter.incrementAndGet();
            }
        };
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
