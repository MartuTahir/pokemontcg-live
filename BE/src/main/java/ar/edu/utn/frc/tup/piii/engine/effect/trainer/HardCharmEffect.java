package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Hard Charm (xy1-119, Herramienta): any damage done to the Pokémon it is
 * attached to by an opponent's attack is reduced by 20 (after Weakness and
 * Resistance).
 *
 * <p>A Tool is placement, not an immediate effect: attaching it to the chosen
 * Pokémon is handled by the {@code TrainerEffectExecutor} (#107), and the −20
 * reduction is applied at attack time by the DamageCalculator (which reads
 * {@code attachedTool}). This strategy therefore has no immediate state change —
 * it exists so the registry recognises the card instead of reporting it as
 * unknown, exactly like {@link MuscleBandEffect}.</p>
 *
 * <p>TODO(#119): the −20 defensive reduction must be read from {@code attachedTool}
 * by the DamageCalculator at step 6 (defender modifiers, after Weakness/
 * Resistance). Until that reader exists, the bonus is inert but the card is
 * playable and placed correctly.</p>
 */
public final class HardCharmEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-119";

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        // No immediate effect: placement is done by the executor and the −20
        // reduction is read from attachedTool by the DamageCalculator at attack time.
    }
}
