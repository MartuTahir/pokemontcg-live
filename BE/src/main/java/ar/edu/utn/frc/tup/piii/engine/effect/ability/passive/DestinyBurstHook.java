package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import ar.edu.utn.frc.tup.piii.engine.event.AbilityTriggeredEvent;

/**
 * Voltorb (xy1-44) — Destiny Burst.
 *
 * <p>When Voltorb is Knocked Out by an opponent's attack, flip a coin.
 * Heads: 5 damage counters on the attacker. Tails: no effect.</p>
 */
public class DestinyBurstHook implements PassiveAbilityHook {

    private static final int COUNTERS = 5;
    public static final String ABILITY_NAME = "Destiny Burst";

    @Override
    public void onDefenderTookDamage(PassiveContext ctx) {
        if (!ctx.isWasKnockedOut() || ctx.getDamageApplied() <= 0) {
            return;
        }
        if (ctx.getCoinFlipper() == null || ctx.getAttacker() == null) {
            return;
        }
        boolean heads = ctx.getCoinFlipper().flip();
        String outcome;
        if (heads) {
            ctx.getAttacker().setDamageCounters(ctx.getAttacker().getDamageCounters() + COUNTERS);
            String attackerName = ctx.getAttacker().getCard() != null
                    ? ctx.getAttacker().getCard().getName() : "attacker";
            outcome = "Heads — " + COUNTERS + " damage counters placed on " + attackerName;
        } else {
            outcome = "Tails — no effect";
        }
        if (ctx.getEventPublisher() != null) {
            ctx.getEventPublisher().publish(new AbilityTriggeredEvent(
                    ownerName(ctx), ABILITY_NAME, outcome));
        }
    }

    private static String ownerName(PassiveContext ctx) {
        return ctx.getDefender() != null && ctx.getDefender().getCard() != null
                ? ctx.getDefender().getCard().getName()
                : "Voltorb";
    }
}
