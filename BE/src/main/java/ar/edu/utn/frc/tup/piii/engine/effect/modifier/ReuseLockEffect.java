package ar.edu.utn.frc.tup.piii.engine.effect.modifier;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier;

public final class ReuseLockEffect implements AttackEffectStrategy {

    @Override
    public void applyPostDamage(AttackContext ctx) {
        Player owner = ctx.getAttackerOwner();
        int turns = ModifierDuration.oneOwnerTurn(owner, ctx.getAttackerOwner());
        ctx.getAttacker().addModifier(new ReuseLockModifier(ctx.getAttack().getName(), owner, turns));
    }
}
