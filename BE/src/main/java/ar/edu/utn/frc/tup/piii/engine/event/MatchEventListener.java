package ar.edu.utn.frc.tup.piii.engine.event;

/**
 * Observer of match events (RNF-04 / RF-06). The WebSocket broadcaster in the
 * transport layer is one such listener; the engine only knows this interface.
 */
@FunctionalInterface
public interface MatchEventListener {

    /**
     * Called when the engine publishes an event.
     *
     * @param event the event that occurred
     */
    void onMatchEvent(MatchEvent event);
}
