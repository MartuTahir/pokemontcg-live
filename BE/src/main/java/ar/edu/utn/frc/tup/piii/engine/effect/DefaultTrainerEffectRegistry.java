package ar.edu.utn.frc.tup.piii.engine.effect;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Default {@link TrainerEffectRegistry} backed by an immutable
 * {@code id -> strategy} map built from the available
 * {@link TrainerEffectStrategy} implementations.
 *
 * <p>Plain POJO with no framework annotations: a {@code @Configuration} in the
 * {@code configs} package assembles the strategy list and wires this bean,
 * keeping the engine decoupled from Spring (enforced by the ArchUnit isolation
 * test).</p>
 */
public class DefaultTrainerEffectRegistry implements TrainerEffectRegistry {

    private final Map<String, EffectStrategy> byCardId;

    /**
     * @param strategies every registered card effect; each contributes its own
     *                   {@link TrainerEffectStrategy#cardId()} as the lookup key
     * @throws IllegalArgumentException if two strategies declare the same card id
     */
    public DefaultTrainerEffectRegistry(List<? extends TrainerEffectStrategy> strategies) {
        Map<String, EffectStrategy> map = new LinkedHashMap<>();
        for (TrainerEffectStrategy strategy : strategies) {
            EffectStrategy previous = map.putIfAbsent(strategy.cardId(), strategy);
            if (previous != null) {
                throw new IllegalArgumentException(
                        "Dos estrategias declaran la misma carta: " + strategy.cardId());
            }
        }
        this.byCardId = Map.copyOf(map);
    }

    @Override
    public Optional<EffectStrategy> find(String cardId) {
        return Optional.ofNullable(byCardId.get(cardId));
    }
}
