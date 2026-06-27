package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.NoEffect;

/**
 * Step 5.5 of RF-01c: conditional damage modifiers — the EXTRA_DAMAGE_IF family
 * (#466) that adds to the attack's own damage when a game-state condition holds
 * ("does 30 more damage if the Defending Pokémon is Asleep", "+20 for each Fire
 * Energy attached", ...). The condition logic lives in each attack's
 * {@code AttackEffectStrategy}; this handler only resolves the strategy by
 * attack name and invokes its {@code applyDamageModifier} hook, which
 * accumulates into {@code ctx.extraBaseDamage}. Attacks without a registered
 * strategy resolve to {@link NoEffect} and pass through unchanged.
 *
 * <p>Kept separate from {@link CancelModifiersHandler} (step 5) on purpose:
 * cancelling Weakness/Resistance and adding conditional damage are distinct
 * responsibilities, so each gets its own hook and handler (Open/Closed) and the
 * two families never collide in the same step.</p>
 */
public class DamageModifiersHandler implements AttackHandler {

    private final AttackEffectRegistry effects;

    public DamageModifiersHandler(AttackEffectRegistry effects) {
        this.effects = effects;
    }

    @Override
    public void handle(AttackContext ctx) {
        effects.find(ctx.getAttack()).applyDamageModifier(ctx);
    }
}
