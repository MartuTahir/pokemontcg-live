package ar.edu.utn.frc.tup.piii.engine.damage;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The DamageCalculator is a thin boundary: it must read the current player's
 * Active as attacker and the opponent's Active as defender, then delegate to
 * the pipeline and return its result.
 */
class DefaultDamageCalculatorTest {

    private static final Attack ATTACK = Attack.builder().name("Test").build();

    @Test
    void passesCurrentPlayerActiveAsAttackerAndOpponentActiveAsDefender() {
        CardInPlay playerOneActive = CardInPlay.builder().build();
        CardInPlay playerTwoActive = CardInPlay.builder().build();
        GameState state = stateWith(Player.ONE, playerOneActive, playerTwoActive);

        CapturingPipeline pipeline = new CapturingPipeline(40);
        int damage = new DefaultDamageCalculator(pipeline).compute(state, ATTACK);

        assertThat(damage).isEqualTo(40);
        assertThat(pipeline.attacker).isSameAs(playerOneActive);
        assertThat(pipeline.defender).isSameAs(playerTwoActive);
        assertThat(pipeline.attack).isSameAs(ATTACK);
    }

    @Test
    void perspectiveFollowsTheCurrentPlayer() {
        CardInPlay playerOneActive = CardInPlay.builder().build();
        CardInPlay playerTwoActive = CardInPlay.builder().build();
        GameState state = stateWith(Player.TWO, playerOneActive, playerTwoActive);

        CapturingPipeline pipeline = new CapturingPipeline(10);
        new DefaultDamageCalculator(pipeline).compute(state, ATTACK);

        // current player is TWO, so TWO attacks and ONE defends.
        assertThat(pipeline.attacker).isSameAs(playerTwoActive);
        assertThat(pipeline.defender).isSameAs(playerOneActive);
    }

    private static GameState stateWith(
            Player current, CardInPlay oneActive, CardInPlay twoActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().activePokemon(oneActive).build());
        players.put(Player.TWO, PlayerState.builder().activePokemon(twoActive).build());
        return GameState.builder().currentPlayer(current).players(players).build();
    }

    /** Records what the calculator handed to the pipeline; returns a fixed damage. */
    private static final class CapturingPipeline implements AttackPipeline {
        private final int result;
        private CardInPlay attacker;
        private CardInPlay defender;
        private Attack attack;

        private CapturingPipeline(int result) {
            this.result = result;
        }

        @Override
        public int resolve(CardInPlay attacker, CardInPlay defender, Attack attack) {
            this.attacker = attacker;
            this.defender = defender;
            this.attack = attack;
            return result;
        }
    }
}
