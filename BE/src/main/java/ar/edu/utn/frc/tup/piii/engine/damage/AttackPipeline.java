package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;

/**
 * Chain of Responsibility (RNF-04) that resolves an attack through the seven
 * steps of RF-01c, in order. Implementations assemble the chain of internal
 * {@code AttackHandler}s — defined alongside the implementation — and expose
 * only this single entry point, so callers stay decoupled from the chain
 * (Open/Closed: new steps are added by registering a new handler).
 *
 * <p>The {@link DamageCalculator} depends on this abstraction (DIP). Coverage
 * target ≥ 80% (architecture.md).</p>
 */
public interface AttackPipeline {

    /**
     * Runs the full RF-01c resolution chain and returns the resulting
     * {@link AttackContext}, so callers can read both the defender damage and
     * the attacker self-damage (RF-01c step 2).
     *
     * <p>Inputs travel as an immutable {@link AttackContextInputs} bundle
     * (#486) so call sites name only the fields they care about; unset fields
     * fall back to the bundle's defaults (empty lists, {@code null} player
     * states) and behave like the original positional contract.</p>
     *
     * @param inputs the named inputs the pipeline needs to seed the context
     * @return the resolved context (its {@code aborted} flag reflects a
     *         short-circuited chain)
     */
    AttackContext resolveContext(AttackContextInputs inputs);

    /**
     * Convenience entry point returning only the defender damage in HP (multiple
     * of 10, RF-01c); {@code 0} when the chain aborted. Delegates to
     * {@link #resolveContext} with attacker, defender and attack set and every
     * other field falling back to the {@link AttackContextInputs} defaults.
     *
     * @param attacker the active Pokémon performing the attack
     * @param defender the opposing active Pokémon receiving the attack
     * @param attack   the attack definition being executed
     * @return the final defender damage to apply, in HP
     */
    default int resolve(CardInPlay attacker, CardInPlay defender, Attack attack) {
        AttackContext ctx = resolveContext(AttackContextInputs.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .build());
        return ctx.isAborted() ? 0 : ctx.getDamage();
    }
}
