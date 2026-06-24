package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/**
 * A player declared a mulligan during setup (RF-01a, #303): their opening hand
 * had no Basic Pokémon, so it is revealed, shuffled back and redrawn.
 *
 * <p>{@code revealedHand} carries the card ids that were shown to the opponent;
 * the perspective filter (#219) decides who actually sees them.</p>
 */
public record MulliganDeclaredEvent(Player player, List<String> revealedHand)
        implements MatchEvent {

    public MulliganDeclaredEvent {
        revealedHand = revealedHand == null ? List.of() : List.copyOf(revealedHand);
    }

    @Override
    public MatchEventType type() {
        return MatchEventType.MULLIGAN_DECLARED;
    }
}
