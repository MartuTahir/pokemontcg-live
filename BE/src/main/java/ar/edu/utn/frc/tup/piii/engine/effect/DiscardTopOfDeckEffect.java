package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.CardsDiscardedFromDeckEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Post-damage strategy (RF-01c step 7) that discards a fixed number of cards
 * from the top of a player's deck. Covers XY1 attacks whose text reads "your
 * opponent discards the top N card(s) of their deck" — Gurdurr's "Hammer Arm"
 * (xy1-66) being the canonical case: after dealing damage the defender loses
 * the top card of their deck.
 *
 * <p>The affected side is resolved from {@link Target}:
 * {@code ATTACKER} → {@link ar.edu.utn.frc.tup.piii.engine.damage.AttackContext#getAttackerSide()},
 * {@code DEFENDER} → {@link ar.edu.utn.frc.tup.piii.engine.damage.AttackContext#getDefenderSide()}.
 * When the resolved {@link PlayerState} is {@code null} (pipeline invoked
 * without player-state context) the discard is silently skipped. If the deck
 * runs out before {@code amount} cards are discarded, the effect discards
 * whatever remains — it never throws.</p>
 */
public final class DiscardTopOfDeckEffect implements AttackEffectStrategy {

    private final MatchEventPublisher events;
    private final Target side;
    private final int amount;

    public DiscardTopOfDeckEffect(Target side, int amount) {
        this(null, side, amount);
    }

    public DiscardTopOfDeckEffect(MatchEventPublisher events, Target side, int amount) {
        this.events = events;
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive, got: " + amount);
        }
        this.side = side;
        this.amount = amount;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        PlayerState player = resolveState(ctx);
        if (player == null) {
            return;
        }
        for (int i = 0; i < amount; i++) {
            Card c = player.getDeckPile().pollFirst();
            if (c == null) {
                break;
            }
            player.getDiscardPile().add(c);
            if (events != null) {
                events.publish(new CardsDiscardedFromDeckEvent(ctx.getAttackerOwner(), 1));
            }
        }
    }

    private PlayerState resolveState(AttackContext ctx) {
        return switch (side) {
            case ATTACKER -> ctx.getAttackerSide();
            case DEFENDER -> ctx.getDefenderSide();
            default -> throw new IllegalArgumentException(
                    "DiscardTopOfDeckEffect does not accept target " + side);
        };
    }
}
