package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import java.util.List;

/**
 * Composite (GoF) of {@link AttackEffectStrategy}s. Each hook delegates to its
 * children in declaration order, so an attack whose printed text is "do A then
 * B then C" is registered as {@code new CompositeEffect(List.of(a, b, c))} and
 * executes its parts in print order without needing a bespoke class per
 * combination.
 *
 * <p>Children may themselves be composites or decorators ({@link IfHeadsEffect},
 * {@link IfHeadsElseTailsEffect}), so arbitrary trees of effects are valid.
 * The children list is copied defensively at construction time and never
 * mutated afterwards.</p>
 */
public final class CompositeEffect implements AttackEffectStrategy {

    private final List<AttackEffectStrategy> children;

    public CompositeEffect(List<AttackEffectStrategy> children) {
        this.children = List.copyOf(children);
    }

    @Override
    public void applySelections(AttackContext ctx) {
        for (AttackEffectStrategy child : children) {
            child.applySelections(ctx);
        }
    }

    @Override
    public void applyCancelModifiers(AttackContext ctx) {
        for (AttackEffectStrategy child : children) {
            child.applyCancelModifiers(ctx);
        }
    }

    @Override
    public void applyDamageModifier(AttackContext ctx) {
        for (AttackEffectStrategy child : children) {
            child.applyDamageModifier(ctx);
        }
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        for (AttackEffectStrategy child : children) {
            child.applyPostDamage(ctx);
        }
    }
}
