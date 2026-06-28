package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;

/**
 * Logical target of an {@link AttackEffectStrategy}, resolved against the
 * {@link AttackContext} at execution time. Each value names a role in the
 * attack pipeline rather than a concrete {@code CardInPlay}, so leaves like
 * {@link ApplyConditionEffect} can be parameterised once and reused across
 * every attack that hits the same role.
 *
 * <p>Values are added incrementally as each effect family lands (#458 children).
 * Status-condition leaves (#459) use {@code DEFENDER}, {@code ATTACKER} and
 * {@code BOTH_ACTIVE}. Heal leaves (#460) add {@code OWN_ACTIVE}, {@code OWN_BENCH}
 * and {@code OWN_ALL}. Direct-damage leaves (#463) add {@code OPP_BENCH}.</p>
 */
public enum Target {
    /** Opposing Active Pokémon (the one receiving the attack). */
    DEFENDER,

    /** Attacking Active Pokémon (the one performing the attack). */
    ATTACKER,

    /** Both Active Pokémon at once. */
    BOTH_ACTIVE,

    /** Attacker's own Active Pokémon — alias used by leaves that target "this Pokémon". */
    OWN_ACTIVE,

    /** Every Benched Pokémon owned by the attacker (mass-targeting, non-interactive). */
    OWN_BENCH,

    /** Attacker's Active plus every Benched Pokémon they own. */
    OWN_ALL,

    /** Every non-null slot on the opponent's Bench (e.g. future all-bench attacks). */
    OPP_BENCH
}
