package ar.edu.utn.frc.tup.piii.engine.action;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Contract lock for {@link UseAbilityAction}: three-arg compat constructor must default
 * optional picker fields to empty / null (#505).
 */
class UseAbilityActionTest {

    @Test
    void threeArgConstructorDefaultsOptionalFieldsToEmptyAndNull() {
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Water Shuriken");

        assertThat(action.targets()).isEmpty();
        assertThat(action.handDiscardCardId()).isNull();
    }

    @Test
    void fiveArgConstructorNormalisesNullTargetsToEmpty() {
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Water Shuriken", null, "energy-1");

        assertThat(action.targets()).isEmpty();
        assertThat(action.handDiscardCardId()).isEqualTo("energy-1");
    }
}
