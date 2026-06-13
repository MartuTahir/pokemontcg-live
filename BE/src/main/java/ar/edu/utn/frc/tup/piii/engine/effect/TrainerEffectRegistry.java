package ar.edu.utn.frc.tup.piii.engine.effect;

import java.util.Optional;

/**
 * Resolves the {@link EffectStrategy} of a <em>Trainer card</em> by its
 * identifier (RF-02). Named after its actual scope (#102): it only knows
 * Trainer effects — attack effects live in the parallel
 * {@link AttackEffectRegistry}, keyed by attack name.
 *
 * <p>External to the engine flow: the executor asks the registry for the
 * strategy of the card being played, so adding a card never touches the
 * engine — only a new strategy is registered (Open/Closed).</p>
 *
 * <p>A miss returns {@link Optional#empty()} rather than throwing, so an unknown
 * card surfaces as a clear, controlled error through the engine's normal
 * {@code ValidationResult} channel and never breaks the match. (Deliberately
 * different from {@code AttackEffectRegistry}'s Null-Object miss: an unknown
 * Trainer card is a play that must be rejected, while an attack without a
 * registered effect is simply an attack with no effect text.)</p>
 */
@FunctionalInterface
public interface TrainerEffectRegistry {

    /**
     * @param cardId the pokemontcg.io card identifier (e.g. {@code "xy1-122"})
     * @return the strategy for that card, or empty if none is registered
     */
    Optional<EffectStrategy> find(String cardId);
}
