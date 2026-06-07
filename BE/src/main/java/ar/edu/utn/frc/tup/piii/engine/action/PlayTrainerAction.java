package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/**
 * Play a Trainer card from hand (RF-01b, MAIN phase). The per-turn limit
 * depends on the trainer subtype: Object family unlimited, Supporter 1/turn,
 * Stadium 1/turn. The validator reads the subtype from {@code trainerCard.type}.
 *
 * <p>{@code targets} carries the selections the card's effect asks the player
 * to declare (#101), e.g. the Pokémon a Super Potion heals. Empty for Trainers
 * with no choice. Target legality is the {@code RuleValidator}'s job (#59);
 * the effect receives them via {@code EffectContext}.</p>
 *
 * @param actor        the player playing the Trainer
 * @param trainerCard  the Trainer card from hand
 * @param targets      the declared targets, in selection order; never null
 */
public record PlayTrainerAction(Player actor, Card trainerCard, List<TargetRef> targets)
        implements PlayerAction {

    public PlayTrainerAction {
        targets = targets == null ? List.of() : List.copyOf(targets);
    }

    /** Convenience for Trainers that require no selection. */
    public PlayTrainerAction(Player actor, Card trainerCard) {
        this(actor, trainerCard, List.of());
    }

    @Override public Type type() { return Type.PLAY_TRAINER; }
}
