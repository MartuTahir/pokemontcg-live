package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;

/**
 * Produces the {@link MatchStateDto} a given viewer is allowed to see (#219).
 *
 * <p>The WebSocket broadcaster (#218) and the state-read path (#126) obtain
 * each recipient's view through this seam, so the perspective contract lives in
 * one place. The contract (RF-05): the viewer sees their own hand in full;
 * the opponent's hand, deck and face-down prizes are exposed <strong>only as
 * counts</strong>; active, bench, discard and the shared Stadium are public for
 * both sides; the action log is public.</p>
 *
 * <p>The filtering is enforced by {@code MatchStateDtoMapper} together with the
 * shape of {@link ar.edu.utn.frc.tup.piii.dtos.matches.OpponentViewDto} (which
 * has no field able to carry the opponent's private cards), and is guarded by
 * {@code MatchStatePerspectiveWhitelistTest} (#219), which fails if a new engine
 * state field is added without being classified public vs private.</p>
 */
public interface MatchStatePerspectiveFilter {

    /**
     * @param matchId      the match
     * @param viewerUserId the player the DTO is destined for
     * @return the state filtered to {@code viewerUserId}'s perspective
     */
    MatchStateDto stateFor(Long matchId, Long viewerUserId);
}
