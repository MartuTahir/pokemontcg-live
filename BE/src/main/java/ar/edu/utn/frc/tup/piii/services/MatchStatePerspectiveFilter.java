package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;

/**
 * Produces the {@link MatchStateDto} a given viewer is allowed to see (#219).
 *
 * <p>The WebSocket broadcaster (#218) asks this seam for the DTO of each
 * recipient before pushing it to {@code /user/queue/match/{id}/state}, so the
 * "never leak the opponent's hand / face-down prizes" rule lives behind one
 * interface. #218 ships a pass-through implementation (the #126 read path
 * already filters by perspective); #219 replaces/hardens it with an explicit
 * field whitelist and the regression test that guards new {@code MatchState}
 * fields.</p>
 */
public interface MatchStatePerspectiveFilter {

    /**
     * @param matchId      the match
     * @param viewerUserId the player the DTO is destined for
     * @return the state filtered to {@code viewerUserId}'s perspective
     */
    MatchStateDto stateFor(Long matchId, Long viewerUserId);
}
