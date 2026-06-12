package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * End the active player's turn (RF-01b). Has no payload beyond the actor: the
 * {@code TurnManager} (future issue) handles the transition to the next phase
 * and player; the validator only enforces that the actor is the current player.
 */
public record EndTurnAction(Player actor) implements PlayerAction {
    @Override public Type type() { return Type.END_TURN; }
}
