package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * MAIN phase (RF-01b fase 2): the player performs optional actions in any order.
 * Those actions are individually validated by the
 * {@link ar.edu.utn.frc.tup.piii.engine.validation.RuleValidator} and executed
 * elsewhere; entering the phase has no automatic effect.
 */
final class MainState implements TurnState {

    static final MainState INSTANCE = new MainState();

    private MainState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.MAIN;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        // No automatic effect: MAIN-phase actions are driven by the player.
    }

    @Override
    public TurnState next() {
        return AttackState.INSTANCE;
    }
}
