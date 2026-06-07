package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Lookup contract of the {@link AttackEffectRegistry}: registered attack names
 * resolve to their strategy, everything else (unknown names, null names, null
 * attacks) resolves to the {@link NoEffect} null-object so the RF-01c handlers
 * never branch on {@code null} (RNF-04).
 */
class AttackEffectRegistryTest {

    /** Anonymous strategy: only its identity matters to the lookup tests. */
    private static final AttackEffectStrategy POISON_STING_EFFECT = new AttackEffectStrategy() { };

    private final AttackEffectRegistry registry =
            new AttackEffectRegistry(Map.of("Poison Sting", POISON_STING_EFFECT));

    @Test
    @DisplayName("Ataque registrado → devuelve su strategy")
    void registeredName_returnsItsStrategy() {
        assertThat(registry.find("Poison Sting")).isSameAs(POISON_STING_EFFECT);
    }

    @Test
    @DisplayName("Ataque sin registrar → devuelve NoEffect (null-object)")
    void unregisteredName_returnsNoEffect() {
        assertThat(registry.find("Tackle")).isSameAs(NoEffect.INSTANCE);
    }

    @Test
    @DisplayName("Nombre null → NoEffect, sin NPE")
    void nullName_returnsNoEffect() {
        assertThat(registry.find((String) null)).isSameAs(NoEffect.INSTANCE);
    }

    @Test
    @DisplayName("Lookup por Attack → resuelve por su nombre")
    void attackOverload_resolvesByName() {
        Attack poisonSting = Attack.builder().name("Poison Sting").build();

        assertThat(registry.find(poisonSting)).isSameAs(POISON_STING_EFFECT);
    }

    @Test
    @DisplayName("Attack null → NoEffect, sin NPE")
    void nullAttack_returnsNoEffect() {
        assertThat(registry.find((Attack) null)).isSameAs(NoEffect.INSTANCE);
    }
}
