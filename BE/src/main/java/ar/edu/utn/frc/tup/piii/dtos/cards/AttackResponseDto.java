package ar.edu.utn.frc.tup.piii.dtos.cards;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One attack on a Pokémon card as exposed by {@code GET /api/v1/cards}.
 *
 * <p>Decoupled from the pokemontcg.io upstream DTO so the HTTP contract stays stable.
 * {@code convertedEnergyCost} is intentionally dropped (the FE can derive it from
 * {@code cost.size()}). {@code @JsonIgnoreProperties} lets the service deserialize the
 * stored {@code attacks_json} blob (which still contains that field) without errors.</p>
 *
 * <p>{@code nameEs} and {@code textEs} are populated from TCGDex Spanish data when
 * available; {@code null} otherwise.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "An attack printed on a Pokémon card")
public class AttackResponseDto {

    @Schema(description = "Attack name (English)", example = "Solar Beam")
    private String name;

    @Schema(description = "Energy cost as a list of energy type names",
            example = "[\"Grass\",\"Grass\",\"Colorless\"]")
    private List<String> cost;

    @Schema(description = "Damage expression as printed; may contain modifiers like '20+' or '10×'",
            example = "80", nullable = true)
    private String damage;

    @Schema(description = "Effect text printed on the card (English); empty when no extra effect",
            example = "This attack does 20 more damage if ...", nullable = true)
    private String text;

    @Schema(description = "Attack name in Spanish (TCGDex); null when unavailable", nullable = true)
    private String nameEs;

    @Schema(description = "Effect text in Spanish (TCGDex); null when unavailable", nullable = true)
    private String textEs;
}
