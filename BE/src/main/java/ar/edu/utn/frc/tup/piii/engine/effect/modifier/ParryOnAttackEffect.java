package ar.edu.utn.frc.tup.piii.engine.effect.modifier;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.ModifierInstalledEvent;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;

public final class ParryOnAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;
    private final MatchEventPublisher events;

    public ParryOnAttackEffect(CoinFlipper coinFlipper) {
        this(coinFlipper, null);
    }

    public ParryOnAttackEffect(CoinFlipper coinFlipper, MatchEventPublisher events) {
        this.coinFlipper = coinFlipper;
        this.events = events;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        Player owner = ctx.getAttackerOwner().opponent();
        ctx.getAttacker().addModifier(new ParryOnAttackModifier(coinFlipper, owner,
                ModifierDuration.oneOwnerTurn(owner, ctx.getAttackerOwner())));
        if (events != null) {
            events.publish(new ModifierInstalledEvent(owner, ctx.getAttacker().getCard(), "ParryOnAttackModifier", 1, null, ctx.getAttack().getName()));
        }
    }
}
