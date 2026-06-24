package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Setup finished (RF-01a, #303): both players have an Active Pokémon, a Bench,
 * 6 prizes and a post-mulligan hand; the match is now ACTIVE on turn 1 (DRAW),
 * with {@code startingPlayer} to move.
 */
public record MatchSetupCompletedEvent(Player startingPlayer) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.MATCH_SETUP_COMPLETED;
    }
}
