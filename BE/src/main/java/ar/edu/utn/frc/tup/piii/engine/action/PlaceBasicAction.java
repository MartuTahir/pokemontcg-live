package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Place a Basic Pokémon from hand onto the Bench (RF-01b, MAIN phase).
 *
 * @param actor      the player placing the Pokémon
 * @param card       the Basic Pokémon card being placed (must be {@code POKEMON_BASICO})
 * @param benchIndex 0-based index of the target bench slot (0–4)
 */
public record PlaceBasicAction(Player actor, Card card, int benchIndex) implements PlayerAction {
    @Override public Type type() { return Type.PLACE_BASIC; }
}
