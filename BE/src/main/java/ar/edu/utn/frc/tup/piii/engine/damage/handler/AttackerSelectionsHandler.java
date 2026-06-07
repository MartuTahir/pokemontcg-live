package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.NoEffect;

/**
 * Step 3 of RF-01c: attacker selections — choices the attack asks the attacker
 * to declare before damage (e.g. picking a Benched Pokémon to hit). The
 * selection rules live in each attack's {@code AttackEffectStrategy}; this
 * handler only resolves the strategy by attack name and invokes its
 * selections hook. Attacks without a registered strategy resolve to
 * {@link NoEffect} and pass through unchanged (#83).
 */
public class AttackerSelectionsHandler implements AttackHandler {

    private final AttackEffectRegistry effects;

    public AttackerSelectionsHandler(AttackEffectRegistry effects) {
        this.effects = effects;
    }

    @Override
    public void handle(AttackContext ctx) {
        effects.find(ctx.getAttack()).applySelections(ctx);
    }
}
