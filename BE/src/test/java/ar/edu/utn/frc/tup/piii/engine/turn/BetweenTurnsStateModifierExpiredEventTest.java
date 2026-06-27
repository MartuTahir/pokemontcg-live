package ar.edu.utn.frc.tup.piii.engine.turn;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.ModifierExpiredEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cubre la publicación de {@link ModifierExpiredEvent} cuando un modifier expira
 * al cerrar el turno de su owner (#501 PR3).
 */
class BetweenTurnsStateModifierExpiredEventTest {

    @Test
    @DisplayName("expira un modifier → publica ModifierExpiredEvent con owner, target y tipo")
    void publishesEvent_onExpiration() {
        List<MatchEvent> published = new ArrayList<>();
        TurnContext context = contextWithPublisher(published::add);

        CardInPlay attacker = CardInPlay.builder()
                .card(Card.builder().id("xy1-97").name("Pikachu").hp(100).build()).build();
        attacker.addModifier(new ReuseLockModifier("X Blast", Player.ONE, 1));
        GameState state = duel(attacker);
        state.setCurrentPlayer(Player.ONE);

        BetweenTurnsState.INSTANCE.onEnter(state, context);

        assertThat(published).hasSize(1);
        ModifierExpiredEvent event = (ModifierExpiredEvent) published.get(0);
        assertThat(event.player()).isEqualTo(Player.ONE);
        assertThat(event.modifierType()).isEqualTo("ReuseLockModifier");
        assertThat(event.targetCard().getName()).isEqualTo("Pikachu");
    }

    private interface EventSink {
        void accept(MatchEvent event);
    }

    private static TurnContext contextWithPublisher(EventSink sink) {
        StatusEffectManager status = new DefaultStatusEffectManager(() -> true);
        KnockoutResolver noKnockouts = state -> new KnockoutOutcome(List.of(), Set.of());
        VictoryConditionChecker noVictory = state -> Optional.empty();
        MatchEventPublisher publisher = new MatchEventPublisher() {
            @Override public void register(MatchEventListener l) {}
            @Override public void publish(MatchEvent event) { sink.accept(event); }
        };
        return new TurnContext() {
            @Override public StatusEffectManager statusEffectManager() { return status; }
            @Override public KnockoutResolver knockoutResolver() { return noKnockouts; }
            @Override public VictoryConditionChecker victoryConditionChecker() { return noVictory; }
            @Override public MatchEventPublisher matchEventPublisher() { return publisher; }
        };
    }

    private static GameState duel(CardInPlay oneActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().activePokemon(oneActive).build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(Card.builder().id("xy1-1").hp(100).build()).build())
                .build());
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }
}
