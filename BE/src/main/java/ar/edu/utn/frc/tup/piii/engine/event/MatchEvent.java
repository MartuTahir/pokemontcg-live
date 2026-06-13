package ar.edu.utn.frc.tup.piii.engine.event;

/**
 * A discrete event produced by the engine (Observer pattern, RNF-04 / RF-06).
 *
 * <p>Concrete events carrying their payload (which Pokémon was Knocked Out,
 * which condition was applied, ...) are modelled as implementations in the
 * engine implementation issues. The transport layer subscribes a listener that
 * pushes these over WebSocket; the engine stays unaware of the transport.</p>
 */
@FunctionalInterface
public interface MatchEvent {

    /**
     * @return the category of this event
     */
    MatchEventType type();
}
