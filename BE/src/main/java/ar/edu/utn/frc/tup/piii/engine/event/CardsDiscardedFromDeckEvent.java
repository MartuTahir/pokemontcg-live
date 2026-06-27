package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/** Attack effect discarded cards from the top of a deck. */
public record CardsDiscardedFromDeckEvent(Player player, int count) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.CARDS_DISCARDED_FROM_DECK;
    }
}
