package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import ar.edu.utn.frc.tup.piii.engine.event.AbilityTriggeredEvent;

/**
 * Chesnaught (xy1-14) — Spiky Shield.
 *
 * <p>When Chesnaught is the defending Active Pokémon and takes damage from an
 * attack, the attacker receives 3 damage counters. Fires even if Chesnaught is
 * Knocked Out by the attack.</p>
 */
public class SpikyShieldHook implements PassiveAbilityHook {

    private static final int COUNTERS = 3;
    public static final String ABILITY_NAME = "Spiky Shield";

    @Override
    public void onDefenderTookDamage(PassiveContext ctx) {
        if (ctx.getDamageApplied() <= 0 || ctx.getAttacker() == null) {
            return;
        }
        ctx.getAttacker().setDamageCounters(ctx.getAttacker().getDamageCounters() + COUNTERS);
        if (ctx.getEventPublisher() != null) {
            String attackerName = ctx.getAttacker().getCard() != null
                    ? ctx.getAttacker().getCard().getName() : "attacker";
            ctx.getEventPublisher().publish(new AbilityTriggeredEvent(
                    ownerName(ctx), ABILITY_NAME,
                    COUNTERS + " damage counters placed on " + attackerName));
        }
    }

    private static String ownerName(PassiveContext ctx) {
        return ctx.getDefender() != null && ctx.getDefender().getCard() != null
                ? ctx.getDefender().getCard().getName()
                : "Chesnaught";
    }
}
