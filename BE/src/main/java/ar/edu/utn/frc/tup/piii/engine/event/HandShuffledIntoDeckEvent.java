package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/** Attack effect shuffled hand cards into the deck and drew cards. */
public record HandShuffledIntoDeckEvent(Player player, int cardsAffected) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.HAND_SHUFFLED_INTO_DECK;
    }
}
