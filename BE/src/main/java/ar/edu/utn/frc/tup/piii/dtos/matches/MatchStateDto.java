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

    /** Username of the requesting player (resolved by the service from the match roster). */
    private String yourUsername;

    /** Username of the opponent (resolved by the service from the match roster). */
    private String opponentUsername;

    /**
     * The requester's own player slot ({@code 1} or {@code 2}). Lets the client
     * tell whose turn it is ({@code currentTurn.player == youSlot}) without
     * tracking its slot across reloads — the slot is part of every state frame.
     * Always present once a snapshot exists; the perspective is resolved before
     * this DTO is built (a non-participant gets a 404, never a partial view).
     */
    private Integer youSlot;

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

    /**
     * Why the match ended — the {@link ar.edu.utn.frc.tup.piii.entities.match.MatchEndReason}
     * name ({@code "PRIZES"}, {@code "KNOCKOUT"}, {@code "DECK_OUT"} or
     * {@code "SURRENDER"}), or {@code null} while the match is still running. Lets
     * the client narrate the end of the match (MB-11) without a second request.
     */
    private String endReason;
}
