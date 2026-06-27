package ar.edu.utn.frc.tup.piii.engine.effect.modifier;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.Target;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier;

public final class DamageReductionEffect implements AttackEffectStrategy {

    private final Target target;
    private final int amount;

    public DamageReductionEffect(Target target, int amount) {
        this.target = target;
        this.amount = amount;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        CardInPlay card = target == Target.ATTACKER ? ctx.getAttacker() : ctx.getDefender();
        Player owner = target == Target.ATTACKER ? ctx.getAttackerOwner().opponent() : ctx.getAttackerOwner();
        card.addModifier(new DamageReductionModifier(amount, owner, ModifierDuration.oneOwnerTurn(owner, ctx.getAttackerOwner())));
    }
}
