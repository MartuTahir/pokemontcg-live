package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import java.util.Map;

/**
 * Registry that maps attack names to their {@link AttackEffectStrategy}
 * (RNF-04). Adding support for a new attack effect means registering a new
 * strategy here — never editing the RF-01c handlers (Open/Closed).
 *
 * <p>Lookups never return {@code null}: unregistered names (and null
 * names/attacks, for robustness) resolve to {@link NoEffect#INSTANCE}, the
 * Null Object that keeps the handlers free of conditional plumbing.</p>
 */
public class AttackEffectRegistry {

    private final Map<String, AttackEffectStrategy> strategies;

    /**
     * @param strategies strategies keyed by exact attack name; defensively
     *                   copied, so later changes to the source map are ignored
     */
    public AttackEffectRegistry(Map<String, AttackEffectStrategy> strategies) {
        this.strategies = Map.copyOf(strategies);
    }

    /**
     * Resolves the strategy registered for the given attack name.
     *
     * @param attackName exact attack name as printed on the card; may be null
     * @return the registered strategy, or {@link NoEffect#INSTANCE} when there
     *         is no match
     */
    public AttackEffectStrategy find(String attackName) {
        if (attackName == null) {
            return NoEffect.INSTANCE;
        }
        return strategies.getOrDefault(attackName, NoEffect.INSTANCE);
    }

    /**
     * Convenience overload used by the handlers: resolves by the attack's name.
     *
     * @param attack the attack being resolved through the pipeline; may be null
     * @return the registered strategy, or {@link NoEffect#INSTANCE} when there
     *         is no match
     */
    public AttackEffectStrategy find(Attack attack) {
        return find(attack == null ? (String) null : attack.getName());
    }
}
