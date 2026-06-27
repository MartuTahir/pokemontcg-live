package ar.edu.utn.frc.tup.piii.engine.effect.modifier;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;

public final class ParryOnAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    public ParryOnAttackEffect(CoinFlipper coinFlipper) {
        this.coinFlipper = coinFlipper;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        Player owner = ctx.getAttackerOwner().opponent();
        ctx.getAttacker().addModifier(new ParryOnAttackModifier(coinFlipper, owner,
                ModifierDuration.oneOwnerTurn(owner, ctx.getAttackerOwner())));
    }
}
