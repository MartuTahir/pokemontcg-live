package ar.edu.utn.frc.tup.piii.engine.model.status;

/**
 * Special conditions that can affect a Pokémon in play (RF-01e).
 *
 * <p>Compatibility rules (RF-01e): {@link #DORMIDO}, {@link #CONFUNDIDO} and
 * {@link #PARALIZADO} are mutually exclusive; {@link #QUEMADO} and
 * {@link #ENVENENADO} are independent and may coexist with any other.</p>
 *
 * <p>Fixed between-turns processing order (RF-01e):
 * {@code ENVENENADO -> QUEMADO -> DORMIDO -> PARALIZADO}.</p>
 */
public enum StatusCondition {

    /** Cannot attack or retreat; coin flip between turns to wake up. */
    DORMIDO,

    /** Between turns, tails inflicts 2 damage counters. */
    QUEMADO,

    /** On attack, tails makes the attack fail and the attacker takes 3 damage counters. */
    CONFUNDIDO,

    /** Cannot attack or retreat; cured automatically at the end of the turn it was applied. */
    PARALIZADO,

    /** Between turns, places 1 damage counter automatically (no coin flip). */
    ENVENENADO
}
