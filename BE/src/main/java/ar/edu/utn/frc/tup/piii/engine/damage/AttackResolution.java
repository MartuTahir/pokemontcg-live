package ar.edu.utn.frc.tup.piii.engine.damage;

/**
 * Immutable result of resolving an attack through the {@link DamageCalculator}
 * (RF-01c). It exposes only the two numbers the caller (the game-engine facade,
 * #103) needs to apply to the board, hiding the mutable {@code AttackContext}
 * plumbing the pipeline uses internally.
 *
 * @param defenderDamage           damage in HP dealt to the opposing Active
 *                                 (multiple of 10; {@code 0} when the attack was
 *                                 aborted, e.g. energy cost not met)
 * @param additionalAttackerDamage self-damage in HP dealt to the attacker
 *                                 outside the defender flow (RF-01c step 2,
 *                                 Confused self-hit); {@code 0} when none
 * @param needsForcedSwitch        {@code true} when the attack's post-damage
 *                                 effect requires the defending player to switch
 *                                 their Active Pokémon with a Benched one (#464,
 *                                 Whirlwind / Fling Away family)
 */
public record AttackResolution(int defenderDamage, int additionalAttackerDamage,
                               boolean needsForcedSwitch) {

    /** Convenience for attacks that do not trigger a forced switch. */
    public AttackResolution(int defenderDamage, int additionalAttackerDamage) {
        this(defenderDamage, additionalAttackerDamage, false);
    }
}
