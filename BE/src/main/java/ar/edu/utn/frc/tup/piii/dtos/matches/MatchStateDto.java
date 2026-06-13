package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The match state as seen by one player ({@code GET /matches/{id}}). Filtered to
 * the requester's perspective: {@code you} carries their full hand,
 * {@code opponent} only a hand count (RF-05). Shape mirrors the
 * {@code MatchStateDTO} in docs/api-contract.md.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchStateDto {

    private Long matchId;
    private String state;
    private CurrentTurnDto currentTurn;
    private PlayerViewDto you;
    private OpponentViewDto opponent;
    private CardInPlayDto sharedStadium;
    private List<LogEntryDto> log;

    /**
     * Winning slot when the match is FINISHED: {@code 1}, {@code 2}, the string
     * {@code "TIE"}, or {@code null} while the match is still running. Typed as
     * {@code Object} to honour the {@code 1 | 2 | "TIE" | null} contract.
     */
    private Object winner;
}
