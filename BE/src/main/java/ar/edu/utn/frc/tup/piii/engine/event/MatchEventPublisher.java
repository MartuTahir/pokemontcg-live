package ar.edu.utn.frc.tup.piii.engine.event;

/**
 * Subject of the Observer pattern (RNF-04): the engine publishes events here and
 * registered {@link MatchEventListener}s are notified (RF-06).
 */
public interface MatchEventPublisher {

    /**
     * Registers a listener to receive future events.
     *
     * @param listener the observer to add
     */
    void register(MatchEventListener listener);

    /**
     * Notifies all registered listeners of an event.
     *
     * @param event the event to broadcast
     */
    void publish(MatchEvent event);
}
