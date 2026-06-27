package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Null Object for unregistered activated abilities.
 */
public final class NoAbilityEffect implements AbilityEffectStrategy {

    public static final NoAbilityEffect INSTANCE = new NoAbilityEffect();

    private NoAbilityEffect() {
        // Use INSTANCE.
    }

    @Override
    public void apply(GameState state, EffectContext ctx) {
        // Intentionally empty.
    }
}
