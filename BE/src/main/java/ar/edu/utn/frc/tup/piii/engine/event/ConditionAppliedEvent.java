package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;

/**
 * Public engine event emitted when an attack applies a new Special Condition to
 * a player's Active Pokemon (RF-01e).
 *
 * @param target    owner of the Pokemon that received the condition
 * @param condition condition that became newly present
 */
public record ConditionAppliedEvent(Player target, StatusCondition condition) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.CONDITION_APPLIED;
    }
}
