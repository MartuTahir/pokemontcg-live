package ar.edu.utn.frc.tup.piii.engine.damage;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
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
}
