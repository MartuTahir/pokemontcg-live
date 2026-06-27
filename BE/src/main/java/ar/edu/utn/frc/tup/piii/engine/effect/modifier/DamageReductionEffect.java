package ar.edu.utn.frc.tup.piii.engine.effect.modifier;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.Target;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.ModifierInstalledEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier;

public final class DamageReductionEffect implements AttackEffectStrategy {

    private final Target target;
    private final int amount;
    private final MatchEventPublisher events;

    public DamageReductionEffect(Target target, int amount) {
        this(target, amount, null);
    }

    public DamageReductionEffect(Target target, int amount, MatchEventPublisher events) {
        this.target = target;
        this.amount = amount;
        this.events = events;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        CardInPlay card = target == Target.ATTACKER ? ctx.getAttacker() : ctx.getDefender();
        Player owner = target == Target.ATTACKER ? ctx.getAttackerOwner().opponent() : ctx.getAttackerOwner();
        card.addModifier(new DamageReductionModifier(amount, owner, ModifierDuration.oneOwnerTurn(owner, ctx.getAttackerOwner())));
        if (events != null) {
            events.publish(new ModifierInstalledEvent(owner, card.getCard(), "DamageReductionModifier", 1, amount, null));
        }
    }
}
