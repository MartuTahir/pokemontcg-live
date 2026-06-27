package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Public engine event emitted when an attack effect moves an energy card from a
 * Pokémon's attached energies to the owner's discard pile (#462, RF-01c step 7).
 *
 * @param owner      player whose Pokémon lost the energy
 * @param energyCard the energy card sent to the discard pile
 */
public record EnergyDiscardedEvent(Player owner, Card energyCard) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.ENERGY_DISCARDED;
    }
}
