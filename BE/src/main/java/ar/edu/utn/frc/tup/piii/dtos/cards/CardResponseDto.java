package ar.edu.utn.frc.tup.piii.dtos.cards;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Card representation returned by {@code GET /api/v1/cards} and
 * {@code GET /api/v1/cards/{id}}.
 *
 * <p>Decoupled from {@code CardEntity} so the HTTP contract stays stable
 * even if the persistence model evolves. The {@code attacks} payload is
 * intentionally omitted for now and will be added in a follow-up once the
 * importer (#15) defines its shape on real data.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "A Pokémon TCG card from the local cache")
public class CardResponseDto {

    @Schema(description = "pokemontcg.io card identifier", example = "xy1-1")
    private String id;

    @Schema(description = "Card name", example = "Venusaur-EX")
    private String name;

    @Schema(description = "Canonical card category derived from the API supertype/subtypes")
    private CardType type;

    @Schema(description = "Energy type of the Pokémon (Fire, Water, Grass, ...); null for non-Pokémon cards",
            example = "Grass", nullable = true)
    private String pokemonType;

    @Schema(description = "Hit points; null for non-Pokémon cards", example = "180", nullable = true)
    private Integer hp;

    @Schema(description = "Energy type the card is weak to; null when not applicable",
            example = "Fire", nullable = true)
    private String weaknessType;

    @Schema(description = "Energy type the card resists; null when not applicable", nullable = true)
    private String resistanceType;

    @Schema(description = "Energy cost to retreat the Pokémon; null for non-Pokémon cards",
            example = "4", nullable = true)
    private Integer retreatCost;

    @Schema(description = "Card image URL", example = "https://images.pokemontcg.io/xy1/1.png")
    private String imageUrl;

    @Schema(description = "Set code this card belongs to", example = "xy1")
    private String setCode;

    @Schema(description = "Card number within the set", example = "1", nullable = true)
    private String cardNumber;
}
