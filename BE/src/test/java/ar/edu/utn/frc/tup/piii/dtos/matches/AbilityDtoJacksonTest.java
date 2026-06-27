package ar.edu.utn.frc.tup.piii.dtos.matches;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Jackson serialization contract for {@link AbilityDto}.
 *
 * <p>S7: the {@code abilityType} field MUST appear on the wire as a String
 * (e.g. {@code "ACTIVATED"}), not as an enum ordinal or wrapper object.</p>
 */
class AbilityDtoJacksonTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("S7: abilityType serializes as String value on the wire")
    void abilityTypeSerializesAsString() throws Exception {
        AbilityDto dto = AbilityDto.builder()
                .name("Mystical Fire")
                .text("Discard a [R] Energy.")
                .abilityType("ACTIVATED")
                .build();

        String json = objectMapper.writeValueAsString(dto);

        assertThat(json).contains("\"abilityType\":\"ACTIVATED\"");
        assertThat(json).contains("\"name\":\"Mystical Fire\"");
        assertThat(json).contains("\"text\":\"Discard a [R] Energy.\"");
    }

    @Test
    @DisplayName("AbilityDto round-trip preserves all fields")
    void roundTripPreservesFields() throws Exception {
        AbilityDto original = AbilityDto.builder()
                .name("Fur Coat")
                .text("Reduces damage from attacks by 20.")
                .abilityType("PASSIVE")
                .build();

        String json = objectMapper.writeValueAsString(original);
        AbilityDto deserialized = objectMapper.readValue(json, AbilityDto.class);

        assertThat(deserialized.getName()).isEqualTo("Fur Coat");
        assertThat(deserialized.getText()).isEqualTo("Reduces damage from attacks by 20.");
        assertThat(deserialized.getAbilityType()).isEqualTo("PASSIVE");
    }
}
