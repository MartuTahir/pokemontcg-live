package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Lobby projection of a {@code WAITING} match: enough for a player to decide
 * whether to join (who created it, with which deck, and when). The opponent
 * slot is still empty, so only the creator is described.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpenMatchResponseDto {

    private Long matchId;
    private String creatorUsername;
    private Long deckId;
    private String deckName;
    private LocalDateTime createdAt;
}
