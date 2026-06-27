package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/** Attack effect attached an energy card from a zone onto a Pokémon. */
public record EnergyAttachedByEffectEvent(
        Player player,
        Card targetCard,
        String energyType,
        String source,
        String destination) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.ENERGY_ATTACHED_BY_EFFECT;
    }
}
