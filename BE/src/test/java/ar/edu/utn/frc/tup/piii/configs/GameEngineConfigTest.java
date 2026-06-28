package ar.edu.utn.frc.tup.piii.configs;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.NoAbilityEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.UpsideDownEvolutionEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.WaterShurikenEffect;
import org.junit.jupiter.api.Test;

class GameEngineConfigTest {

    private final GameEngineConfig config = new GameEngineConfig();

    /**
     * T13 — both activated-ability strategies must be present and of the correct type.
     * Fails if registration is missing (returns NoAbilityEffect sentinel instead).
     */
    @Test
    void abilityEffectRegistryContainsWaterShurikenAndUpsideDownEvolution() {
        AbilityEffectRegistry registry = config.abilityEffectRegistry();

        assertThat(registry.find("Water Shuriken"))
                .isNotNull()
                .isNotSameAs(NoAbilityEffect.INSTANCE)
                .isInstanceOf(WaterShurikenEffect.class);

        assertThat(registry.find("Upside-Down Evolution"))
                .isNotNull()
                .isNotSameAs(NoAbilityEffect.INSTANCE)
                .isInstanceOf(UpsideDownEvolutionEffect.class);
    }
}
