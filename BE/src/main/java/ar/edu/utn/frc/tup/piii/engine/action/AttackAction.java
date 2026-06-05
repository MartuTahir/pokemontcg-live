package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * The Active Pokémon attacks with one of its printed attacks (RF-01b, ATTACK
 * phase). Energy-cost validation for the specific attack is part of the damage
 * pipeline (#60 {@code AttackHandler}); the {@code RuleValidator} only checks
 * phase/timing and the special-condition block (DORMIDO / PARALIZADO).
 *
 * @param actor   the attacking player
 * @param attack  the printed attack being declared
 */
public record AttackAction(Player actor, Attack attack) implements PlayerAction {
    @Override public Type type() { return Type.ATTACK; }
}
