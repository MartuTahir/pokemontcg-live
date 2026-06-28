package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/** Attack effect moved an already-attached energy between Pokémon. */
public record EnergyMovedEvent(
        Player player,
        Card fromCard,
        Card toCard,
        String energyType) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.ENERGY_MOVED;
    }
}
