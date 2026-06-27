package ar.edu.utn.frc.tup.piii.engine.modifier;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

public sealed interface ActiveModifier permits
        PreventDamageModifier,
        DamageReductionModifier,
        DisableAttackModifier,
        DisableRetreatModifier,
        DisableAbilityModifier,
        ReuseLockModifier,
        ParryOnAttackModifier {

    int turnsRemaining();
    Player owner();
    ActiveModifier decrement();
}
