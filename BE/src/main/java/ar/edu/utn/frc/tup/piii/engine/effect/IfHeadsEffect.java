package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;

/**
 * Decorator (GoF) that gates an inner {@link AttackEffectStrategy} behind a
 * single coin flip — heads runs the inner effect, tails is a no-op. Models the
 * "Flip a coin. If heads, ..." family in one place, regardless of what the
 * inner effect actually does (apply a condition, heal, discard energy, ...).
 *
 * <p>The flip is independent per hook today, because every attack registered
 * by #459 uses only {@code applyPostDamage}. When a future child of #458 wires
 * an attack that touches more than one hook on the same flip, this class will
 * gain a per-{@link AttackContext} cache so the same flip decides every hook
 * of the same attack execution.</p>
 */
public final class IfHeadsEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;
    private final AttackEffectStrategy inner;

    public IfHeadsEffect(CoinFlipper coinFlipper, AttackEffectStrategy inner) {
        this.coinFlipper = coinFlipper;
        this.inner = inner;
    }

    @Override
    public void applySelections(AttackContext ctx) {
        if (coinFlipper.flip()) {
            inner.applySelections(ctx);
        }
    }

    @Override
    public void applyCancelModifiers(AttackContext ctx) {
        if (coinFlipper.flip()) {
            inner.applyCancelModifiers(ctx);
        }
    }

    @Override
    public void applyDamageModifier(AttackContext ctx) {
        if (coinFlipper.flip()) {
            inner.applyDamageModifier(ctx);
        }
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        if (coinFlipper.flip()) {
            inner.applyPostDamage(ctx);
        }
    }
}
