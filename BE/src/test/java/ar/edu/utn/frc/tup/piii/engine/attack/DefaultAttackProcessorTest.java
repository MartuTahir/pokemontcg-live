package ar.edu.utn.frc.tup.piii.engine.attack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackResolution;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.event.AttackResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ConditionAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DefaultAttackProcessorTest {

    private final DamageCalculator damageCalculator = mock(DamageCalculator.class);
    private final KnockoutResolver knockoutResolver = mock(KnockoutResolver.class);
    private final VictoryConditionChecker victoryConditionChecker = mock(VictoryConditionChecker.class);
    private final MatchEventPublisher eventPublisher = mock(MatchEventPublisher.class);
    private final DefaultAttackProcessor processor =
            new DefaultAttackProcessor(
                    damageCalculator, knockoutResolver, victoryConditionChecker, eventPublisher,
                    new PassiveAbilityRegistry(Map.of()), mock(CoinFlipper.class));

    @Test
    @DisplayName("Ataque que agrega condiciÃ³n nueva publica CONDITION_APPLIED al defensor")
    void process_whenAttackAddsCondition_publishesConditionAppliedForDefender() {
        CardInPlay defender = active();
        GameState state = stateWith(defender);
        Attack attack = attack("Poison Powder");
        AttackAction action = new AttackAction(Player.ONE, attack);
        when(damageCalculator.compute(state, attack, List.of())).thenAnswer(invocation -> {
            defender.getConditions().add(StatusCondition.ENVENENADO);
            return new AttackResolution(20, 0);
        });
        when(knockoutResolver.resolve(state)).thenReturn(new KnockoutOutcome(List.of(), Set.of()));

        processor.process(state, action);

        ArgumentCaptor<MatchEvent> events = ArgumentCaptor.forClass(MatchEvent.class);
        verify(eventPublisher, org.mockito.Mockito.times(2)).publish(events.capture());
        assertThat(events.getAllValues().get(0)).isInstanceOf(AttackResolvedEvent.class);
        assertThat(events.getAllValues().get(1))
                .isEqualTo(new ConditionAppliedEvent(Player.TWO, StatusCondition.ENVENENADO));
    }

    @Test
    @DisplayName("CondiciÃ³n que ya estaba presente no vuelve a publicar CONDITION_APPLIED")
    void process_whenConditionWasAlreadyPresent_doesNotPublishConditionAppliedAgain() {
        CardInPlay defender = active(StatusCondition.ENVENENADO);
        GameState state = stateWith(defender);
        Attack attack = attack("Poison Powder");
        AttackAction action = new AttackAction(Player.ONE, attack);
        when(damageCalculator.compute(state, attack, List.of())).thenAnswer(invocation -> {
            defender.getConditions().add(StatusCondition.ENVENENADO);
            return new AttackResolution(20, 0);
        });
        when(knockoutResolver.resolve(state)).thenReturn(new KnockoutOutcome(List.of(), Set.of()));

        processor.process(state, action);

        ArgumentCaptor<MatchEvent> events = ArgumentCaptor.forClass(MatchEvent.class);
        verify(eventPublisher).publish(events.capture());
        assertThat(events.getValue()).isInstanceOf(AttackResolvedEvent.class);
        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    @DisplayName("CondiciÃ³n nueva en el atacante tambiÃ©n publica CONDITION_APPLIED")
    void process_whenAttackAddsConditionToAttacker_publishesConditionAppliedForAttacker() {
        CardInPlay attackerActive = active();
        CardInPlay defender = active();
        GameState state = stateWith(attackerActive, defender);
        Attack attack = attack("Hypno Headbutt");
        AttackAction action = new AttackAction(Player.ONE, attack);
        when(damageCalculator.compute(state, attack, List.of())).thenAnswer(invocation -> {
            attackerActive.getConditions().add(StatusCondition.DORMIDO);
            return new AttackResolution(60, 0);
        });
        when(knockoutResolver.resolve(state)).thenReturn(new KnockoutOutcome(List.of(), Set.of()));

        processor.process(state, action);

        ArgumentCaptor<MatchEvent> events = ArgumentCaptor.forClass(MatchEvent.class);
        verify(eventPublisher, org.mockito.Mockito.times(2)).publish(events.capture());
        assertThat(events.getAllValues().get(0)).isInstanceOf(AttackResolvedEvent.class);
        assertThat(events.getAllValues().get(1))
                .isEqualTo(new ConditionAppliedEvent(Player.ONE, StatusCondition.DORMIDO));
    }

    private static GameState stateWith(CardInPlay defender) {
        return stateWith(active(), defender);
    }

    private static GameState stateWith(CardInPlay attackerActive, CardInPlay defender) {
        EnumMap<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().activePokemon(attackerActive).build());
        players.put(Player.TWO, PlayerState.builder().activePokemon(defender).build());
        return GameState.builder()
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
    }

    private static CardInPlay active(StatusCondition... conditions) {
        return CardInPlay.builder()
                .conditions(new ArrayList<>(List.of(conditions)))
                .build();
    }

    private static Attack attack(String name) {
        return Attack.builder().name(name).baseDamage(20).build();
    }
}
