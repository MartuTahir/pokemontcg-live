package ar.edu.utn.frc.tup.piii.engine.modifier;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import org.junit.jupiter.api.Test;

class ActiveModifierTest {

    @Test
    void testActiveModifierLifecycle() {
        Player owner = Player.ONE;
        CoinFlipper mockFlipper = () -> true;

        ActiveModifier prevent = new PreventDamageModifier(owner, 1);
        ActiveModifier reduction = new DamageReductionModifier(30, owner, 2);
        ActiveModifier disableAttack = new DisableAttackModifier(owner, 1);
        ActiveModifier disableRetreat = new DisableRetreatModifier(owner, 1);
        ActiveModifier disableAbility = new DisableAbilityModifier(owner, 1);
        ActiveModifier reuseLock = new ReuseLockModifier("Slash", owner, 1);
        ActiveModifier parry = new ParryOnAttackModifier(mockFlipper, owner, 1);

        assertThat(prevent.turnsRemaining()).isEqualTo(1);
        assertThat(prevent.owner()).isEqualTo(owner);

        ActiveModifier decrementedPrevent = prevent.decrement();
        assertThat(decrementedPrevent.turnsRemaining()).isEqualTo(0);
        assertThat(decrementedPrevent.owner()).isEqualTo(owner);

        assertThat(reduction.turnsRemaining()).isEqualTo(2);
        assertThat(reduction.decrement().turnsRemaining()).isEqualTo(1);

        assertThat(disableAttack.turnsRemaining()).isEqualTo(1);
        assertThat(disableRetreat.turnsRemaining()).isEqualTo(1);
        assertThat(disableAbility.turnsRemaining()).isEqualTo(1);

        assertThat(((ReuseLockModifier) reuseLock).attackName()).isEqualTo("Slash");
        assertThat(((ParryOnAttackModifier) parry).coinFlipper()).isSameAs(mockFlipper);
    }
}
