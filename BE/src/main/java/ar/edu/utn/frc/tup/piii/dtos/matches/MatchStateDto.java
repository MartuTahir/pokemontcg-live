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

    /**
     * Current sub-phase of the interactive setup (RF-01a, #349):
     * {@code "COIN_FLIP_PENDING"}, {@code "CHOOSE_STARTER_PENDING"} or
     * {@code "PLACEMENT_PENDING"}. {@code null} when the match is not in SETUP.
     */
    private String setupPhase;

    /**
     * Slot number of the player who must choose heads or tails during
     * {@code COIN_FLIP_PENDING}. {@code null} otherwise.
     */
    private Integer coinFlipChooserSlot;

    /**
     * Slot number of the coin-flip winner who decides who starts during
     * {@code CHOOSE_STARTER_PENDING}. {@code null} otherwise.
     */
    private Integer coinFlipWinnerSlot;

    /**
     * {@code true} when the requesting player has already sent {@code CONFIRM_PLACEMENT}
     * during {@code PLACEMENT_PENDING} but the match has not activated yet (waiting for
     * the other player to confirm). {@code false} in every other state.
     */
    private boolean yourSetupConfirmed;

    /** Maximum optional mulligan bonus cards the requesting player may draw now. */
    private Integer mulliganBonusAvailable;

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
     * #464 Cat. B — deck search spec for the current player while the engine is
     * paused at {@code AWAIT_DECK_SEARCH}. {@code null} for the opponent and
     * whenever the phase is not {@code AWAIT_DECK_SEARCH}. The FE renders the
     * deck-picker and dispatches a {@code DECK_SEARCH_RESULT} action.
     */
    private PendingDeckSearchDto pendingDeckSearch;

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
