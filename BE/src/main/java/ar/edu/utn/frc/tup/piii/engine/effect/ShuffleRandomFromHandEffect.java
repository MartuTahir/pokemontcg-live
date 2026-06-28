package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.HandShuffledIntoDeckEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Post-damage strategy (RF-01c step 7) that randomly selects one card from a
 * player's hand and shuffles it back into their deck. Covers XY1 attacks whose
 * text reads "your opponent shuffles 1 card from their hand into their deck" —
 * Phantump's "Astonish" (xy1-54) being the canonical case.
 *
 * <p>The affected side is resolved from {@link Target}:
 * {@code ATTACKER} → {@link ar.edu.utn.frc.tup.piii.engine.damage.AttackContext#getAttackerSide()},
 * {@code DEFENDER} → {@link ar.edu.utn.frc.tup.piii.engine.damage.AttackContext#getDefenderSide()}.
 * When the resolved {@link PlayerState} is {@code null} or the hand is empty,
 * the effect is a no-op. The random choice is delegated to the injected
 * {@link RandomPicker}, keeping the effect deterministic under test (RNF-04).
 * After inserting the selected card, the deck is shuffled via the injected
 * {@link DeckShuffler}.</p>
 */
public final class ShuffleRandomFromHandEffect implements AttackEffectStrategy {

    private final MatchEventPublisher events;
    private final Target target;
    private final DeckShuffler shuffler;
    private final RandomPicker picker;

    public ShuffleRandomFromHandEffect(Target target, DeckShuffler shuffler, RandomPicker picker) {
        this(null, target, shuffler, picker);
    }

    public ShuffleRandomFromHandEffect(MatchEventPublisher events, Target target, DeckShuffler shuffler, RandomPicker picker) {
        this.events = events;
        this.target = target;
        this.shuffler = shuffler;
        this.picker = picker;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        PlayerState side = resolveSide(ctx);
        if (side == null) {
            return;
        }
        if (side.getHand().isEmpty()) {
            return;
        }
        int i = picker.pickIndex(side.getHand().size());
        Card c = side.getHand().remove(i);
        side.getDeckPile().add(c);
        shuffler.shuffle(side.getDeckPile());
        if (events != null) {
            events.publish(new HandShuffledIntoDeckEvent(ctx.getAttackerOwner(), 1));
        }
    }

    private PlayerState resolveSide(AttackContext ctx) {
        return switch (target) {
            case ATTACKER -> ctx.getAttackerSide();
            case DEFENDER -> ctx.getDefenderSide();
            default -> throw new IllegalArgumentException(
                    "ShuffleRandomFromHandEffect does not accept target " + target);
        };
    }
}
