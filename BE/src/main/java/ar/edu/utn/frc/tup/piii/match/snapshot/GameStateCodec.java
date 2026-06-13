package ar.edu.utn.frc.tup.piii.match.snapshot;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Serializes a {@code GameState} to the opaque JSON stored in
 * {@code MatchSnapshotEntity.payload} and reconstructs it on read (#126).
 *
 * <p>Round-trip property (DoD of the phase): {@code deserialize(serialize(s))}
 * yields a state equal to {@code s} — same zones, same hidden deck order, same
 * board — so a match survives a server restart. JSON concerns live here; the
 * {@code GameState <-> snapshot} mapping (with card rehydration) is delegated to
 * {@link GameStateSnapshotMapper}.</p>
 */
@Component
@RequiredArgsConstructor
public class GameStateCodec {

    private final ObjectMapper objectMapper;
    private final GameStateSnapshotMapper snapshotMapper;

    public String serialize(GameState state) {
        try {
            return objectMapper.writeValueAsString(snapshotMapper.toSnapshot(state));
        } catch (JsonProcessingException ex) {
            throw new MatchStateCodecException(
                    "No se pudo serializar el estado de la partida.", ex);
        }
    }

    public GameState deserialize(String payload) {
        try {
            GameStateSnapshot snapshot = objectMapper.readValue(payload, GameStateSnapshot.class);
            return snapshotMapper.toGameState(snapshot);
        } catch (JsonProcessingException ex) {
            throw new MatchStateCodecException(
                    "No se pudo reconstruir el estado de la partida desde el snapshot.", ex);
        }
    }
}
