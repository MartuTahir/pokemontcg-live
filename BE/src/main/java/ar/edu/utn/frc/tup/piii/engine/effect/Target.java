package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;

/**
 * Logical target of an {@link AttackEffectStrategy}, resolved against the
 * {@link AttackContext} at execution time. Each value names a role in the
 * attack pipeline rather than a concrete {@code CardInPlay}, so leaves like
 * {@link ApplyConditionEffect} can be parameterised once and reused across
 * every attack that hits the same role.
 *
 * <p>Only the values needed by #459 (refactor of the status-condition family)
 * are declared today. The remaining roles in the audit of XY1
 * ({@code OWN_ACTIVE}, {@code OWN_BENCH}, {@code OWN_ALL}, {@code OPP_BENCH},
 * ...) will be added by the children of #458 as their families land.</p>
 */
public enum Target {
    /** Opposing Active Pokémon (the one receiving the attack). */
    DEFENDER,

    /** Attacking Active Pokémon (the one performing the attack). */
    ATTACKER,

    /** Both Active Pokémon at once. */
    BOTH_ACTIVE
}
