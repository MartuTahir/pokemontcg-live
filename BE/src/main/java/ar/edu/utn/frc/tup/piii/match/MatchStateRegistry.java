package ar.edu.utn.frc.tup.piii.match;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * In-memory registry of live {@code GameState}s, keyed by match id — the "RAM"
 * copy that lets a running match be read without rehydrating from the database
 * on every request.
 *
 * <p>It is intentionally volatile: a server restart loses it, which is exactly
 * what the reconstruction path (#126) recovers from by replaying the last
 * persisted snapshot. {@link #evict(Long)} models that loss explicitly (and is
 * used when a match ends to free memory).</p>
 */
@Component
public class MatchStateRegistry {

    private final Map<Long, GameState> live = new ConcurrentHashMap<>();

    public void put(Long matchId, GameState state) {
        live.put(matchId, state);
    }

    public Optional<GameState> find(Long matchId) {
        return Optional.ofNullable(live.get(matchId));
    }

    public void evict(Long matchId) {
        live.remove(matchId);
    }
}
