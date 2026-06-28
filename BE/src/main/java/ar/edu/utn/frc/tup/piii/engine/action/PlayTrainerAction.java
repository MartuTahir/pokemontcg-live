package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/**
 * Play a Trainer card from hand (RF-01b, MAIN phase).
 *
 * {@code deckTargetCardIds} carries the ids of cards the player chose from
 * their own deck when the effect targets the deck (#445: Great Ball, Professor's Letter).
 */
public record PlayTrainerAction(Player actor, Card trainerCard, List<TargetRef> targets,
                                String discardTargetCardId, List<String> deckTargetCardIds)
        implements PlayerAction {

    public PlayTrainerAction {
        targets = targets == null ? List.of() : List.copyOf(targets);
        deckTargetCardIds = deckTargetCardIds == null ? List.of() : List.copyOf(deckTargetCardIds);
    }

    /** Convenience for callers that target a board slot (no discard/deck target). */
    public PlayTrainerAction(Player actor, Card trainerCard, List<TargetRef> targets) {
        this(actor, trainerCard, targets, null, List.of());
    }

    /** Convenience for callers with a discard target (Max Revive). */
    public PlayTrainerAction(Player actor, Card trainerCard, List<TargetRef> targets,
                             String discardTargetCardId) {
        this(actor, trainerCard, targets, discardTargetCardId, List.of());
    }

    /** Convenience for Trainers that require no selection. */
    public PlayTrainerAction(Player actor, Card trainerCard) {
        this(actor, trainerCard, List.of(), null, List.of());
    }

    @Override public Type type() { return Type.PLAY_TRAINER; }
}
