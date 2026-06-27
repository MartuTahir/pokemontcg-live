package ar.edu.utn.frc.tup.piii.engine.modifier;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;

public record ParryOnAttackModifier(CoinFlipper coinFlipper, Player owner, int turnsRemaining) implements ActiveModifier {
    @Override
    public ActiveModifier decrement() {
        return new ParryOnAttackModifier(coinFlipper, owner, turnsRemaining - 1);
    }
}
