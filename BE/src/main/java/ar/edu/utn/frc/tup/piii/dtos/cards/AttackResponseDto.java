package ar.edu.utn.frc.tup.piii.dtos.cards;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * One attack on a Pokémon card as exposed by {@code GET /api/v1/cards}.
 *
 * <p>This is the public, FE-facing shape — deliberately decoupled from
 * {@link ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgAttackDto}
 * (the upstream pokemontcg.io model) so the HTTP contract stays stable if the
 * external API renames or reshapes its fields.</p>
 *
 * <p>{@code convertedEnergyCost} from the upstream payload is intentionally
 * dropped: it is just {@code cost.size()} and the FE can derive it. The
 * {@link JsonIgnoreProperties} annotation lets the service deserialize the
 * stored {@code attacks_json} blob (which still contains the field) without
 * blowing up.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "An attack printed on a Pokémon card")
public record AttackResponseDto(
        @Schema(description = "Attack name", example = "Solar Beam")
        String name,

        @Schema(description = "Energy cost as a list of energy type names",
                example = "[\"Grass\",\"Grass\",\"Colorless\"]")
        List<String> cost,

        @Schema(description = "Damage expression as printed; may contain modifiers like '20+' or '10×'",
                example = "80", nullable = true)
        String damage,

        @Schema(description = "Effect text printed on the card; empty when the attack has no extra effect",
                example = "This attack does 20 more damage if ...", nullable = true)
        String text) {
}
