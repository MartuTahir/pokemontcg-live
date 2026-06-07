package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.NoEffect;

/**
 * Step 5 of RF-01c: cancel modifiers — effects that nullify weakness,
 * resistance or other modifiers on the defender's side before damage is
 * computed. The cancellation rules live in each attack's
 * {@code AttackEffectStrategy}; this handler only resolves the strategy by
 * attack name and invokes its cancellation hook. Attacks without a registered
 * strategy resolve to {@link NoEffect} and pass through unchanged (#83).
 *
 * <p>Defender-side cancellations coming from Trainer cards (e.g. Tool cards à
 * la "Cierra Capa") will plug into this same step through their own effect
 * lookup once the Trainer flow lands; the chain position is already final.</p>
 */
public class CancelModifiersHandler implements AttackHandler {

    private final AttackEffectRegistry effects;

    public CancelModifiersHandler(AttackEffectRegistry effects) {
        this.effects = effects;
    }

    @Override
    public void handle(AttackContext ctx) {
        effects.find(ctx.getAttack()).applyCancelModifiers(ctx);
    }
}
