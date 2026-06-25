package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.PlayerActionMessage;

/**
 * Business orchestration of "play this action on this match" (#216): runs the
 * participant / status / payload / rule gates and dispatches to the engine.
 *
 * <p>The transport ({@code MatchWebSocketController}) translates a STOMP frame
 * into the call below and turns the {@link ActionExecutionResult} into an
 * {@code ActionRejectedMessage} when the result is a {@code Rejected}. The
 * service deliberately knows nothing about WebSocket — it could also be driven
 * by an HTTP POST or a future replay tool without changes here.</p>
 */
public interface MatchActionService {

    /**
     * Runs the action against the live state of the match. Never broadcasts
     * and never persists — the publisher (#218) and the persistence listener
     * (#221) hook off the engine's Observer instead.
     *
     * @param matchId the target match
     * @param userId  the authenticated user attempting the action
     * @param message the deserialised payload from the WS frame
     * @return {@link ActionExecutionResult.Accepted} when the engine applied
     *         it; {@link ActionExecutionResult.Rejected} with the matching
     *         {@code ErrorCode} on any of the documented rejection paths
     */
    ActionExecutionResult execute(Long matchId, Long userId, PlayerActionMessage message);
}
