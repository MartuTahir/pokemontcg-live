package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Muscle Band (xy1-121, Herramienta): the attacks of the Pokémon it is attached
 * to do 20 more damage to the opponent's Active Pokémon.
 *
 * <p>A Tool is placement, not an immediate effect: attaching it to the Active
 * Pokémon is handled by the {@code TrainerEffectExecutor}, and the +20 bonus is
 * applied at attack time by the DamageCalculator (which reads {@code attachedTool}).
 * This strategy therefore has no immediate state change — it exists so the
 * registry recognises the card instead of reporting it as unknown.</p>
 */
public final class MuscleBandEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-121";

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        // No immediate effect: placement is done by the executor and the +20 bonus
        // is read from attachedTool by the DamageCalculator at attack time.
    }
}
