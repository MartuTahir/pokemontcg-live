package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/**
 * Use a Pokémon ability declared on a card in play (RF-01b, MAIN phase).
 *
 * <p>Extended by #505 to carry optional picker selections upfront in the same
 * action: {@code targets} for abilities that place damage on a chosen opponent slot
 * (e.g. Water Shuriken), and {@code handDiscardCardId} for abilities that require
 * the player to discard a card from their hand as a cost (e.g. Water Shuriken
 * discarding a Water Energy). Callers that do not supply pickers (all #504 abilities)
 * use the three-arg backward-compatible constructor, which defaults both fields.</p>
 *
 * @param actor             the player invoking the ability
 * @param source            position of the Pokémon whose ability is being used
 * @param abilityId         identifier of the ability on that Pokémon
 * @param targets           optional board targets chosen by the player (empty if none)
 * @param handDiscardCardId optional id of a card in the actor's hand to discard; null if none
 */
public record UseAbilityAction(Player actor, BoardPosition source, String abilityId,
                               List<TargetRef> targets, String handDiscardCardId)
        implements PlayerAction {

    /** Backward-compatible constructor for zero-picker abilities (#504). */
    public UseAbilityAction(Player actor, BoardPosition source, String abilityId) {
        this(actor, source, abilityId, List.of(), null);
    }

    /** Compact canonical constructor: normalise null targets to empty list. */
    public UseAbilityAction {
        targets = targets == null ? List.of() : List.copyOf(targets);
    }

    @Override
    public Type type() { return Type.USE_ABILITY; }
}
