package ar.edu.utn.frc.tup.piii.engine.effect;

/**
 * An {@link EffectStrategy} that knows which card it implements, so a
 * {@link TrainerEffectRegistry} can index it by identifier (RF-02 Strategy + Registry).
 *
 * <p>Self-describing on purpose: adding a Trainer card means adding one
 * implementation that declares its own {@link #cardId()} — the registry collects
 * it without any central table to edit, honouring the Open/Closed Principle.</p>
 */
public interface TrainerEffectStrategy extends EffectStrategy {

    /**
     * @return the pokemontcg.io identifier of the card this strategy implements
     *         (e.g. {@code "xy1-122"}); used as the registry key.
     */
    String cardId();
}
