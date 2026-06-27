package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import java.util.Map;

/**
 * Registry that maps exact ability names to their activated effect strategy.
 */
public class AbilityEffectRegistry {

    private final Map<String, AbilityEffectStrategy> strategies;

    public AbilityEffectRegistry(Map<String, AbilityEffectStrategy> strategies) {
        this.strategies = Map.copyOf(strategies);
    }

    public AbilityEffectStrategy find(String abilityName) {
        if (abilityName == null) {
            return NoAbilityEffect.INSTANCE;
        }
        return strategies.getOrDefault(abilityName, NoAbilityEffect.INSTANCE);
    }

    public AbilityEffectStrategy find(Ability ability) {
        return find(ability == null ? null : ability.getName());
    }
}
