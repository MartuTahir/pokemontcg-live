package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Public event emitted after an activated Pokemon ability resolves.
 */
public record AbilityUsedEvent(Player actor, String sourceCardName, String abilityName) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.ABILITY_USED;
    }
}