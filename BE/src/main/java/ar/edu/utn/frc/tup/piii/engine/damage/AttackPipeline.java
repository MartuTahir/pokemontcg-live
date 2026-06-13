package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import java.util.List;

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
@FunctionalInterface
public interface AttackPipeline {

    /**
     * Runs the full RF-01c resolution chain and returns the resulting
     * {@link AttackContext}, so callers can read both the defender damage and
     * the attacker self-damage (RF-01c step 2). The given {@code selectedTargets}
     * (#101) are copied into the context for the attack's effect step.
     *
     * @param attacker        the active Pokémon performing the attack
     * @param defender        the opposing active Pokémon receiving the attack
     * @param attack          the attack definition being executed
     * @param selectedTargets the targets the player declared for the attack's
     *                        effect text (empty when the attack asks for none)
     * @param activeStadium   the Stadium currently on the shared field, or
     *                        {@code null} when none is in play (#119)
     * @return the resolved context (its {@code aborted} flag reflects a
     *         short-circuited chain)
     */
    AttackContext resolveContext(
            CardInPlay attacker, CardInPlay defender, Attack attack,
            List<TargetRef> selectedTargets, StadiumInPlay activeStadium);

    /**
     * Convenience entry point returning only the defender damage in HP (multiple
     * of 10, RF-01c); {@code 0} when the chain aborted. Delegates to
     * {@link #resolveContext} with no selected targets and no Stadium.
     *
     * @param attacker the active Pokémon performing the attack
     * @param defender the opposing active Pokémon receiving the attack
     * @param attack   the attack definition being executed
     * @return the final defender damage to apply, in HP
     */
    default int resolve(CardInPlay attacker, CardInPlay defender, Attack attack) {
        AttackContext ctx = resolveContext(attacker, defender, attack, List.of(), null);
        return ctx.isAborted() ? 0 : ctx.getDamage();
    }
}
