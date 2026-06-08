package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * A Pokémon was Knocked Out (RF-01d). The transport-facing counterpart of the
 * engine's internal {@code knockout.KnockoutEvent}: the facade (#103) translates
 * each resolved KO into this immutable event for the RF-06 listeners.
 *
 * @param owner                the player who owned the Knocked Out Pokémon
 * @param pokemon              the card definition of the Knocked Out Pokémon
 * @param fromActive           {@code true} if it was the Active spot, else Bench
 * @param awaitingReplacement  {@code true} when the owner must still choose a new
 *                             Active before play continues (Active KO'd with a
 *                             Bench to promote from); {@code false} otherwise
 */
public record KnockedOutEvent(Player owner, Card pokemon, boolean fromActive, boolean awaitingReplacement)
        implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.KNOCKOUT;
    }
}
