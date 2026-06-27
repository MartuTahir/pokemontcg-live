package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Public engine event emitted when an attack effect heals a Pokemon owned by
 * the attacker (RF-01c step 7, Heal family of #460). One event per Pokemon
 * actually healed — Pokemon already at full HP do not produce an event.
 *
 * @param owner    owner of the healed Pokemon (always the attacker for the
 *                 Heal family today)
 * @param pokemon  the immutable definition of the healed Pokemon, for
 *                 narration purposes
 * @param hpHealed amount of HP restored (multiple of 10, RF-01c)
 */
public record HealedEvent(Player owner, Card pokemon, int hpHealed) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.HEALED;
    }
}
