package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * AWAIT_PRIZE_SELECTION phase (RF-01f, #409): a pause inserted into the turn
 * flow after a KO so the attacker can choose which face-down Prize card to claim.
 * The phase has no automatic effect — it only blocks every action except
 * {@code TakePrizeAction}s from the {@code currentPlayer} until
 * {@code GameState.pendingPrizeSelections} drains. The previous flow resumes
 * (chaining into {@link AwaitReplacementState} when there are pending promotions,
 * or to {@code endTurn} otherwise) once the attacker has claimed every owed
 * prize.
 *
 * <p>There is no forward {@code advancePhase} transition out of
 * AWAIT_PRIZE_SELECTION: the engine resumes from the {@code TakePrizeAction}
 * handler.</p>
 */
final class AwaitPrizeSelectionState implements TurnState {

    static final AwaitPrizeSelectionState INSTANCE = new AwaitPrizeSelectionState();

    private AwaitPrizeSelectionState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.AWAIT_PRIZE_SELECTION;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        // No automatic effect: the phase only gates non-TAKE_PRIZE actions
        // until pendingPrizeSelections drains.
    }

    @Override
    public TurnState next() {
        throw new IllegalStateException(
                "AWAIT_PRIZE_SELECTION resumes via TakePrizeAction; it has no advancePhase transition");
    }
}
