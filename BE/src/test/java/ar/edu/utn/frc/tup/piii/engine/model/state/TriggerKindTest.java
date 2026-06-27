package ar.edu.utn.frc.tup.piii.engine.model.state;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Contract lock for {@link TriggerKind}: enum must contain exactly ATTACK and ABILITY (#505).
 */
class TriggerKindTest {

    @Test
    void valuesContainAttackAndAbility() {
        assertThat(TriggerKind.values())
                .containsExactlyInAnyOrder(TriggerKind.ATTACK, TriggerKind.ABILITY);
    }
}
