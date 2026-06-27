package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import ar.edu.utn.frc.tup.piii.engine.event.AbilityTriggeredEvent;

/**
 * Furfrou (xy1-114) — Fur Coat.
 *
 * <p>Reduces incoming damage by 20 after Weakness/Resistance, with a floor of 0.
 * Fires only when there is damage to reduce (i.e. {@code damageAfterWR > 0}).</p>
 */
public class FurCoatHook implements PassiveAbilityHook {

    private static final int REDUCTION = 20;
    public static final String ABILITY_NAME = "Fur Coat";

    @Override
    public int adjustIncomingDamage(PassiveContext ctx, int damageAfterWR) {
        if (damageAfterWR <= 0) {
            return damageAfterWR;
        }
        int reduced = Math.max(0, damageAfterWR - REDUCTION);
        if (ctx.getEventPublisher() != null) {
            ctx.getEventPublisher().publish(new AbilityTriggeredEvent(
                    ownerName(ctx), ABILITY_NAME,
                    "-" + REDUCTION + " damage (reduced to " + reduced + ")"));
        }
        return reduced;
    }

    private static String ownerName(PassiveContext ctx) {
        return ctx.getDefender() != null && ctx.getDefender().getCard() != null
                ? ctx.getDefender().getCard().getName()
                : "Furfrou";
    }
}
