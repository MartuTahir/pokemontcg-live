package ar.edu.utn.frc.tup.piii.services;

/**
 * Output port (#218): pushes the freshly-applied board state of a match to its
 * players. Called once by the action orchestrator after the engine has fully
 * applied an action, so each player gets a single, consistent state per action
 * (vs. one per engine event).
 *
 * <p>The transport adapter lives in the {@code ws} layer
 * ({@code StompMatchStateNotifier}); the service depends only on this
 * abstraction, keeping the orchestration free of WebSocket details. The state
 * sent to each player is perspective-filtered via
 * {@link MatchStatePerspectiveFilter}.</p>
 */
public interface MatchStateNotifier {

    /**
     * Broadcasts the current state of {@code matchId} to each of its players, on
     * their own {@code /user/queue/match/{id}/state}. Best-effort: a transport
     * failure must not fail the action that has already been applied.
     *
     * @param matchId the match whose state changed
     */
    void broadcastState(Long matchId);
}
