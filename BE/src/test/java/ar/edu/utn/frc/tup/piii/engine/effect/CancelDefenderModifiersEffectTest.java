package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.WeaknessResistanceCancelledEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CancelDefenderModifiersEffectTest {

    @Test
    @DisplayName("cancelAll setea allDefenderEffectsCancelled (implica Weakness y Resistance)")
    void cancelAll_setsAllFlag() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(false, false, true).applyCancelModifiers(ctx);

        assertThat(ctx.isAllDefenderEffectsCancelled()).isTrue();
    }

    @Test
    @DisplayName("cancelResistance setea solo resistanceCancelled")
    void cancelResistance_setsOnlyResistance() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(false, true, false).applyCancelModifiers(ctx);

        assertThat(ctx.isResistanceCancelled()).isTrue();
        assertThat(ctx.isWeaknessCancelled()).isFalse();
        assertThat(ctx.isAllDefenderEffectsCancelled()).isFalse();
    }

    @Test
    @DisplayName("cancelWeakness setea solo weaknessCancelled")
    void cancelWeakness_setsOnlyWeakness() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(true, false, false).applyCancelModifiers(ctx);

        assertThat(ctx.isWeaknessCancelled()).isTrue();
        assertThat(ctx.isResistanceCancelled()).isFalse();
        assertThat(ctx.isAllDefenderEffectsCancelled()).isFalse();
    }

    @Test
    @DisplayName("cancelWeakness + cancelResistance setea ambos flags puntuales")
    void cancelWeaknessAndResistance_setsBoth() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(true, true, false).applyCancelModifiers(ctx);

        assertThat(ctx.isWeaknessCancelled()).isTrue();
        assertThat(ctx.isResistanceCancelled()).isTrue();
        assertThat(ctx.isAllDefenderEffectsCancelled()).isFalse();
    }

    @Test
    @DisplayName("cancelAll tiene prioridad: setea el flag global aunque vengan los puntuales")
    void cancelAll_takesPrecedence() {
        AttackContext ctx = AttackContext.builder().build();

        new CancelDefenderModifiersEffect(true, true, true).applyCancelModifiers(ctx);

        assertThat(ctx.isAllDefenderEffectsCancelled()).isTrue();
    }

    @Test
    @DisplayName("applySelections y applyPostDamage son no-op para esta leaf")
    void otherHooks_areNoOp() {
        AttackContext ctx = AttackContext.builder().build();
        CancelDefenderModifiersEffect effect = new CancelDefenderModifiersEffect(true, true, true);

        effect.applySelections(ctx);
        effect.applyPostDamage(ctx);

        assertThat(ctx.isWeaknessCancelled()).isFalse();
        assertThat(ctx.isResistanceCancelled()).isFalse();
        assertThat(ctx.isAllDefenderEffectsCancelled()).isFalse();
    }

    @Test
    @DisplayName("cancelAll con publisher publica WeaknessResistanceCancelledEvent con allFlag=true")
    void cancelAll_publishesAllCancelledEvent() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = contextWithDefender("Charizard", "Wing Attack", Player.ONE);

        new CancelDefenderModifiersEffect(false, false, true, publisher).applyCancelModifiers(ctx);

        ArgumentCaptor<WeaknessResistanceCancelledEvent> captor =
                ArgumentCaptor.forClass(WeaknessResistanceCancelledEvent.class);
        verify(publisher).publish(captor.capture());
        WeaknessResistanceCancelledEvent event = captor.getValue();
        assertThat(event.player()).isEqualTo(Player.ONE);
        assertThat(event.attackName()).isEqualTo("Wing Attack");
        assertThat(event.allDefenderEffectsCancelled()).isTrue();
        assertThat(event.weaknessCancelled()).isTrue();
        assertThat(event.resistanceCancelled()).isTrue();
    }

    @Test
    @DisplayName("cancelWeakness con publisher publica WeaknessResistanceCancelledEvent solo con weakness=true")
    void cancelWeakness_publishesWeaknessOnlyEvent() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = contextWithDefender("Charizard", "Wing Attack", Player.ONE);

        new CancelDefenderModifiersEffect(true, false, false, publisher).applyCancelModifiers(ctx);

        ArgumentCaptor<WeaknessResistanceCancelledEvent> captor =
                ArgumentCaptor.forClass(WeaknessResistanceCancelledEvent.class);
        verify(publisher).publish(captor.capture());
        WeaknessResistanceCancelledEvent event = captor.getValue();
        assertThat(event.weaknessCancelled()).isTrue();
        assertThat(event.resistanceCancelled()).isFalse();
        assertThat(event.allDefenderEffectsCancelled()).isFalse();
    }

    @Test
    @DisplayName("Sin flags activos no publica nada")
    void noFlags_publishesNothing() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = contextWithDefender("Charizard", "Wing Attack", Player.ONE);

        new CancelDefenderModifiersEffect(false, false, false, publisher).applyCancelModifiers(ctx);

        verifyNoInteractions(publisher);
    }

    private static AttackContext contextWithDefender(String defenderName, String attackName, Player owner) {
        Card defenderCard = Card.builder().name(defenderName).build();
        CardInPlay defender = CardInPlay.builder().card(defenderCard).build();
        return AttackContext.builder()
                .attacker(CardInPlay.builder().build())
                .defender(defender)
                .attackerOwner(owner)
                .attack(Attack.builder().name(attackName).build())
                .build();
    }
}
