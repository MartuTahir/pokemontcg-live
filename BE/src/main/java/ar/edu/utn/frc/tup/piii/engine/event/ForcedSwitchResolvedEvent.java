package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/** Forced switch resolved by promoting a chosen bench Pokémon. */
public record ForcedSwitchResolvedEvent(
        Player player,
        Player defendingPlayer,
        Card newActiveCard) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.FORCED_SWITCH_RESOLVED;
    }
}
