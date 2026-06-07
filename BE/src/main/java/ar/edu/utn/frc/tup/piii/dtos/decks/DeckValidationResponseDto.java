package ar.edu.utn.frc.tup.piii.dtos.decks;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 200 response for {@code POST /api/v1/decks/{id}/validate} (#69).
 *
 * <p>Dry-run result of running the RF-04 {@code DeckValidator} against a
 * persisted deck. Unlike create/update — which respond 422 with
 * {@link DeckInvalidResponseDto} — validate always returns 200 carrying the
 * outcome, so the deck-builder UI can show every broken rule without treating
 * the response as an error.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Result of re-running the RF-04 validator on a persisted deck")
public class DeckValidationResponseDto {

    @Schema(description = "True when the deck breaks no RF-04 rule", example = "true")
    private boolean valid;

    @Schema(description = "Every rule the deck currently breaks (empty when valid)")
    private List<DeckRuleViolationDto> violations;
}
