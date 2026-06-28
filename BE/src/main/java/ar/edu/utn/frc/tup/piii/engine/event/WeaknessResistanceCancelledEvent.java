package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/** Weakness / resistance cancellation applied to the defender. */
public record WeaknessResistanceCancelledEvent(
        Player player,
        String attackName,
        Card defenderCard,
        boolean weaknessCancelled,
        boolean resistanceCancelled,
        boolean allDefenderEffectsCancelled) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.WEAKNESS_RESISTANCE_CANCELLED;
    }
}
