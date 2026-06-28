package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectException;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AnyTargetDamageCounterEffectTest {

    private final AnyTargetDamageCounterEffect effect = new AnyTargetDamageCounterEffect(3);

    @Test
    void activeTarget_placesCountersDirectly() {
        CardInPlay active = pokemon("opp-active");
        GameState state = stateWithOpponentActive(active);
        EffectContext ctx = EffectContext.forAbility(
                List.of(TargetRef.active(Player.TWO)), null, BoardPosition.active());

        effect.apply(state, ctx);

        assertThat(active.getDamageCounters()).isEqualTo(3);
    }

    @Test
    void benchTarget_placesCountersOnBenchSlot() {
        CardInPlay bench0 = pokemon("bench-0");
        GameState state = stateWithOpponentBench(bench0);
        EffectContext ctx = EffectContext.forAbility(
                List.of(TargetRef.bench(Player.TWO, 0)), null, BoardPosition.active());

        effect.apply(state, ctx);

        assertThat(bench0.getDamageCounters()).isEqualTo(3);
    }

    @Test
    void countersZeroOrLess_throwsIllegalArgument() {
        assertThatThrownBy(() -> new AnyTargetDamageCounterEffect(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AnyTargetDamageCounterEffect(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void missingTarget_throwsAbilityEffectException() {
        GameState state = stateWithOpponentActive(pokemon("opp"));
        EffectContext ctx = EffectContext.none(); // no targets

        assertThatThrownBy(() -> effect.apply(state, ctx))
                .isInstanceOf(AbilityEffectException.class);
    }

    // ---- helpers ----

    private static CardInPlay pokemon(String id) {
        return CardInPlay.builder()
                .card(Card.builder().id(id).name(id).type(CardType.POKEMON_BASICO).hp(100).build())
                .build();
    }

    private static GameState stateWithOpponentActive(CardInPlay opponentActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(pokemon("own-active"))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(opponentActive)
                .build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
    }

    private static GameState stateWithOpponentBench(CardInPlay bench0) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(pokemon("own-active"))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(pokemon("opp-active"))
                .bench(new ArrayList<>(List.of(bench0)))
                .build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
    }
}
