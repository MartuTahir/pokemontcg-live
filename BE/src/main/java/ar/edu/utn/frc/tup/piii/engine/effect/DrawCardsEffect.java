package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Post-damage strategy (RF-01c step 7) that draws a fixed number of cards from
 * the attacker's own deck into their hand. Covers the Draw family of XY1
 * attacks (#461) — Fletchling's "Me First", Lunatone's "Double Draw" and
 * Sableye's "Filch". One leaf serves every attack of the family; the registry
 * just declares how many cards to draw.
 *
 * <p>The attacker's zones are read from {@link AttackContext#getAttackerSide()};
 * when it is {@code null} (pipeline invoked without player state, e.g. an
 * isolated unit test) the draw is silently skipped. If the deck runs out
 * mid-draw the effect keeps only what it managed to draw — it never triggers a
 * deck-out loss (that rule lives in {@code DrawState} / {@code
 * VictoryConditionChecker}, not here). One {@link CardDrawnEvent} is published
 * when at least one card is actually drawn; an empty deck produces no event.</p>
 */
public final class DrawCardsEffect implements AttackEffectStrategy {

    private final MatchEventPublisher events;
    private final int amount;

    public DrawCardsEffect(MatchEventPublisher events, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive, got: " + amount);
        }
        this.events = events;
        this.amount = amount;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        PlayerState attacker = ctx.getAttackerSide();
        if (attacker == null) {
            return;
        }
        int drawn = 0;
        for (int i = 0; i < amount; i++) {
            Card card = attacker.getDeckPile().pollFirst();
            if (card == null) {
                break;
            }
            attacker.getHand().add(card);
            drawn++;
        }
        if (drawn > 0) {
            events.publish(new CardDrawnEvent(ctx.getAttackerOwner(), drawn));
        }
    }
}
