package ar.edu.utn.frc.tup.piii.engine.damage;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import java.util.EnumMap;
import java.util.List;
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

    @Test
    void computeReturnsBothDamagesAndForwardsSelectedTargets() {
        CardInPlay playerOneActive = CardInPlay.builder().build();
        CardInPlay playerTwoActive = CardInPlay.builder().build();
        GameState state = stateWith(Player.ONE, playerOneActive, playerTwoActive);
        List<TargetRef> targets = List.of(TargetRef.active(Player.TWO));

        CapturingPipeline pipeline = new CapturingPipeline(50, 20);
        AttackResolution resolution =
                new DefaultDamageCalculator(pipeline).compute(state, ATTACK, targets);

        assertThat(resolution.defenderDamage()).isEqualTo(50);
        assertThat(resolution.additionalAttackerDamage()).isEqualTo(20);
        assertThat(pipeline.selectedTargets).isEqualTo(targets);
    }

    @Test
    void abortedAttackYieldsNoDefenderDamageButKeepsAttackerSelfDamage() {
        CardInPlay playerOneActive = CardInPlay.builder().build();
        CardInPlay playerTwoActive = CardInPlay.builder().build();
        GameState state = stateWith(Player.ONE, playerOneActive, playerTwoActive);

        // Confusion tails (RF-01c step 2): attack fails but the attacker still
        // takes self-damage. Defender damage must be zeroed; self-damage stays.
        CapturingPipeline pipeline = new CapturingPipeline(70, 30);
        pipeline.aborted = true;
        AttackResolution resolution =
                new DefaultDamageCalculator(pipeline).compute(state, ATTACK, List.of());

        assertThat(resolution.defenderDamage()).isZero();
        assertThat(resolution.additionalAttackerDamage()).isEqualTo(30);
    }

    @Test
    void forwardsTheSharedFieldStadiumToThePipeline() {
        CardInPlay playerOneActive = CardInPlay.builder().build();
        CardInPlay playerTwoActive = CardInPlay.builder().build();
        StadiumInPlay stadium = StadiumInPlay.builder()
                .card(Card.builder().id("xy1-126").build())
                .owner(Player.ONE)
                .build();
        GameState state = stateWith(Player.ONE, playerOneActive, playerTwoActive);
        state.setSharedField(stadium);

        CapturingPipeline pipeline = new CapturingPipeline(0);
        new DefaultDamageCalculator(pipeline).compute(state, ATTACK);

        assertThat(pipeline.activeStadium).isSameAs(stadium);
    }

    @Test
    void forwardsANullStadiumWhenTheSharedFieldIsEmpty() {
        CardInPlay playerOneActive = CardInPlay.builder().build();
        CardInPlay playerTwoActive = CardInPlay.builder().build();
        GameState state = stateWith(Player.ONE, playerOneActive, playerTwoActive);

        CapturingPipeline pipeline = new CapturingPipeline(0);
        new DefaultDamageCalculator(pipeline).compute(state, ATTACK);

        assertThat(pipeline.activeStadium).isNull();
    }

    @Test
    void defenderSideMissingFromPlayersMapYieldsNullDefenderAndNoNpe() {
        // Given a state whose players map only contains Player.ONE, the opponent
        // (defender) side is absent: activePokemon() must take its null branch and
        // bench() its List.of() branch, without throwing.
        CardInPlay playerOneActive = CardInPlay.builder().build();
        GameState state = stateWithMissingSide(Player.ONE, playerOneActive);

        CapturingPipeline pipeline = new CapturingPipeline(0);
        int damage = new DefaultDamageCalculator(pipeline).compute(state, ATTACK);

        assertThat(damage).isZero();
        assertThat(pipeline.attacker).isSameAs(playerOneActive);
        assertThat(pipeline.defender).isNull();
    }

    @Test
    void attackerSideMissingFromPlayersMapYieldsNullAttackerAndNoNpe() {
        // Given a state where current player is ONE but the map only holds TWO,
        // the attacker side is absent: activePokemon() returns null and bench()
        // returns List.of() for the missing attacker, without throwing.
        CardInPlay playerTwoActive = CardInPlay.builder().build();
        GameState state = stateWithMissingSide(Player.TWO, playerTwoActive);
        state.setCurrentPlayer(Player.ONE);

        CapturingPipeline pipeline = new CapturingPipeline(0);
        int damage = new DefaultDamageCalculator(pipeline).compute(state, ATTACK);

        assertThat(damage).isZero();
        assertThat(pipeline.attacker).isNull();
        assertThat(pipeline.defender).isSameAs(playerTwoActive);
    }

    private static GameState stateWith(
            Player current, CardInPlay oneActive, CardInPlay twoActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().activePokemon(oneActive).build());
        players.put(Player.TWO, PlayerState.builder().activePokemon(twoActive).build());
        return GameState.builder().currentPlayer(current).players(players).build();
    }

    /** Builds a state with only ONE side present, to exercise the null-side branches. */
    private static GameState stateWithMissingSide(Player only, CardInPlay onlyActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(only, PlayerState.builder().activePokemon(onlyActive).build());
        return GameState.builder().currentPlayer(only).players(players).build();
    }

    /** Records what the calculator handed to the pipeline; returns a fixed context. */
    private static final class CapturingPipeline implements AttackPipeline {
        private final int defenderDamage;
        private final int additionalAttackerDamage;
        private boolean aborted;
        private CardInPlay attacker;
        private CardInPlay defender;
        private Attack attack;
        private List<TargetRef> selectedTargets;
        private StadiumInPlay activeStadium;

        private CapturingPipeline(int defenderDamage) {
            this(defenderDamage, 0);
        }

        private CapturingPipeline(int defenderDamage, int additionalAttackerDamage) {
            this.defenderDamage = defenderDamage;
            this.additionalAttackerDamage = additionalAttackerDamage;
        }

        @Override
        public AttackContext resolveContext(AttackContextInputs inputs) {
            this.attacker = inputs.getAttacker();
            this.defender = inputs.getDefender();
            this.attack = inputs.getAttack();
            this.selectedTargets = inputs.getSelectedTargets();
            this.activeStadium = inputs.getActiveStadium();
            return AttackContext.builder()
                    .attacker(inputs.getAttacker())
                    .defender(inputs.getDefender())
                    .attack(inputs.getAttack())
                    .damage(defenderDamage)
                    .additionalAttackerDamage(additionalAttackerDamage)
                    .aborted(aborted)
                    .selectedTargets(inputs.getSelectedTargets())
                    .activeStadium(inputs.getActiveStadium())
                    .attackerOwner(inputs.getAttackerOwner())
                    .attackerBench(inputs.getAttackerBench())
                    .oppBench(inputs.getOppBench())
                    .build();
        }
    }
}
