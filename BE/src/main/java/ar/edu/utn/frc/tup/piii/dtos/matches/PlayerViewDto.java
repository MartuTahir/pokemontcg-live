package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The requesting player's own view of their board — the only view where the
 * full {@code hand} content is revealed (the opponent sees just a count, see
 * {@link OpponentViewDto}). The deck content stays hidden (count only).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerViewDto {

    private CardInPlayDto active;
    private List<CardInPlayDto> bench;
    private List<CardDto> hand;
    private int deckCount;
    private List<CardDto> discardPile;
    private PrizesDto prizes;
    private boolean needsActiveReplacement;
}
