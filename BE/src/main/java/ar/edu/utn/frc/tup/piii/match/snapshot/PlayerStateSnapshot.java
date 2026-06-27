package ar.edu.utn.frc.tup.piii.match.snapshot;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Jackson-friendly projection of a player's board for a match snapshot. Every
 * zone is stored as an ordered list of card ids; {@code deckPileIds} preserves
 * the hidden draw order (head first) so reconstruction yields an identical deck.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerStateSnapshot {

    private CardInPlaySnapshot active;
    private List<CardInPlaySnapshot> bench;
    private List<String> handIds;
    private List<String> deckPileIds;
    private List<String> discardPileIds;
    private List<String> prizeCardIds;
    private boolean energyAttachedThisTurn;
    private boolean retreatedThisTurn;
    private boolean supporterPlayedThisTurn;
    private boolean stadiumPlayedThisTurn;
    private boolean setupConfirmed;
}
