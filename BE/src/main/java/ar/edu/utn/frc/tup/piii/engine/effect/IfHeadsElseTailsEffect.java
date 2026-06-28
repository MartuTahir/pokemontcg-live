package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipForEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import java.util.List;

/**
 * Decorator (GoF) that flips a coin and dispatches to one of two inner
 * {@link AttackEffectStrategy}s — {@code onHeads} or {@code onTails}. Covers
 * the "Flip a coin. If heads, A. If tails, B." family without needing a class
 * per combination of A and B.
 *
 * <p>Each hook flips its own coin, like {@link IfHeadsEffect}; the same
 * follow-up that lifts the flip out to a per-{@link AttackContext} cache for
 * cross-hook attacks will land here too once a child of #458 needs it.</p>
 */
public final class IfHeadsElseTailsEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;
    private final AttackEffectStrategy onHeads;
    private final AttackEffectStrategy onTails;
    private final MatchEventPublisher events;

    public IfHeadsElseTailsEffect(
            CoinFlipper coinFlipper,
            AttackEffectStrategy onHeads,
            AttackEffectStrategy onTails) {
        this(coinFlipper, onHeads, onTails, null);
    }

    public IfHeadsElseTailsEffect(
            CoinFlipper coinFlipper,
            AttackEffectStrategy onHeads,
            AttackEffectStrategy onTails,
            MatchEventPublisher events) {
        this.coinFlipper = coinFlipper;
        this.onHeads = onHeads;
        this.onTails = onTails;
        this.events = events;
    }

    @Override
    public void applySelections(AttackContext ctx) {
        dispatch(ctx, AttackEffectStrategy::applySelections);
    }

    @Override
    public void applyCancelModifiers(AttackContext ctx) {
        dispatch(ctx, AttackEffectStrategy::applyCancelModifiers);
    }

    @Override
    public void applyDamageModifier(AttackContext ctx) {
        dispatch(ctx, AttackEffectStrategy::applyDamageModifier);
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        dispatch(ctx, AttackEffectStrategy::applyPostDamage);
    }

    private void dispatch(AttackContext ctx, HookCall hook) {
        boolean heads = coinFlipper.flip();
        if (events != null) {
            events.publish(new CoinFlipForEffectEvent(ctx.getAttackerOwner(), ctx.getAttack().getName(),
                    List.of(heads ? "HEADS" : "TAILS"), heads ? 1 : 0));
        }
        AttackEffectStrategy branch = heads ? onHeads : onTails;
        hook.invoke(branch, ctx);
    }

    @FunctionalInterface
    private interface HookCall {
        void invoke(AttackEffectStrategy strategy, AttackContext ctx);
    }
}
