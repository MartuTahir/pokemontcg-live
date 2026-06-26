package ar.edu.utn.frc.tup.piii.dtos.cards;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Card representation returned by {@code GET /api/v1/cards} and
 * {@code GET /api/v1/cards/{id}}.
 *
 * <p>Decoupled from {@code CardEntity} so the HTTP contract stays stable
 * even if the persistence model evolves.</p>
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

    @Schema(description = "Element of the card: a Pokémon's type or the element a basic Energy provides; "
            + "null for Trainers and special energies",
            example = "GRASS", nullable = true)
    private ElementType elementType;

    @Schema(description = "Hit points; null for non-Pokémon cards", example = "180", nullable = true)
    private Integer hp;

    @Schema(description = "Element the card is weak to; null when not applicable",
            example = "FIRE", nullable = true)
    private ElementType weaknessType;

    @Schema(description = "Element the card resists; null when not applicable", nullable = true)
    private ElementType resistanceType;

    @Schema(description = "Energy cost to retreat the Pokémon; null for non-Pokémon cards",
            example = "4", nullable = true)
    private Integer retreatCost;

    @Schema(description = "Card image URL (English, pokemontcg.io)", example = "https://images.pokemontcg.io/xy1/1.png")
    private String imageUrl;

    @Schema(description = "Card image URL in Spanish (TCGDex); null if unavailable",
            example = "https://assets.tcgdex.net/es/xy/xy1/1/high.webp", nullable = true)
    private String imageUrlEs;

    @Schema(description = "Set code this card belongs to", example = "xy1")
    private String setCode;

    @Schema(description = "Card number within the set", example = "1", nullable = true)
    private String cardNumber;

    @Schema(description = "Attacks printed on the card; empty for non-Pokémon cards")
    private List<AttackResponseDto> attacks;
}
