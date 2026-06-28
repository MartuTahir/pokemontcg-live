package ar.edu.utn.frc.tup.piii.engine.turn;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.modifier.ActiveModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BetweenTurnsStateTest {

    @Test
    void testActiveModifierDecrementAndRemoval() {
        // Setup players and game state
        CardInPlay p1Active = CardInPlay.builder().card(Card.builder().id("xy1-1").build()).build();
        CardInPlay p2Active = CardInPlay.builder().card(Card.builder().id("xy1-2").build()).build();

        // Add modifiers
        // P1's active modifier owned by P1 (player whose turn ended)
        ActiveModifier m1 = new PreventDamageModifier(Player.ONE, 1);
        p1Active.addModifier(m1);

        // P2's active modifier owned by P2 (not the ended player)
        ActiveModifier m2 = new PreventDamageModifier(Player.TWO, 1);
        p2Active.addModifier(m2);

        // P1's active modifier owned by P1 but turns remaining = 2
        ActiveModifier m3 = new PreventDamageModifier(Player.ONE, 2);
        p1Active.addModifier(m3);

        PlayerState one = PlayerState.builder()
                .activePokemon(p1Active)
                .bench(new ArrayList<>())
                .hand(new ArrayList<>())
                .prizeCards(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .discardPile(new ArrayList<>())
                .build();

        PlayerState two = PlayerState.builder()
                .activePokemon(p2Active)
                .bench(new ArrayList<>())
                .hand(new ArrayList<>())
                .prizeCards(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .discardPile(new ArrayList<>())
                .build();

        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);

        GameState state = GameState.builder()
                .players(players)
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE) // Turn ended player is P1
                .startingPlayer(Player.TWO)
                .turnNumber(3)
                .build();

        // Mock dependencies
        StatusEffectManager sem = mock(StatusEffectManager.class);
        KnockoutResolver kr = mock(KnockoutResolver.class);
        when(kr.resolve(any())).thenReturn(new KnockoutOutcome(List.of(), Set.of()));
        VictoryConditionChecker vcc = mock(VictoryConditionChecker.class);
        when(vcc.check(any())).thenReturn(Optional.empty());

        TurnContext context = mock(TurnContext.class);
        when(context.statusEffectManager()).thenReturn(sem);
        when(context.knockoutResolver()).thenReturn(kr);
        when(context.victoryConditionChecker()).thenReturn(vcc);
        when(context.matchEventPublisher())
                .thenReturn(mock(ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher.class));

        // Invoke BetweenTurnsState.onEnter()
        BetweenTurnsState.INSTANCE.onEnter(state, context);

        // Verify modifiers:
        // m1 (owner P1, TTL 1) should be decremented to 0 and removed
        // m3 (owner P1, TTL 2) should be decremented to 1 and kept
        // m2 (owner P2, TTL 1) should remain untouched (kept at TTL 1)
        assertThat(p1Active.getActiveModifiers()).hasSize(1);
        assertThat(p1Active.getActiveModifiers().get(0).turnsRemaining()).isEqualTo(1);
        assertThat(p1Active.getActiveModifiers().get(0).owner()).isEqualTo(Player.ONE);

        assertThat(p2Active.getActiveModifiers()).hasSize(1);
        assertThat(p2Active.getActiveModifiers().get(0).turnsRemaining()).isEqualTo(1);
        assertThat(p2Active.getActiveModifiers().get(0).owner()).isEqualTo(Player.TWO);
    }
}
