package ar.edu.utn.frc.tup.piii.dtos.cards;

import ar.edu.utn.frc.tup.piii.entities.CardType;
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
public class CardResponseDto {

    private String id;
    private String name;
    private CardType type;
    private String pokemonType;
    private Integer hp;
    private String weaknessType;
    private String resistanceType;
    private Integer retreatCost;
    private String imageUrl;
    private String setCode;
    private String cardNumber;
}
