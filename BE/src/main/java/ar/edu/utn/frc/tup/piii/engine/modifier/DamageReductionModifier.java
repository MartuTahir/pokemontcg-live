package ar.edu.utn.frc.tup.piii.engine.modifier;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

public record DamageReductionModifier(int amount, Player owner, int turnsRemaining) implements ActiveModifier {
    @Override
    public ActiveModifier decrement() {
        return new DamageReductionModifier(amount, owner, turnsRemaining - 1);
    }
}
