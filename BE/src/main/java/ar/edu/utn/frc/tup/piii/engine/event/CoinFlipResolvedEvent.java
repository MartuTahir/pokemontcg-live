package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * The setup coin flip resolved (RF-01a, #303): {@code startingPlayer} takes the
 * first turn. {@code flipResult} is {@code "HEADS"} or {@code "TAILS"} (#509).
 */
public record CoinFlipResolvedEvent(Player startingPlayer, String flipResult) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.COIN_FLIP_RESOLVED;
    }
}
