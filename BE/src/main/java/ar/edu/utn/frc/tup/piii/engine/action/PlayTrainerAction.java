package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Play a Trainer card from hand (RF-01b, MAIN phase). The per-turn limit
 * depends on the trainer subtype: Object family unlimited, Supporter 1/turn,
 * Stadium 1/turn. The validator reads the subtype from {@code trainerCard.type}.
 *
 * @param actor        the player playing the Trainer
 * @param trainerCard  the Trainer card from hand
 */
public record PlayTrainerAction(Player actor, Card trainerCard) implements PlayerAction {
    @Override public Type type() { return Type.PLAY_TRAINER; }
}
