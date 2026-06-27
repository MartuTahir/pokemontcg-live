package ar.edu.utn.frc.tup.piii.dtos.matches;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Transport view of a Pokémon ability (STOMP/WebSocket contract).
 *
 * <p>{@code abilityType} is a {@code String} (not an enum) for wire stability —
 * the frontend (#507) and contract tests expect {@code "ACTIVATED"} or
 * {@code "PASSIVE"} as plain Strings, matching the Attack-family POJO pattern
 * where energy costs are also carried as {@code List<String>} (design D4).</p>
 *
 * <p>The {@code MatchStateDtoMapper.toAbilityDtos()} bridge converts
 * {@code Ability.getAbilityType().name()} to the wire String.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AbilityDto {

    private String name;
    private String text;

    /**
     * Wire-format ability type: {@code "ACTIVATED"} or {@code "PASSIVE"}.
     * String, not enum, for frontend stability (design D4).
     */
    private String abilityType;
}
