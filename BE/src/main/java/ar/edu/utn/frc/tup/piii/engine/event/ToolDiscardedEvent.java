package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/** Attack effect discarded a Tool attached to a Pokémon. */
public record ToolDiscardedEvent(
        Player player,
        Card targetCard,
        String toolName) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.TOOL_DISCARDED;
    }
}
