package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectException;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Greninja (xy1-41) — Water Shuriken: discard a Water Energy from hand, then
 * place 3 damage counters on any opponent Pokémon (no Weakness/Resistance, #505).
 *
 * <p>The player sends both picker selections upfront in the {@code USE_ABILITY}
 * action (Option C design): {@code handDiscardCardId} identifies the Water Energy
 * in hand to discard; {@code targets} contains exactly one {@link ar.edu.utn.frc.tup.piii.engine.action.TargetRef}
 * pointing to the opponent slot to place damage counters on.</p>
 */
public final class WaterShurikenEffect implements AbilityEffectStrategy {

    private final AnyTargetDamageCounterEffect damageLeaf;

    public WaterShurikenEffect(AnyTargetDamageCounterEffect damageLeaf) {
        this.damageLeaf = damageLeaf;
    }

    @Override
    public void apply(GameState state, EffectContext ctx) {
        Card energyCard = resolveAndValidateHandCard(state, ctx);
        validateTarget(state, ctx);

        // All preconditions passed — commit the discard and apply damage.
        Player actor = state.getCurrentPlayer();
        PlayerState board = state.getPlayers().get(actor);
        board.getHand().remove(energyCard);
        board.getDiscardPile().add(energyCard);
        damageLeaf.apply(state, ctx);
    }

    /**
     * Validates that the hand-discard card exists in the actor's hand and is a Water Energy.
     *
     * @return the resolved card (non-null)
     * @throws AbilityEffectException if absent or not a Water Energy
     */
    private static Card resolveAndValidateHandCard(GameState state, EffectContext ctx) {
        Card card = ctx.resolveHandDiscardCard(state)
                .orElseThrow(() -> new AbilityEffectException(
                        "Water Shuriken requires a Water Energy card in your hand "
                                + "(handDiscardCardId not found)."));
        if (card.getType() != CardType.ENERGIA_BASICA || card.getElementType() != ElementType.WATER) {
            throw new AbilityEffectException(
                    "Water Shuriken: the chosen card is not a Water Energy ("
                            + card.getName() + ").");
        }
        return card;
    }

    /**
     * Validates that the primary target resolves and belongs to the opponent.
     *
     * @throws AbilityEffectException if target is missing or on the actor's own side
     */
    private static void validateTarget(GameState state, EffectContext ctx) {
        ctx.primaryTarget().ifPresentOrElse(ref -> {
            if (ref.owner() == state.getCurrentPlayer()) {
                throw new AbilityEffectException(
                        "Water Shuriken: you must target an opponent's Pokémon.");
            }
            EffectContext.resolve(state, ref)
                    .orElseThrow(() -> new AbilityEffectException(
                            "Water Shuriken: chosen target slot is empty."));
        }, () -> {
            throw new AbilityEffectException(
                    "Water Shuriken: a target opponent slot is required.");
        });
    }
}
