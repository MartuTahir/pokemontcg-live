package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import java.util.Deque;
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
     * @param attackerOwner   the player performing the attack, used by leaves
     *                        that publish per-owner events (#460); may be
     *                        {@code null} when no leaf needs it
     * @param attackerBench   live reference to the attacker's bench, used by
     *                        leaves whose target spans Benched Pokémon (#460,
     *                        #463); an empty list when no leaf needs it
     * @param oppBench        live bench slots of the defender (null = empty slot),
     *                        needed by bench-targeting post-damage effects (#463)
     * @param attackerDeck    live reference to the attacker's deck (top first),
     *                        used by draw leaves that move cards to the hand (#461)
     * @param attackerHand    live reference to the attacker's hand, where draw
     *                        leaves deposit the drawn cards (#461)
     * @return the resolved context (its {@code aborted} flag reflects a
     *         short-circuited chain)
     */
    AttackContext resolveContext(
            CardInPlay attacker, CardInPlay defender, Attack attack,
            List<TargetRef> selectedTargets, StadiumInPlay activeStadium,
            Player attackerOwner, List<CardInPlay> attackerBench,
            List<CardInPlay> oppBench, Deque<Card> attackerDeck, List<Card> attackerHand);

    /**
     * Convenience entry point returning only the defender damage in HP (multiple
     * of 10, RF-01c); {@code 0} when the chain aborted. Delegates to
     * {@link #resolveContext} with no selected targets, no Stadium and the
     * attacker-side and bench fields unset.
     *
     * @param attacker the active Pokémon performing the attack
     * @param defender the opposing active Pokémon receiving the attack
     * @param attack   the attack definition being executed
     * @return the final defender damage to apply, in HP
     */
    default int resolve(CardInPlay attacker, CardInPlay defender, Attack attack) {
        AttackContext ctx = resolveContext(
                attacker, defender, attack, List.of(), null, null, List.of(), List.of(), null, null);
        return ctx.isAborted() ? 0 : ctx.getDamage();
    }
}
