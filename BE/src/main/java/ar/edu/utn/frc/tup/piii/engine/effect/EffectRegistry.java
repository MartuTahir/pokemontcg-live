package ar.edu.utn.frc.tup.piii.engine.effect;

import java.util.Optional;

/**
 * Resolves the {@link EffectStrategy} for a card by its identifier (RF-02).
 *
 * <p>External to the engine flow: the {@code TurnManager}/executor asks the
 * registry for the strategy of the card being played, so adding a card never
 * touches the engine — only a new strategy is registered (Open/Closed).</p>
 *
 * <p>A miss returns {@link Optional#empty()} rather than throwing, so an unknown
 * card surfaces as a clear, controlled error through the engine's normal
 * {@code ValidationResult} channel and never breaks the match.</p>
 */
public interface EffectRegistry {

    /**
     * @param cardId the pokemontcg.io card identifier (e.g. {@code "xy1-122"})
     * @return the strategy for that card, or empty if none is registered
     */
    Optional<EffectStrategy> find(String cardId);
}
