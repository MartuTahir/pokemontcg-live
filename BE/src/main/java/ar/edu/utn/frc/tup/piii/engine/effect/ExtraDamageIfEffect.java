package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;

/**
 * Damage-modifier strategy (RF-01c step 5.5, #466) for the EXTRA_DAMAGE_IF
 * family: attacks whose printed text adds to their own damage when a game-state
 * condition holds. The {@link DamageCondition} decides whether the bonus applies
 * and how many units count; this leaf multiplies the per-unit bonus by that
 * count and accumulates it into {@code ctx.extraBaseDamage}, which
 * {@code CalculateDamageHandler} folds into the base before Weakness.
 *
 * <ul>
 *   <li>Fixed bonus ("does 30 more damage if Asleep"): {@code extraPerUnit = 30}
 *       and the condition reports {@code 1} unit.</li>
 *   <li>Per-unit bonus ("+20 for each Fire Energy"): {@code extraPerUnit = 20}
 *       and the condition reports the count.</li>
 * </ul>
 *
 * <p>The "Flip a coin. If heads, this attack does 30 more damage" variant needs
 * no new code: wrap this leaf in {@link IfHeadsEffect}, which gates the
 * {@code applyDamageModifier} hook behind the flip.</p>
 */
public final class ExtraDamageIfEffect implements AttackEffectStrategy {

    private static final int HP_PER_COUNTER = 10;

    private final DamageCondition condition;
    private final int extraPerUnit;

    public ExtraDamageIfEffect(DamageCondition condition, int extraPerUnit) {
        if (condition == null) {
            throw new IllegalArgumentException("condition must not be null");
        }
        if (extraPerUnit <= 0 || extraPerUnit % HP_PER_COUNTER != 0) {
            throw new IllegalArgumentException(
                    "extraPerUnit must be a positive multiple of 10, got: " + extraPerUnit);
        }
        this.condition = condition;
        this.extraPerUnit = extraPerUnit;
    }

    @Override
    public void applyDamageModifier(AttackContext ctx) {
        if (condition.matches(ctx)) {
            int bonus = extraPerUnit * condition.unitsIn(ctx);
            ctx.setExtraBaseDamage(ctx.getExtraBaseDamage() + bonus);
        }
    }
}
