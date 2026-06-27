package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.HealedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import java.util.ArrayList;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) that restores HP on one or more
 * Pokémon owned by the attacker, depending on the {@link Target}. Covers the
 * Heal family of XY1 attacks (#460) — Skitty's "Heal Bell" being the canonical
 * case. One leaf serves every attack of the family; the registry just declares
 * the target role and the amount.
 *
 * <p>Damage is stored as counters (each counter = 10 HP) on
 * {@link CardInPlay#getDamageCounters()}. The heal converts {@code amount} HP
 * into counters and subtracts them, clamping at zero so over-healing has no
 * side effect. One {@link HealedEvent} is published per Pokémon actually
 * healed; Pokémon already at full HP produce no event.</p>
 */
public final class HealEffect implements AttackEffectStrategy {

    private static final int HP_PER_COUNTER = 10;

    private final MatchEventPublisher events;
    private final Target target;
    private final int amount;

    public HealEffect(MatchEventPublisher events, Target target, int amount) {
        this.events = events;
        this.target = target;
        this.amount = amount;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        int counterAmount = amount / HP_PER_COUNTER;
        for (CardInPlay card : resolveOwn(target, ctx)) {
            if (card.getDamageCounters() == 0) {
                continue;
            }
            int countersHealed = Math.min(card.getDamageCounters(), counterAmount);
            card.setDamageCounters(card.getDamageCounters() - countersHealed);
            int hpHealed = countersHealed * HP_PER_COUNTER;
            events.publish(new HealedEvent(ctx.getAttackerOwner(), card.getCard(), hpHealed));
        }
    }

    private static List<CardInPlay> resolveOwn(Target target, AttackContext ctx) {
        return switch (target) {
            case OWN_ACTIVE -> List.of(ctx.getAttacker());
            case OWN_BENCH -> List.copyOf(ctx.getAttackerBench());
            case OWN_ALL -> {
                List<CardInPlay> bench = ctx.getAttackerBench();
                List<CardInPlay> all = new ArrayList<>(bench.size() + 1);
                all.add(ctx.getAttacker());
                all.addAll(bench);
                yield all;
            }
            default -> throw new IllegalArgumentException(
                    "HealEffect no acepta el target " + target);
        };
    }
}
