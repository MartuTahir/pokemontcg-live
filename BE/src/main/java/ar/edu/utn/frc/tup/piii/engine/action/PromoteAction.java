package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Promote a Bench Pokémon to the Active slot after a Knock Out (RF-01d, #407).
 *
 * <p>Dispatched during {@link ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase#AWAIT_REPLACEMENT}
 * by a player listed in {@code GameState.pendingPromotions}. The actor is NOT
 * necessarily the turn-holder — a KO on the rival's Active during the attacker's
 * turn puts the rival in {@code pendingPromotions}, and the rival must promote
 * before the turn flow can continue. Once every owed promotion is satisfied,
 * the engine resumes the paused end-of-turn cycle.</p>
 *
 * @param actor       the player whose Active was Knocked Out and must promote
 * @param benchIndex  the index of the chosen Bench slot (must be a non-null slot)
 */
public record PromoteAction(Player actor, int benchIndex) implements PlayerAction {

    @Override public Type type() { return Type.PROMOTE; }
}
