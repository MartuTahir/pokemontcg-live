package ar.edu.utn.frc.tup.piii.dtos.matches;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link CardInPlayDto} builder defaults.
 */
class CardInPlayDtoTest {

    @Test
    @DisplayName("S4: abilitiesUsedThisTurn defaults to non-null empty list via builder")
    void abilitiesUsedThisTurnDefaultsToEmptyNonNull() {
        CardInPlayDto dto = CardInPlayDto.builder().build();

        assertThat(dto.getAbilitiesUsedThisTurn()).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("abilitiesUsedThisTurn list is mutable for #504 future use")
    void abilitiesUsedThisTurnIsMutable() {
        CardInPlayDto dto = CardInPlayDto.builder().build();

        // #504 will append to this list per turn; it must not be immutable.
        dto.getAbilitiesUsedThisTurn().add("Mystical Fire");

        assertThat(dto.getAbilitiesUsedThisTurn()).containsExactly("Mystical Fire");
    }
}
