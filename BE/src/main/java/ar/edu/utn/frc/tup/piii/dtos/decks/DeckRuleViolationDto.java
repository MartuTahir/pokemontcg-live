package ar.edu.utn.frc.tup.piii.dtos.decks;

import ar.edu.utn.frc.tup.piii.decks.validation.DeckRule;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One deck-construction rule that the submitted deck broke, paired with the
 * actionable message produced by the {@code DeckValidator}.
 *
 * <p>This is the transport mirror of {@code DeckRuleViolation}: the latter
 * lives in the validator (engine domain), this one is the public API contract
 * sent to clients. Keeping them separate lets the validator evolve without
 * forcing a Swagger break.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "A single deck-construction rule the submitted deck broke")
public class DeckRuleViolationDto {

    @Schema(description = "Machine-readable rule code", example = "SIZE_60")
    private DeckRule rule;

    @Schema(description = "User-facing actionable message (RNF-06)",
            example = "El mazo debe tener exactamente 60 cartas (tiene 58).")
    private String message;
}
