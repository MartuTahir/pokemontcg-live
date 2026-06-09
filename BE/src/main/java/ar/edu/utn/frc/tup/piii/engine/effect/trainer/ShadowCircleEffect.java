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
 * {@code TrainerEffectExecutor}. The "no Weakness" rule is read at damage time by
 * the DamageCalculator, so this strategy has no immediate state change — it
 * exists so the registry recognises the card instead of reporting it as unknown,
 * exactly like {@link FairyGardenEffect}.</p>
 *
 * <p>TODO(#119): the Weakness-cancelling rule must be read from the shared field by
 * the DamageCalculator at step 3 (Weakness ×2) for any defender carrying Darkness
 * Energy. Until that reader exists, the effect is inert but the card is playable
 * and placed correctly.</p>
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
        // "no Weakness" rule is read from the shared field by the DamageCalculator.
    }
}
