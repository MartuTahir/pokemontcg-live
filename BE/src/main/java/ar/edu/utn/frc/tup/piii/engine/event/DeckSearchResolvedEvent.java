package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/** Deck-search pause resolved by choosing cards from the deck. */
public record DeckSearchResolvedEvent(
        Player player,
        String attackName,
        List<String> pickedCardNames,
        String destination) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.DECK_SEARCH_RESOLVED;
    }
}
