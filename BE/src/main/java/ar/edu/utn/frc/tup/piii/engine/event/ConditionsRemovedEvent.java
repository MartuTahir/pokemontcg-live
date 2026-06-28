package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/** Attack effect removed all special conditions from a Pokémon. */
public record ConditionsRemovedEvent(
        Player player,
        Card targetCard,
        List<String> removedConditions) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.CONDITIONS_REMOVED;
    }
}
