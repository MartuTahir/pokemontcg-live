package ar.edu.utn.frc.tup.piii.engine.modifier;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

public record DisableRetreatModifier(Player owner, int turnsRemaining) implements ActiveModifier {
    @Override
    public ActiveModifier decrement() {
        return new DisableRetreatModifier(owner, turnsRemaining - 1);
    }
}
