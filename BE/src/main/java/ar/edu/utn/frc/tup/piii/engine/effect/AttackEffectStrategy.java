package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;

/**
 * Strategy (RNF-04) for the effect text of a single attack, hooked into the
 * RF-01c pipeline at the three steps driven by the attack's catalog:
 * attacker selections (step 3), modifier cancellation (step 5) and
 * post-damage effects (step 7). One implementation per non-trivial effect;
 * attacks whose only effect is their printed damage need no strategy at all —
 * the {@link AttackEffectRegistry} hands the handlers a {@link NoEffect}
 * instead (Null Object).
 *
 * <p>Every hook defaults to no-op so an implementation overrides only the
 * step(s) its effect text actually touches. Strategies must never write
 * {@code ctx.damage}: the damage math belongs to step 6
 * ({@code CalculateDamageHandler}) exclusively.</p>
 *
 * <p>Not to be confused with {@link EffectStrategy}, which models Trainer-card
 * effects over the whole {@code GameState}; this contract is scoped to the
 * attack pipeline and its {@link AttackContext}.</p>
 */
public interface AttackEffectStrategy {

    /**
     * RF-01c step 3: resolves the selections the attack asks the attacker to
     * declare before damage (e.g. choosing a Benched Pokémon to hit).
     *
     * @param ctx the attack context shared across the chain, mutated in place
     */
    default void applySelections(AttackContext ctx) {
        // Default: the attack asks for no selections.
    }

    /**
     * RF-01c step 5: applies cancellations of weakness, resistance or other
     * effects on the defender's side before damage is computed.
     *
     * @param ctx the attack context shared across the chain, mutated in place
     */
    default void applyCancelModifiers(AttackContext ctx) {
        // Default: nothing to cancel.
    }

    /**
     * RF-01c step 5.5: applies conditional modifiers to the attack's own damage
     * before it is computed — the EXTRA_DAMAGE_IF family (#466), e.g. "does 30
     * more damage if the Defending Pokémon is Asleep" or "+20 for each Fire
     * Energy attached". Implementations accumulate into
     * {@link AttackContext#setExtraBaseDamage(int)}, which
     * {@code CalculateDamageHandler} folds into the base before the x2 Weakness
     * multiply. Like every hook this must never write {@code ctx.damage}: only
     * step 6 owns the final damage math.
     *
     * @param ctx the attack context shared across the chain, mutated in place
     */
    default void applyDamageModifier(AttackContext ctx) {
        // Default: the attack's damage is exactly its printed value.
    }

    /**
     * RF-01c step 7: applies the attack's after-damage effects (special
     * conditions inflicted, energy discards, ...). Runs only when the chain
     * was not aborted; must not recompute the damage.
     *
     * @param ctx the attack context shared across the chain, mutated in place
     */
    default void applyPostDamage(AttackContext ctx) {
        // Default: no post-damage effect.
    }
}
