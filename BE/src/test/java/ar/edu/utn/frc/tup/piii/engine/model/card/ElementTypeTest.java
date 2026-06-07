package ar.edu.utn.frc.tup.piii.engine.model.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ElementTypeTest {

    @Nested
    @DisplayName("fromApi (pokemontcg.io type token)")
    class FromApi {

        @Test
        void mapsCanonicalTokens() {
            assertThat(ElementType.fromApi("Fire")).isEqualTo(ElementType.FIRE);
            assertThat(ElementType.fromApi("Water")).isEqualTo(ElementType.WATER);
            assertThat(ElementType.fromApi("Grass")).isEqualTo(ElementType.GRASS);
            assertThat(ElementType.fromApi("Lightning")).isEqualTo(ElementType.LIGHTNING);
            assertThat(ElementType.fromApi("Psychic")).isEqualTo(ElementType.PSYCHIC);
            assertThat(ElementType.fromApi("Fighting")).isEqualTo(ElementType.FIGHTING);
            assertThat(ElementType.fromApi("Darkness")).isEqualTo(ElementType.DARKNESS);
            assertThat(ElementType.fromApi("Metal")).isEqualTo(ElementType.METAL);
            assertThat(ElementType.fromApi("Fairy")).isEqualTo(ElementType.FAIRY);
            assertThat(ElementType.fromApi("Dragon")).isEqualTo(ElementType.DRAGON);
            assertThat(ElementType.fromApi("Colorless")).isEqualTo(ElementType.COLORLESS);
        }

        @Test
        void isCaseInsensitiveAndTrims() {
            assertThat(ElementType.fromApi("  fire ")).isEqualTo(ElementType.FIRE);
            assertThat(ElementType.fromApi("COLORLESS")).isEqualTo(ElementType.COLORLESS);
        }

        @Test
        void unknownTokenThrows() {
            assertThatThrownBy(() -> ElementType.fromApi("Plasma"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Unknown element type");
        }

        @Test
        void blankOrNullThrows() {
            assertThatThrownBy(() -> ElementType.fromApi(null))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> ElementType.fromApi("   "))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("fromEnergyCardName (basic energy card)")
    class FromEnergyCardName {

        @Test
        void derivesElementFromBasicEnergyName() {
            assertThat(ElementType.fromEnergyCardName("Fire Energy")).isEqualTo(ElementType.FIRE);
            assertThat(ElementType.fromEnergyCardName("Grass Energy")).isEqualTo(ElementType.GRASS);
            assertThat(ElementType.fromEnergyCardName("Lightning Energy"))
                    .isEqualTo(ElementType.LIGHTNING);
        }

        @Test
        void nonEnergyNameThrows() {
            assertThatThrownBy(() -> ElementType.fromEnergyCardName("Venusaur-EX"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("basic energy");
        }

        @Test
        void specialEnergyNameThrows() {
            // "Double Colorless Energy" has no single element — out of scope here.
            assertThatThrownBy(() -> ElementType.fromEnergyCardName("Double Colorless Energy"))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void blankOrNullThrows() {
            assertThatThrownBy(() -> ElementType.fromEnergyCardName(null))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> ElementType.fromEnergyCardName("  "))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("displayName (RNF-06 Spanish labels)")
    class DisplayNames {

        @Test
        void everyElementHasANonBlankSpanishLabel() {
            for (ElementType element : ElementType.values()) {
                assertThat(element.getDisplayName()).isNotBlank();
            }
        }

        @Test
        void mapsKeyElementsToSpanish() {
            assertThat(ElementType.FIRE.getDisplayName()).isEqualTo("Fuego");
            assertThat(ElementType.COLORLESS.getDisplayName()).isEqualTo("Incoloro");
        }
    }
}
