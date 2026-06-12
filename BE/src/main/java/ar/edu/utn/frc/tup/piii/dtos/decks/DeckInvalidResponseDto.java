package ar.edu.utn.frc.tup.piii.dtos.decks;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 422 response when a {@code POST} / {@code PUT} deck request fails the
 * semantic validation of RF-04. Mirrors the {@code ErrorApi} envelope but adds
 * the full list of {@link DeckRuleViolationDto} so the deck-builder UI can
 * surface every problem at once (RNF-06).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "422 response with the list of broken deck-construction rules")
public class DeckInvalidResponseDto {

    @Schema(description = "ISO-8601 timestamp when the error was produced",
            example = "2026-06-05T18:30:00Z")
    private String timestamp;

    @Schema(description = "HTTP status code", example = "422")
    private Integer status;

    @Schema(description = "Short error label", example = "Unprocessable Entity")
    private String error;

    @Schema(description = "Human-readable summary",
            example = "El mazo no cumple las reglas de construcción.")
    private String message;

    @Schema(description = "Every rule the submitted deck broke")
    private List<DeckRuleViolationDto> violations;
}
