package ar.edu.utn.frc.tup.piii.dtos.cards;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Response payload of {@code POST /api/v1/admin/cards/import}.
 *
 * <p>{@code imported} counts cards inserted for the first time. {@code skipped}
 * counts cards that already existed (their row was updated in place, but no
 * new row was added). The pair is the answer to "did the second run
 * duplicate?" from the issue #15 DoD.</p>
 */
@Schema(description = "Result of an import run against pokemontcg.io")
public record ImportCardsResponseDto(
        @Schema(description = "Cards inserted for the first time", example = "146")
        int imported,
        @Schema(description = "Cards already present in the cache (no new row)", example = "0")
        int skipped,
        @Schema(description = "Wall-clock duration of the import in milliseconds",
                example = "1820")
        long durationMs) {
}
