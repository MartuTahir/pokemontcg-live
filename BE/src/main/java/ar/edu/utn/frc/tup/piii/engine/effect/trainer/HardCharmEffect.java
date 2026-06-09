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
 * reduction is read from {@code attachedTool} at attack time by
 * {@code CalculateDamageHandler} (RF-01c step 6, defender modifiers, floored
 * at 0; #119). This strategy therefore has no immediate state change — it
 * exists so the registry recognises the card instead of reporting it as
 * unknown, exactly like {@link MuscleBandEffect}.</p>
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
        // reduction is read from attachedTool by CalculateDamageHandler (#119).
    }
}
