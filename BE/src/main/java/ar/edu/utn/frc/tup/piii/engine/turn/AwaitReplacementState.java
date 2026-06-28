package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * AWAIT_REPLACEMENT phase (RF-01d, #407): a pause inserted into the turn flow
 * after a KO leaves an Active slot empty with a Bench still standing. The phase
 * has no automatic effect — it only blocks every action except {@code
 * PromoteAction}s coming from the players in {@code GameState.pendingPromotions}.
 * The previous flow (attack or between-turns) resumes once that set drains.
 *
 * <p>There is no forward {@code advancePhase} transition out of AWAIT_REPLACEMENT:
 * the engine resumes by calling {@code endTurnAndStartNext} from the
 * {@code PromoteAction} handler.</p>
 */
final class AwaitReplacementState implements TurnState {

    static final AwaitReplacementState INSTANCE = new AwaitReplacementState();

    private AwaitReplacementState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.AWAIT_REPLACEMENT;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        // No automatic effect: the phase only gates non-PROMOTE actions until
        // pendingPromotions drains.
    }

    @Override
    public TurnState next() {
        throw new IllegalStateException(
                "AWAIT_REPLACEMENT resumes via PromoteAction; it has no advancePhase transition");
    }
}
