package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Public engine event emitted when an attack effect draws one or more cards
 * from the attacker's own deck into their hand (#461).
 *
 * @param attacker   owner of the deck the cards were drawn from
 * @param cardsDrawn how many cards were actually drawn (may be fewer than
 *                   requested when the deck runs out mid-draw)
 */
public record CardDrawnEvent(Player attacker, int cardsDrawn) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.CARD_DRAWN;
    }
}
