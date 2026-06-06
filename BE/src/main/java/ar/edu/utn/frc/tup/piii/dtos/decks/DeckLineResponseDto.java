package ar.edu.utn.frc.tup.piii.dtos.decks;

import ar.edu.utn.frc.tup.piii.dtos.cards.CardResponseDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One line of a deck on a detail response: the full card payload (so the FE
 * can render the deck without an extra round-trip per card) plus how many
 * copies of it the deck holds.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Card line within a deck detail response")
public class DeckLineResponseDto {

    @Schema(description = "Full card payload")
    private CardResponseDto card;

    @Schema(description = "Number of copies of this card in the deck", example = "4")
    private int quantity;
}
