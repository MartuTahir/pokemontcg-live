package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Public engine event emitted when an attack effect transfers damage counters
 * between two Pokémon on the opponent's side (#464, Gengar-EX "Dark Corridor").
 * Reported once with the actual count moved — which can be less than the
 * configured intent when the source had fewer counters available.
 *
 * @param attacker who performed the attack
 * @param fromCard the source Pokémon definition, for narration
 * @param toCard the destination Pokémon definition, for narration
 * @param count damage counters actually moved (≥ 1; the engine omits the event
 *              when nothing was moved)
 */
public record DamageCountersMovedEvent(
        Player attacker, Card fromCard, Card toCard, int count) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.DAMAGE_COUNTERS_MOVED;
    }
}
