package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Use a Pokémon ability declared on a card in play (RF-01b, MAIN phase).
 *
 * <p>Issue #59 only binds this action to the MAIN phase; the per-ability rules
 * (cost, restrictions, effects) belong to a future ability registry and are
 * intentionally out of scope here.</p>
 *
 * @param actor      the player invoking the ability
 * @param source     position of the Pokémon whose ability is being used
 * @param abilityId  identifier of the ability on that Pokémon
 */
public record UseAbilityAction(Player actor, BoardPosition source, String abilityId) implements PlayerAction {
    @Override public Type type() { return Type.USE_ABILITY; }
}
