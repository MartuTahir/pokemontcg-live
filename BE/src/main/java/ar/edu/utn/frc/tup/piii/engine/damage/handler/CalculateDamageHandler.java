package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;

/**
 * Step 6 of RF-01c. Computes the final damage of the attack in this order:
 * base → attacker modifiers → x2 weakness → -20 resistance (min 0) → defender
 * modifiers → round down to a multiple of 10. Writes the result to
 * {@link AttackContext#setDamage(int)} and never aborts the chain (effect-only
 * attacks with no base damage flow through to step 7).
 */
public class CalculateDamageHandler implements AttackHandler {

    private static final int RESISTANCE_DAMAGE_REDUCTION = 20;
    private static final int DAMAGE_COUNTER_HP = 10;

    @Override
    public void handle(AttackContext ctx) {
        Integer base = ctx.getAttack().getBaseDamage();
        int damage = base == null ? 0 : base;
        if (defenderIsWeakToAttacker(ctx)) {
            damage *= 2;
        }
        if (defenderResistsAttacker(ctx)) {
            damage = Math.max(0, damage - RESISTANCE_DAMAGE_REDUCTION);
        }
        ctx.setDamage((damage / DAMAGE_COUNTER_HP) * DAMAGE_COUNTER_HP);
    }

    private boolean defenderIsWeakToAttacker(AttackContext ctx) {
        ElementType attackerType = ctx.getAttacker().getCard().getElementType();
        ElementType defenderWeakness = ctx.getDefender().getCard().getWeaknessType();
        return defenderWeakness != null && defenderWeakness == attackerType;
    }

    private boolean defenderResistsAttacker(AttackContext ctx) {
        ElementType attackerType = ctx.getAttacker().getCard().getElementType();
        ElementType defenderResistance = ctx.getDefender().getCard().getResistanceType();
        return defenderResistance != null && defenderResistance == attackerType;
    }
}
