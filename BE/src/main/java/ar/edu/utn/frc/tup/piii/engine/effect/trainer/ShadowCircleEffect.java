package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Shadow Circle (xy1-126, Estadio): each Pokémon that has any Darkness Energy
 * attached to it (both players') has no Weakness.
 *
 * <p>A Stadium is placement with an ongoing, passive effect: putting it on the
 * shared field (and discarding the previous Stadium) is handled by the
 * {@code TrainerEffectExecutor}. The "no Weakness" rule is read from
 * {@code GameState.sharedField} at attack time by {@code CalculateDamageHandler}
 * (RF-01c step 6, weakness sub-step; #119): the ×2 multiplier is skipped when
 * the defender has any Darkness Energy attached. This strategy therefore has
 * no immediate state change — it exists so the registry recognises the card
 * instead of reporting it as unknown, exactly like {@link FairyGardenEffect}.</p>
 */
public final class ShadowCircleEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-126";

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        // No immediate effect: the Stadium swap is done by the executor and the
        // "no Weakness" rule is read from sharedField by CalculateDamageHandler (#119).
    }
}
