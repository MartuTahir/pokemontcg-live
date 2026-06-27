package ar.edu.utn.frc.tup.piii.engine.damage;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * RF-01c pipeline assembly: handlers run in order, the chain short-circuits on
 * abort (an aborted attack deals 0), and the damage computed by the chain is
 * returned.
 */
class DefaultAttackPipelineTest {

    private static final Attack ATTACK = Attack.builder().name("Test").build();

    @Test
    void runsHandlersInRegisteredOrder() {
        List<String> calls = new ArrayList<>();
        AttackHandler first = ctx -> calls.add("first");
        AttackHandler second = ctx -> calls.add("second");
        AttackHandler third = ctx -> calls.add("third");

        new DefaultAttackPipeline(List.of(first, second, third)).resolve(null, null, ATTACK);

        assertThat(calls).containsExactly("first", "second", "third");
    }

    @Test
    void stopsTheChainAfterAHandlerAborts() {
        List<String> calls = new ArrayList<>();
        AttackHandler aborts = ctx -> {
            calls.add("aborts");
            ctx.setAborted(true);
        };
        AttackHandler shouldNotRun = ctx -> calls.add("shouldNotRun");

        int damage = new DefaultAttackPipeline(List.of(aborts, shouldNotRun))
                .resolve(null, null, ATTACK);

        assertThat(calls).containsExactly("aborts");
        assertThat(damage).isZero();
    }

    @Test
    void returnsDamageComputedByTheChain() {
        AttackHandler damageStep = ctx -> ctx.setDamage(60);

        int damage = new DefaultAttackPipeline(List.of(damageStep)).resolve(null, null, ATTACK);

        assertThat(damage).isEqualTo(60);
    }

    @Test
    void emptyChainDealsZero() {
        int damage = new DefaultAttackPipeline(List.of()).resolve(null, null, ATTACK);

        assertThat(damage).isZero();
    }

    @Test
    void resolveContextCopiesSelectedTargetsIntoTheContext() {
        List<TargetRef> targets = List.of(TargetRef.active(Player.TWO));
        AttackHandler readsTargets = ctx -> ctx.setDamage(ctx.getSelectedTargets().size() * 10);

        AttackContext ctx = new DefaultAttackPipeline(List.of(readsTargets))
                .resolveContext(AttackContextInputs.builder()
                        .attack(ATTACK)
                        .selectedTargets(targets)
                        .build());

        assertThat(ctx.getSelectedTargets()).isEqualTo(targets);
        assertThat(ctx.getDamage()).isEqualTo(10);
    }

    @Test
    void resolveContextExposesBothDefenderAndAttackerDamage() {
        AttackHandler step = ctx -> {
            ctx.setDamage(60);
            ctx.setAdditionalAttackerDamage(30);
        };

        AttackContext ctx = new DefaultAttackPipeline(List.of(step))
                .resolveContext(AttackContextInputs.builder()
                        .attack(ATTACK)
                        .build());

        assertThat(ctx.getDamage()).isEqualTo(60);
        assertThat(ctx.getAdditionalAttackerDamage()).isEqualTo(30);
    }

    @Test
    void resolveContextCopiesTheActiveStadiumIntoTheContext() {
        StadiumInPlay stadium = StadiumInPlay.builder()
                .card(Card.builder().id("xy1-126").build())
                .owner(Player.ONE)
                .build();
        AttackHandler readsStadium = ctx -> {
            if (ctx.getActiveStadium() != null) {
                ctx.setDamage(50);
            }
        };

        AttackContext ctx = new DefaultAttackPipeline(List.of(readsStadium))
                .resolveContext(AttackContextInputs.builder()
                        .attack(ATTACK)
                        .activeStadium(stadium)
                        .build());

        assertThat(ctx.getActiveStadium()).isSameAs(stadium);
        assertThat(ctx.getDamage()).isEqualTo(50);
    }

    @Test
    void resolveStillShortCircuitsThroughResolveContext() {
        AttackHandler aborts = ctx -> ctx.setAborted(true);

        int damage = new DefaultAttackPipeline(List.of(aborts)).resolve(null, null, ATTACK);

        assertThat(damage).isZero();
    }
}
