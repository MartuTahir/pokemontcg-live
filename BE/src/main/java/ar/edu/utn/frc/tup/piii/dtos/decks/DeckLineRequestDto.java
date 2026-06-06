package ar.edu.utn.frc.tup.piii.dtos.decks;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One line of a deck on a CREATE or UPDATE request: the card identifier and
 * how many copies of it the player wants in the deck.
 *
 * <p>Only structural checks live here (Bean Validation). The semantic rules of
 * RF-04 — total of 60, max 4 copies per name, at least one basic Pokémon —
 * belong to the {@code DeckValidator} and are run by the service after this
 * shape check passes.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Card line within a deck request payload")
public class DeckLineRequestDto {

    @NotBlank(message = "cardId es obligatorio")
    @Size(max = 20, message = "cardId no puede exceder 20 caracteres")
    @Schema(description = "pokemontcg.io card identifier", example = "xy1-1")
    private String cardId;

    @Min(value = 1, message = "quantity debe ser >= 1")
    @Schema(description = "Number of copies of this card in the deck (>= 1)", example = "4")
    private int quantity;
}
