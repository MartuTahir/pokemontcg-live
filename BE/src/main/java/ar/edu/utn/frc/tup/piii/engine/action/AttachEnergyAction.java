package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Attach an Energy card from hand to a Pokémon in play (RF-01b, MAIN phase,
 * max 1 per turn — Basic and Special Energy share the same limit).
 *
 * @param actor      the player attaching the Energy
 * @param energyCard the Energy card from hand (must be {@code ENERGIA_BASICA}
 *                   or {@code ENERGIA_ESPECIAL})
 * @param target     position of the Pokémon receiving the Energy
 */
public record AttachEnergyAction(Player actor, Card energyCard, BoardPosition target) implements PlayerAction {
    @Override public Type type() { return Type.ATTACH_ENERGY; }
}
