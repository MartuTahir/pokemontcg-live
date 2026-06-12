package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * ATTACK phase (RF-01b fase 3): the Active Pokémon may attack. Attacking ends
 * the turn automatically, so there is no forward {@code advancePhase} transition
 * out of ATTACK — the turn leaves this phase through {@code endTurn} into
 * BETWEEN_TURNS. Entering the phase has no automatic effect.
 */
final class AttackState implements TurnState {

    static final AttackState INSTANCE = new AttackState();

    private AttackState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.ATTACK;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        // No automatic effect: the attack itself is a player action.
    }

    @Override
    public TurnState next() {
        throw new IllegalStateException(
                "ATTACK ends the turn automatically; call endTurn, not advancePhase");
    }
}
