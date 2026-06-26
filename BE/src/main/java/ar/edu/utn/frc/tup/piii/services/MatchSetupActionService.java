package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.PlayerActionMessage;

/**
 * Handles the interactive steps of RF-01a match setup (#349):
 * CHOOSE_SIDE → CHOOSE_STARTER → PLACE_ACTIVE_SETUP / PLACE_BENCH_SETUP.
 *
 * <p>Called by {@link MatchActionService} when a setup action arrives while the
 * match is still in {@code MatchStatus.SETUP}. Never touches the game engine —
 * setup actions are pre-engine and do not go through {@code GameEngine.play()}.</p>
 */
public interface MatchSetupActionService {

    /**
     * Processes a setup action from {@code userId} on {@code matchId}.
     *
     * @param matchId the match in SETUP state
     * @param userId  the authenticated player
     * @param message one of the setup variants of {@link PlayerActionMessage}
     * @return {@link ActionExecutionResult.Accepted} or {@link ActionExecutionResult.Rejected}
     */
    ActionExecutionResult handle(Long matchId, Long userId, PlayerActionMessage message);

    /**
     * Invoked by {@link MatchSetupService} when the coin-flip question times out
     * (player did not respond within 15 s). Auto-resolves the flip and advances
     * to {@code CHOOSE_STARTER_PENDING}.
     */
    void handleCoinFlipTimeout(Long matchId);
}
