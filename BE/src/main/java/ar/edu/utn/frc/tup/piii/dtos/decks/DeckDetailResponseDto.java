package ar.edu.utn.frc.tup.piii.dtos.decks;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Full deck payload returned by {@code GET /api/v1/decks/{id}}, including
 * every card line with its full {@link DeckLineResponseDto} (which carries the
 * full Card payload). Built so the FE can render the deck-builder view from a
 * single request, without per-line round-trips to the cards endpoint.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Deck detail with the full composition")
public class DeckDetailResponseDto {

    @Schema(description = "Deck identifier", example = "12")
    private Long id;

    @Schema(description = "Deck display name", example = "Venusaur stall")
    private String name;

    @Schema(description = "Every card line in the deck")
    private List<DeckLineResponseDto> lines;

    @Schema(description = "When the deck was first created (ISO-8601)",
            example = "2026-05-30T10:15:00")
    private LocalDateTime createdAt;

    @Schema(description = "Last time the deck was updated (ISO-8601)",
            example = "2026-06-02T14:42:11")
    private LocalDateTime updatedAt;
}
