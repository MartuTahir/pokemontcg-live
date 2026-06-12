package ar.edu.utn.frc.tup.piii.dtos.decks;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Deck summary returned by {@code GET /api/v1/decks} (list endpoint).
 *
 * <p>Carries enough to render a row in a list (name, total cards, timestamps)
 * without paying the cost of fetching every card line. The detail endpoint
 * ({@link DeckDetailResponseDto}) returns the full composition.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Deck summary for listing endpoints")
public class DeckResponseDto {

    @Schema(description = "Deck identifier", example = "12")
    private Long id;

    @Schema(description = "Deck display name", example = "Venusaur stall")
    private String name;

    @Schema(description = "Total number of cards across all lines", example = "60")
    private int cardCount;

    @Schema(description = "When the deck was first created (ISO-8601)",
            example = "2026-05-30T10:15:00")
    private LocalDateTime createdAt;

    @Schema(description = "Last time the deck was updated (ISO-8601)",
            example = "2026-06-02T14:42:11")
    private LocalDateTime updatedAt;
}
