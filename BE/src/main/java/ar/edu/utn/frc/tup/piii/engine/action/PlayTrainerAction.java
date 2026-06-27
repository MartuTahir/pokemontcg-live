package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/**
 * Play a Trainer card from hand (RF-01b, MAIN phase). The per-turn limit
 * depends on the trainer subtype: Object family unlimited, Supporter 1/turn,
 * Stadium 1/turn. The validator reads the subtype from {@code trainerCard.type}.
 *
 * <p>{@code targets} carries the board selections the card's effect asks the
 * player to declare (#101), e.g. the Pokémon a Super Potion heals. Empty for
 * Trainers with no choice. {@code discardTargetCardId} carries a card chosen
 * from the actor's own discard pile when the effect targets the discard
 * (#402: Max Revive). Target legality is the {@code RuleValidator}'s job (#59);
 * the effect receives them via {@code EffectContext}.</p>
 *
 * @param actor                the player playing the Trainer
 * @param trainerCard          the Trainer card from hand
 * @param targets              the declared board targets, in selection order; never null
 * @param discardTargetCardId  id of the chosen discard card, or {@code null}
 */
public record PlayTrainerAction(Player actor, Card trainerCard, List<TargetRef> targets,
                                String discardTargetCardId)
        implements PlayerAction {

    public PlayTrainerAction {
        targets = targets == null ? List.of() : List.copyOf(targets);
    }

    /** Convenience for callers that target a board slot (no discard target). */
    public PlayTrainerAction(Player actor, Card trainerCard, List<TargetRef> targets) {
        this(actor, trainerCard, targets, null);
    }

    /** Convenience for Trainers that require no selection. */
    public PlayTrainerAction(Player actor, Card trainerCard) {
        this(actor, trainerCard, List.of(), null);
    }

    @Override public Type type() { return Type.PLAY_TRAINER; }
}
