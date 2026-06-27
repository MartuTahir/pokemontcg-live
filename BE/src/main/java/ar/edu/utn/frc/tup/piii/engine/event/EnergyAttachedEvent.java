package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * An Energy card was attached manually from hand to a Pokemon in play (#529).
 *
 * @param actor  player who attached the Energy
 * @param energy attached Energy card
 * @param target Pokemon that received the Energy
 */
public record EnergyAttachedEvent(Player actor, Card energy, Card target) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.ENERGY_ATTACHED;
    }
}