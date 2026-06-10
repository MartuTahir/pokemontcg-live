package ar.edu.utn.frc.tup.piii.engine.model.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Guards the Flyweight intrinsic-state contract for {@link Attack} (#131): the
 * definition is shared by reference, so it must expose no setters and hand back
 * an unmodifiable {@code energyCost} list.
 */
class AttackImmutabilityTest {

    @Nested
    @DisplayName("no public setters (Flyweight is immutable)")
    class NoSetters {

        @Test
        void exposesNoSetterMethods() {
            assertThat(Attack.class.getMethods())
                    .filteredOn(m -> m.getName().startsWith("set"))
                    .as("Attack must not expose any setX(...) method")
                    .isEmpty();
        }

        @Test
        void allDeclaredFieldsAreFinal() {
            assertThat(Attack.class.getDeclaredFields())
                    .filteredOn(f -> !f.isSynthetic())
                    .allSatisfy(f -> assertThat(Modifier.isFinal(f.getModifiers()))
                            .as("field %s must be final", f.getName())
                            .isTrue());
        }
    }

    @Nested
    @DisplayName("energyCost is defensively copied and unmodifiable")
    class EnergyCostList {

        @Test
        void returnedListRejectsMutation() {
            Attack attack = Attack.builder()
                    .name("Flamethrower")
                    .energyCost(List.of(ElementType.FIRE, ElementType.COLORLESS))
                    .baseDamage(90)
                    .build();

            assertThatThrownBy(() -> attack.getEnergyCost().add(ElementType.WATER))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void mutatingTheSourceListDoesNotLeakIn() {
            List<ElementType> source = new ArrayList<>();
            source.add(ElementType.FIRE);

            Attack attack = Attack.builder().name("Ember").energyCost(source).build();
            source.add(ElementType.WATER);

            assertThat(attack.getEnergyCost()).containsExactly(ElementType.FIRE);
        }

        @Test
        void nullEnergyCostIsPreserved() {
            Attack attack = Attack.builder().name("Struggle").build();

            assertThat(attack.getEnergyCost()).isNull();
        }
    }
}
