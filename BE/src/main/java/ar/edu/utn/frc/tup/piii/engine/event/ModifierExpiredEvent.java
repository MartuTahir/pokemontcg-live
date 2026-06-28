package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/** Temporary modifier expired at end of its owner's turn. */
public record ModifierExpiredEvent(
        Player player,
        Card targetCard,
        String modifierType) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.MODIFIER_EXPIRED;
    }
}
