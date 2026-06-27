package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/** Coin-flip result used by an attack effect. */
public record CoinFlipForEffectEvent(
        Player player,
        String attackName,
        List<String> flipResults,
        Integer tally) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.COIN_FLIP_FOR_EFFECT;
    }
}
