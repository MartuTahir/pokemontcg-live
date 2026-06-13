package ar.edu.utn.frc.tup.piii.engine.event;

import java.util.ArrayList;
import java.util.List;

/**
 * In-memory {@link MatchEventPublisher} (Observer subject, RNF-04 / RF-06).
 *
 * <p>Extracted from {@code DefaultGameEngine} (#199) so the listener registry is
 * a single object shared by the engine and the components that emit events (e.g.
 * {@code DefaultAttackProcessor}). Keeping the Observer plumbing here lets the
 * facade and the attack flow stay decoupled from {@code damage}/{@code knockout}
 * event types, which is what brings the engine back under PMD's coupling and
 * import thresholds.</p>
 */
public class DefaultMatchEventPublisher implements MatchEventPublisher {

    private final List<MatchEventListener> listeners = new ArrayList<>();

    @Override
    public void register(MatchEventListener listener) {
        listeners.add(listener);
    }

    @Override
    public void publish(MatchEvent event) {
        for (MatchEventListener listener : listeners) {
            listener.onMatchEvent(event);
        }
    }
}
