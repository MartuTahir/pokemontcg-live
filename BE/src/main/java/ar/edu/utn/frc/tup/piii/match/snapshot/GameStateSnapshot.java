package ar.edu.utn.frc.tup.piii.match.snapshot;

import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.SetupPhase;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Jackson-friendly projection of the engine's {@code GameState} — the JSON shape
 * persisted in {@code MatchSnapshotEntity.payload} and rehydrated on
 * reconstruction (#126).
 *
 * <p>The snapshot is the serialization boundary: it holds only primitives,
 * enums and card ids, so the engine's mutable {@code GameState} and immutable
 * {@code Card} Flyweight never need Jackson annotations.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameStateSnapshot {

    private MatchState matchState;
    private TurnPhase currentPhase;
    private Player currentPlayer;
    private Player startingPlayer;
    private int turnNumber;
    private Map<Player, PlayerStateSnapshot> players;
    private StadiumSnapshot sharedField;

    // RF-01a interactive setup fields (#349)
    private SetupPhase setupPhase;
    private Player coinFlipChooser;
    private Player coinFlipWinner;
    private Map<Player, Integer> setupMulligans;
    private Map<Player, Integer> setupMulliganBonusChoices;
}
