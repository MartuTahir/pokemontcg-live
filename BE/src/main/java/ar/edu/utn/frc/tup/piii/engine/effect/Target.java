package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;

/**
 * Logical target of an {@link AttackEffectStrategy}, resolved against the
 * {@link AttackContext} at execution time. Each value names a role in the
 * attack pipeline rather than a concrete {@code CardInPlay}, so leaves like
 * {@link ApplyConditionEffect} can be parameterised once and reused across
 * every attack that hits the same role.
 *
 * <p>New roles get added by the children of #458 as their families land. Today
 * the enum covers the status-condition family (#459) and the Heal family
 * (#460). Future families will extend it with values like {@code OPP_BENCH}.</p>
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
    OWN_ALL
}
