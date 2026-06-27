package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * AWAIT_FORCED_SWITCH phase (#464): a pause inserted after an attack with a
 * forced-switch effect (Whirlwind / Fling Away) resolves. The defending player
 * must swap their Active Pokémon with one of their Benched Pokémon before the
 * turn can end.
 *
 * <p>Like {@link AwaitReplacementState}, this phase has no automatic effect —
 * it only gates every action except the {@code PromoteAction} coming from
 * {@code GameState.pendingForcedSwitch}. The turn flow resumes once
 * {@code DefaultGameEngine.resolveForcedSwitch} clears the field.</p>
 */
final class AwaitForcedSwitchState implements TurnState {

    static final AwaitForcedSwitchState INSTANCE = new AwaitForcedSwitchState();

    private AwaitForcedSwitchState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.AWAIT_FORCED_SWITCH;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        // No automatic effect: gates all actions until the defender sends in a PromoteAction.
    }

    @Override
    public TurnState next() {
        throw new IllegalStateException(
                "AWAIT_FORCED_SWITCH resumes via PromoteAction; it has no advancePhase transition");
    }
}
