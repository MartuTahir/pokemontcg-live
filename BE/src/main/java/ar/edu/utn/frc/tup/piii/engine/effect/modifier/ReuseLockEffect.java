package ar.edu.utn.frc.tup.piii.engine.effect.modifier;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.ModifierInstalledEvent;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier;

public final class ReuseLockEffect implements AttackEffectStrategy {

    private final MatchEventPublisher events;

    public ReuseLockEffect() {
        this(null);
    }

    public ReuseLockEffect(MatchEventPublisher events) {
        this.events = events;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        Player owner = ctx.getAttackerOwner();
        int turns = ModifierDuration.oneOwnerTurn(owner, ctx.getAttackerOwner());
        ctx.getAttacker().addModifier(new ReuseLockModifier(ctx.getAttack().getName(), owner, turns));
        if (events != null) {
            events.publish(new ModifierInstalledEvent(owner, ctx.getAttacker().getCard(), "ReuseLockModifier", turns, null, ctx.getAttack().getName()));
        }
    }
}
