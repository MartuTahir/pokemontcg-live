package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.NoEffect;

/**
 * Step 7 of RF-01c: post-damage effects — special conditions inflicted, energy
 * discards, bench damage, healing. Runs after the damage was computed by step
 * 6 and never recomputes it. The effect rules live in each attack's
 * {@code AttackEffectStrategy} (condition-inflicting ones delegate to the
 * {@code StatusEffectManager}, e.g. {@code InflictConditionEffect}); this
 * handler only resolves the strategy by attack name and invokes its
 * post-damage hook. Attacks without a registered strategy resolve to
 * {@link NoEffect} and pass through unchanged (#83).
 */
public class PostDamageEffectsHandler implements AttackHandler {

    private final AttackEffectRegistry effects;

    public PostDamageEffectsHandler(AttackEffectRegistry effects) {
        this.effects = effects;
    }

    @Override
    public void handle(AttackContext ctx) {
        effects.find(ctx.getAttack()).applyPostDamage(ctx);
    }
}
