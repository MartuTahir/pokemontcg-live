package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) that moves energy cards from a Pokémon's
 * attached energies to the owning player's discard pile (#462).
 *
 * <p>One leaf covers every deterministic energy-discard attack in XY1: variants
 * differ only in {@link Target} (whose Pokémon loses energy), {@link DiscardMode}
 * (all matching vs. up to {@code amount}) and {@link ElementType} filter (any
 * element or a specific one).</p>
 *
 * <p>If fewer matching energy cards are attached than {@code amount} requests,
 * every available match is discarded — the effect never throws. This matches the
 * XY1 ruling that "discard X Energy" discards whatever is available when the
 * Pokémon has fewer than X attached.</p>
 *
 * <p>The owning {@link PlayerState} is read from
 * {@link AttackContext#getAttackerSide()} / {@link AttackContext#getDefenderSide()}.
 * When those fields are {@code null} (e.g. pipeline invoked without player state),
 * the discard is silently skipped — this prevents NPEs in unit tests that exercise
 * the pipeline in isolation.</p>
 */
public final class DiscardEnergyEffect implements AttackEffectStrategy {

    private final Target target;
    private final DiscardMode mode;
    /** Only meaningful when {@code mode == AMOUNT}; ignored when {@code mode == ALL}. */
    private final int amount;
    /** {@code null} means match any energy element. */
    private final ElementType energyType;

    public DiscardEnergyEffect(Target target, DiscardMode mode, int amount, ElementType energyType) {
        this.target = target;
        this.mode = mode;
        this.amount = amount;
        this.energyType = energyType;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        switch (target) {
            case ATTACKER -> discardFrom(ctx.getAttacker(), ctx.getAttackerSide());
            case DEFENDER -> discardFrom(ctx.getDefender(), ctx.getDefenderSide());
            case BOTH_ACTIVE -> {
                discardFrom(ctx.getAttacker(), ctx.getAttackerSide());
                discardFrom(ctx.getDefender(), ctx.getDefenderSide());
            }
        }
    }

    private void discardFrom(CardInPlay pokemon, PlayerState owner) {
        if (pokemon == null || owner == null) {
            return;
        }
        List<Card> attached = pokemon.getAttachedEnergies();
        List<Card> toDiscard = new ArrayList<>();

        if (mode == DiscardMode.ALL) {
            Iterator<Card> it = attached.iterator();
            while (it.hasNext()) {
                Card c = it.next();
                if (matches(c)) {
                    it.remove();
                    toDiscard.add(c);
                }
            }
        } else {
            // AMOUNT: discard up to `amount` matching energies in encounter order
            int remaining = amount;
            Iterator<Card> it = attached.iterator();
            while (it.hasNext() && remaining > 0) {
                Card c = it.next();
                if (matches(c)) {
                    it.remove();
                    toDiscard.add(c);
                    remaining--;
                }
            }
        }

        owner.getDiscardPile().addAll(toDiscard);
    }

    /**
     * Returns {@code true} when the card's element satisfies this effect's
     * {@link #energyType} filter. A {@code null} filter matches any card.
     * Prefers the {@link Card#getElementType()} field; falls back to name
     * parsing only when the field is {@code null} and the name looks like a
     * basic Energy card.
     */
    private boolean matches(Card card) {
        if (energyType == null) {
            return true;
        }
        ElementType cardElement = card.getElementType();
        if (cardElement == null && card.getName() != null) {
            try {
                cardElement = ElementType.fromEnergyCardName(card.getName());
            } catch (IllegalArgumentException ignored) {
                return false;
            }
        }
        return energyType == cardElement;
    }
}
