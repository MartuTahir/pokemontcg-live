package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/** Temporary modifier installed on a Pokémon. */
public record ModifierInstalledEvent(
        Player player,
        Card targetCard,
        String modifierType,
        Integer turnsRemaining,
        Integer amount,
        String attackName) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.MODIFIER_INSTALLED;
    }
}
