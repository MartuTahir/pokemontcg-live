package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Strategy for activated Pokemon ability effects.
 *
 * <p>Ability effects run from {@code USE_ABILITY} during MAIN phase, outside the
 * attack damage pipeline. Implementations mutate the provided {@link GameState}
 * directly and may use {@link EffectContext} for future picker-backed abilities.</p>
 */
public interface AbilityEffectStrategy {

    /**
     * Applies the ability effect.
     *
     * @param state authoritative mutable match state
     * @param ctx optional effect context; picker-free abilities receive {@link EffectContext#none()}
     */
    void apply(GameState state, EffectContext ctx);
}
