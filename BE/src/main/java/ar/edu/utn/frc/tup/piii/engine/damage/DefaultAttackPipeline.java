package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Default {@link AttackPipeline} (RF-01c, Chain of Responsibility, RNF-04).
 *
 * <p>Runs the ordered handlers over a fresh {@link AttackContext}, stopping as
 * soon as a handler aborts the chain (e.g. step 1 when the energy cost is not
 * met). An aborted attack deals no damage; otherwise the damage computed by the
 * chain (step 6) is returned. The handler list is supplied in order via the
 * constructor, so adding or reordering steps never touches this class
 * (Open/Closed).</p>
 */
public class DefaultAttackPipeline implements AttackPipeline {

    private final List<AttackHandler> handlers;

    public DefaultAttackPipeline(List<AttackHandler> handlers) {
        this.handlers = List.copyOf(handlers);
    }

    @Override
    public AttackContext resolveContext(
            CardInPlay attacker, CardInPlay defender, Attack attack,
            List<TargetRef> selectedTargets, StadiumInPlay activeStadium,
            Player attackerOwner, List<CardInPlay> attackerBench,
            List<CardInPlay> oppBench, Deque<Card> attackerDeck, List<Card> attackerHand) {
        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .selectedTargets(selectedTargets)
                .activeStadium(activeStadium)
                .attackerOwner(attackerOwner)
                .attackerBench(attackerBench == null ? new ArrayList<>() : new ArrayList<>(attackerBench))
                .oppBench(oppBench == null ? new ArrayList<>() : new ArrayList<>(oppBench))
                // Deck and hand travel as LIVE references (no copy): DrawCardsEffect
                // mutates them structurally and the change must reach the real PlayerState.
                .attackerDeck(attackerDeck == null ? new ArrayDeque<>() : attackerDeck)
                .attackerHand(attackerHand == null ? new ArrayList<>() : attackerHand)
                .build();

        for (AttackHandler handler : handlers) {
            if (ctx.isAborted()) {
                break;
            }
            handler.handle(ctx);
        }

        return ctx;
    }
}
