package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Asks the coin-flip {@code winner} whether they or their opponent takes the
 * first turn (RF-01a step 1, #349). The client has 15 s to respond with a
 * {@code CHOOSE_STARTER} action.
 */
public record ChooseStarterQuestionEvent(Player winner) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.CHOOSE_STARTER_QUESTION;
    }
}
