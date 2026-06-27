package ar.edu.utn.frc.tup.piii.engine.model.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Card} immutability and default-value contracts.
 */
class CardTest {

    private static Ability mysticalFire() {
        return Ability.builder()
                .name("Mystical Fire")
                .text("Discard a Fire energy to deal 20 damage.")
                .abilityType(AbilityType.ACTIVATED)
                .build();
    }

    @Nested
    @DisplayName("abilities — unmodifiability (S3)")
    class AbilitiesUnmodifiable {

        @Test
        void getAbilitiesReturnsUnmodifiableView() {
            Card card = Card.builder()
                    .id("xy1-26")
                    .name("Delphox")
                    .type(CardType.POKEMON_FASE_2)
                    .abilities(List.of(mysticalFire()))
                    .build();

            assertThatThrownBy(() -> card.getAbilities().add(mysticalFire()))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void callerMutatingSourceListDoesNotAffectCard() {
            java.util.List<Ability> mutable = new java.util.ArrayList<>();
            mutable.add(mysticalFire());
            Card card = Card.builder()
                    .id("xy1-26")
                    .name("Delphox")
                    .type(CardType.POKEMON_FASE_2)
                    .abilities(mutable)
                    .build();

            mutable.clear();

            assertThat(card.getAbilities()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("abilities — null coercion to empty (S8 precondition)")
    class AbilitiesNullCoercion {

        @Test
        void nullAbilitiesDefaultsToEmptyList() {
            Card card = Card.builder()
                    .id("xy1-1")
                    .name("Bulbasaur")
                    .type(CardType.POKEMON_BASICO)
                    .abilities(null)
                    .build();

            assertThat(card.getAbilities()).isNotNull().isEmpty();
        }

        @Test
        void builderWithoutAbilitiesFieldDefaultsToEmptyList() {
            Card card = Card.builder()
                    .id("xy1-1")
                    .name("Bulbasaur")
                    .type(CardType.POKEMON_BASICO)
                    .build();

            assertThat(card.getAbilities()).isNotNull().isEmpty();
        }

        @Test
        void emptyAbilitiesListAlsoReturnsEmptyUnmodifiable() {
            Card card = Card.builder()
                    .id("xy1-1")
                    .name("Bulbasaur")
                    .type(CardType.POKEMON_BASICO)
                    .abilities(List.of())
                    .build();

            assertThat(card.getAbilities()).isEmpty();
            assertThatThrownBy(() -> card.getAbilities().add(mysticalFire()))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
