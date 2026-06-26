package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * A player drew optional bonus cards after their opponent declared one or more
 * mulligans during setup.
 */
public record MulliganBonusDrawnEvent(Player player, int cardsDrawn) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.MULLIGAN_BONUS_DRAWN;
    }
}
