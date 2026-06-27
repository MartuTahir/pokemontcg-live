package ar.edu.utn.frc.tup.piii.engine.turn;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Regresión del bug de #470: un modifier auto-aplicado (owner == atacante, ej.
 * reuse-lock) debe sobrevivir el cierre del turno en que nace y seguir vivo
 * durante el <em>próximo</em> turno de su owner, expirando recién al cierre de
 * ese turno. Ejercita el decremento real de {@link BetweenTurnsState}.
 */
class BetweenTurnsStateModifierLifecycleTest {

    /** TurnContext mínimo: sin KOs, sin victoria; status manager real (no-op sin condiciones). */
    private static final TurnContext CONTEXT = new TurnContext() {
        private final StatusEffectManager status = new DefaultStatusEffectManager(() -> true);
        private final KnockoutResolver noKnockouts = state -> new KnockoutOutcome(List.of(), Set.of());
        private final VictoryConditionChecker noVictory = state -> Optional.empty();

        @Override
        public StatusEffectManager statusEffectManager() {
            return status;
        }

        @Override
        public KnockoutResolver knockoutResolver() {
            return noKnockouts;
        }

        @Override
        public VictoryConditionChecker victoryConditionChecker() {
            return noVictory;
        }

        @Override
        public MatchEventPublisher matchEventPublisher() {
            return NOOP_PUBLISHER;
        }
    };

    private static final MatchEventPublisher NOOP_PUBLISHER = new MatchEventPublisher() {
        @Override public void register(MatchEventListener listener) {}
        @Override public void publish(MatchEvent event) {}
    };

    @Test
    @DisplayName("reuse-lock auto-aplicado sigue activo en el próximo turno del atacante y expira después")
    void reuseLock_survivesUntilOwnersNextTurn() {
        CardInPlay attacker = activePokemon();
        // Lo que produce el effect ya arreglado: owner = atacante (ONE), turns = 2.
        attacker.addModifier(new ReuseLockModifier("X Blast", Player.ONE, 2));
        GameState state = duel(attacker);

        // 1) Cierra el turno de ONE (donde nació el lock): NO debe morir todavía.
        endTurnOf(state, Player.ONE);
        assertThat(attacker.findModifier(ReuseLockModifier.class)).isPresent();

        // 2) Cierra el turno de TWO: el lock es de ONE, no se toca.
        endTurnOf(state, Player.TWO);
        assertThat(attacker.findModifier(ReuseLockModifier.class))
                .as("el lock debe seguir vivo durante el próximo turno del atacante")
                .isPresent();

        // 3) Cierra el próximo turno de ONE: recién ahí expira.
        endTurnOf(state, Player.ONE);
        assertThat(attacker.findModifier(ReuseLockModifier.class))
                .as("el lock expira al cerrar el próximo turno del atacante")
                .isEmpty();
    }

    @Test
    @DisplayName("con turns=1 (valor viejo) el lock moriría un turno antes: documenta el bug")
    void reuseLock_withOldDurationExpiresTooEarly() {
        CardInPlay attacker = activePokemon();
        attacker.addModifier(new ReuseLockModifier("X Blast", Player.ONE, 1));
        GameState state = duel(attacker);

        endTurnOf(state, Player.ONE);

        assertThat(attacker.findModifier(ReuseLockModifier.class))
                .as("turns=1 se consume en el cierre del turno de creación (el bug original)")
                .isEmpty();
    }

    private static void endTurnOf(GameState state, Player ending) {
        state.setCurrentPlayer(ending);
        BetweenTurnsState.INSTANCE.onEnter(state, CONTEXT);
    }

    private static CardInPlay activePokemon() {
        return CardInPlay.builder().card(Card.builder().id("xy1-97").hp(100).build()).build();
    }

    private static GameState duel(CardInPlay oneActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().activePokemon(oneActive).build());
        players.put(Player.TWO, PlayerState.builder().activePokemon(activePokemon()).build());
        return GameState.builder()
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
    }
}
