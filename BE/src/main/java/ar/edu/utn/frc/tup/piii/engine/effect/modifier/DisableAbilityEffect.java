package ar.edu.utn.frc.tup.piii.engine.effect.modifier;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.Target;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.ModifierInstalledEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.modifier.DisableAbilityModifier;

public final class DisableAbilityEffect implements AttackEffectStrategy {

    private final Target target;
    private final MatchEventPublisher events;

    public DisableAbilityEffect(Target target) {
        this(target, null);
    }

    public DisableAbilityEffect(Target target, MatchEventPublisher events) {
        this.target = target;
        this.events = events;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        CardInPlay card = target == Target.ATTACKER ? ctx.getAttacker() : ctx.getDefender();
        Player owner = target == Target.ATTACKER ? ctx.getAttackerOwner() : ctx.getAttackerOwner().opponent();
        card.addModifier(new DisableAbilityModifier(owner, ModifierDuration.oneOwnerTurn(owner, ctx.getAttackerOwner())));
        if (events != null) {
            events.publish(new ModifierInstalledEvent(owner, card.getCard(), "DisableAbilityModifier", 1, null, null));
        }
    }
}
