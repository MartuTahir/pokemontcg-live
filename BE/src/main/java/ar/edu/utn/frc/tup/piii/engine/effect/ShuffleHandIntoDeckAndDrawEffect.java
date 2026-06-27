package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Post-damage strategy (RF-01c step 7) that shuffles a player's entire hand
 * into their deck and then draws a fixed number of new cards. Covers XY1
 * attacks whose text reads "your opponent shuffles their hand into their deck.
 * Then, your opponent draws N cards" — Talonflame's "Devastating Wind" (xy1-28)
 * being the canonical case (opponent draws 4).
 *
 * <p>The affected side is resolved from {@link Target}:
 * {@code ATTACKER} → {@link ar.edu.utn.frc.tup.piii.engine.damage.AttackContext#getAttackerSide()},
 * {@code DEFENDER} → {@link ar.edu.utn.frc.tup.piii.engine.damage.AttackContext#getDefenderSide()}.
 * When the resolved {@link PlayerState} is {@code null} the effect is silently
 * skipped. If the deck runs out before {@code drawCount} cards are drawn, only
 * what was available is drawn — the effect never throws. The deck is shuffled
 * via the injected {@link DeckShuffler} after all hand cards are returned,
 * keeping randomness injectable for tests (RNF-04).</p>
 */
public final class ShuffleHandIntoDeckAndDrawEffect implements AttackEffectStrategy {

    private final Target target;
    private final int drawCount;
    private final DeckShuffler shuffler;

    public ShuffleHandIntoDeckAndDrawEffect(Target target, int drawCount, DeckShuffler shuffler) {
        if (drawCount <= 0) {
            throw new IllegalArgumentException("drawCount must be positive, got: " + drawCount);
        }
        this.target = target;
        this.drawCount = drawCount;
        this.shuffler = shuffler;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        PlayerState side = resolveSide(ctx);
        if (side == null) {
            return;
        }
        side.getDeckPile().addAll(side.getHand());
        side.getHand().clear();
        shuffler.shuffle(side.getDeckPile());
        for (int i = 0; i < drawCount; i++) {
            Card c = side.getDeckPile().pollFirst();
            if (c == null) {
                break;
            }
            side.getHand().add(c);
        }
    }

    private PlayerState resolveSide(AttackContext ctx) {
        return switch (target) {
            case ATTACKER -> ctx.getAttackerSide();
            case DEFENDER -> ctx.getDefenderSide();
            default -> throw new IllegalArgumentException(
                    "ShuffleHandIntoDeckAndDrawEffect does not accept target " + target);
        };
    }
}
