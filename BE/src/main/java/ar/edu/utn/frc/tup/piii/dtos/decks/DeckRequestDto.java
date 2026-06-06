package ar.edu.utn.frc.tup.piii.dtos.decks;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload for creating ({@code POST}) or fully replacing ({@code PUT}) a deck.
 *
 * <p>PUT semantics are <strong>full replace</strong>: the client always sends
 * the desired final state (name + complete list of lines). To "only change the
 * name", the client re-sends the same lines; to "only change cards", re-sends
 * the same name. There is no PATCH endpoint in #68.</p>
 *
 * <p>Bean Validation here is structural only. Semantic rules of RF-04 (size,
 * copy limits, basic-Pokémon presence, AS TÁCTICO limit) are enforced by the
 * {@code DeckValidator} after this shape check passes; if they fail, the
 * service returns 422 with the list of violations.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Create or fully replace a deck")
public class DeckRequestDto {

    @NotBlank(message = "name es obligatorio")
    @Size(max = 100, message = "name no puede exceder 100 caracteres")
    @Schema(description = "Deck display name", example = "Venusaur stall")
    private String name;

    @NotEmpty(message = "lines no puede estar vacío")
    @Valid
    @Schema(description = "Card lines that make up the deck")
    private List<DeckLineRequestDto> lines;
}
