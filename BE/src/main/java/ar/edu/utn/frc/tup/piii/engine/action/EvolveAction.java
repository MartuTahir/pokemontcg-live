package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Evolve a Pokémon already in play by playing an evolution card (RF-01b, MAIN
 * phase). Restricted: not the same turn the target entered play, and not the
 * player's very first turn.
 *
 * @param actor         the player playing the evolution
 * @param evolutionCard the Fase 1 / Fase 2 / EX card from hand
 * @param target        position of the Pokémon being evolved (Active or Bench)
 */
public record EvolveAction(Player actor, Card evolutionCard, BoardPosition target) implements PlayerAction {
    @Override public Type type() { return Type.EVOLVE; }
}
