package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Fairy Garden (xy1-117, Estadio): Fairy-type Pokémon (both players') have no
 * Retreat Cost.
 *
 * <p>A Stadium is placement with an ongoing, passive effect: putting it on the
 * shared field (and discarding the previous Stadium) is handled by the
 * {@code TrainerEffectExecutor}. The free-retreat rule is read from
 * {@code GameState.sharedField} at retreat time by {@code DefaultRuleValidator}
 * (#119): the effective retreat cost drops to 0 when the Active Pokémon is
 * Fairy-typed. This strategy therefore has no immediate state change — it
 * exists so the registry recognises the card instead of reporting it as unknown.</p>
 */
public final class FairyGardenEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-117";

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        // No immediate effect: the Stadium swap is done by the executor and the
        // free-retreat rule is read from sharedField by DefaultRuleValidator (#119).
    }
}
