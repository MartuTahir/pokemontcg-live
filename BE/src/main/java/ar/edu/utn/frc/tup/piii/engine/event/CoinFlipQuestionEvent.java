package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Asks {@code chooser} to pick HEADS or TAILS (RF-01a step 1, #349).
 * The client has 15 s to respond with a {@code CHOOSE_SIDE} action.
 */
public record CoinFlipQuestionEvent(Player chooser) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.COIN_FLIP_QUESTION;
    }
}
