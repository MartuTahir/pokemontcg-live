package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier;

/**
 * Step 6 of RF-01c. Computes the final damage of the attack in this order:
 * base → conditional attack bonus ({@code extraBaseDamage}, #466) → attacker
 * modifiers (Muscle Band) → x2 weakness (cancelled by Shadow Circle when the
 * defender has Darkness Energy) → -20 resistance (min 0) →
 * defender modifiers (Hard Charm, floor 0) → round down to a multiple of 10.
 * Writes the result to {@link AttackContext#setDamage(int)} and never aborts
 * the chain (effect-only attacks with no base damage flow through to step 7).
 *
 * <p>Tool and Stadium modifiers only apply when there is damage to modify: an
 * effect-only attack ({@code baseDamage == null}) never gains a Muscle Band
 * +20 nor loses a Hard Charm −20 (#119).</p>
 */
public class CalculateDamageHandler implements AttackHandler {

    private static final int RESISTANCE_DAMAGE_REDUCTION = 20;
    private static final int DAMAGE_COUNTER_HP = 10;

    private static final String MUSCLE_BAND_ID = "xy1-121";
    private static final int MUSCLE_BAND_BONUS = 20;
    private static final String HARD_CHARM_ID = "xy1-119";
    private static final int HARD_CHARM_REDUCTION = 20;
    private static final String SHADOW_CIRCLE_ID = "xy1-126";

    private final PassiveAbilityRegistry passiveRegistry;

    public CalculateDamageHandler(PassiveAbilityRegistry passiveRegistry) {
        this.passiveRegistry = passiveRegistry;
    }

    @Override
    public void handle(AttackContext ctx) {
        // 1. Parry
        if (ctx.getDefender().hasModifierOfType(ParryOnAttackModifier.class)) {
            ParryOnAttackModifier parry = ctx.getDefender().findModifier(ParryOnAttackModifier.class).get();
            if (parry.coinFlipper().flip()) {
                ctx.setDamage(0);
                return;
            }
        }

        // 2. Prevent
        if (ctx.getDefender().hasModifierOfType(PreventDamageModifier.class)) {
            ctx.setDamage(0);
            return;
        }

        Integer base = ctx.getAttack().getBaseDamage();
        int damage = base == null ? 0 : base;
        // The attack's own conditional bonus (#466) is part of its damage, so it
        // joins the base before Weakness doubles the result, matching the TCG
        // ordering where "does more damage" effects feed the x2. It is added
        // before the defender's damage reduction (#470) so "+X more" raises the
        // amount the reduction then bites into.
        damage += ctx.getExtraBaseDamage();

        // 3. Reduce
        if (ctx.getDefender().hasModifierOfType(DamageReductionModifier.class)) {
            int amount = ctx.getDefender().findModifier(DamageReductionModifier.class).get().amount();
            damage = Math.max(0, damage - amount);
        }

        if (damage > 0) {
            damage += attackerToolBonus(ctx);
        }
        if (defenderIsWeakToAttacker(ctx) && !weaknessCancelledByStadium(ctx)
                && !weaknessCancelled(ctx)) {
            damage *= 2;
        }
        if (defenderResistsAttacker(ctx) && !resistanceCancelled(ctx)) {
            damage = Math.max(0, damage - RESISTANCE_DAMAGE_REDUCTION);
        }
        // Passive ability adjustment post W/R — Fur Coat (#506). Fur Coat first, then
        // DamageReductionModifier (#470), matching the TCG ordering where the printed
        // ability text reduces before modifier-based reductions are stacked on top.
        if (damage > 0) {
            PassiveContext passiveCtx = PassiveContext.builder()
                    .attacker(ctx.getAttacker())
                    .defender(ctx.getDefender())
                    .build();
            damage = passiveRegistry.adjustIncomingDamage(passiveCtx, ctx.getDefender(), damage);
        }
        if (damage > 0 && !ctx.isAllDefenderEffectsCancelled()) {
            damage = Math.max(0, damage - defenderToolReduction(ctx));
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

    /** Weakness is cancelled for this attack (#469) by an explicit Weakness
     *  cancel or a blanket "any effects on the defender" cancel. */
    private static boolean weaknessCancelled(AttackContext ctx) {
        return ctx.isWeaknessCancelled() || ctx.isAllDefenderEffectsCancelled();
    }

    /** Resistance is cancelled for this attack (#469) by an explicit Resistance
     *  cancel or a blanket "any effects on the defender" cancel. */
    private static boolean resistanceCancelled(AttackContext ctx) {
        return ctx.isResistanceCancelled() || ctx.isAllDefenderEffectsCancelled();
    }

    private int attackerToolBonus(AttackContext ctx) {
        return hasTool(ctx.getAttacker(), MUSCLE_BAND_ID) ? MUSCLE_BAND_BONUS : 0;
    }

    private int defenderToolReduction(AttackContext ctx) {
        return hasTool(ctx.getDefender(), HARD_CHARM_ID) ? HARD_CHARM_REDUCTION : 0;
    }

    private static boolean hasTool(CardInPlay pokemon, String toolId) {
        Card tool = pokemon.getAttachedTool();
        return tool != null && toolId.equals(tool.getId());
    }

    private static boolean weaknessCancelledByStadium(AttackContext ctx) {
        StadiumInPlay stadium = ctx.getActiveStadium();
        if (stadium == null || !SHADOW_CIRCLE_ID.equals(stadium.getCard().getId())) {
            return false;
        }
        return ctx.getDefender().getAttachedEnergies().stream()
                .anyMatch(card -> card.getElementType() == ElementType.DARKNESS);
    }
}
