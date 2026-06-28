package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.DamageCountersMovedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) for attacks that move damage counters
 * between the opponent's Pokémon (Cat. A interactive, #464).
 *
 * <p>XY1 representative: Gengar-EX "Dark Corridor" — "Move 1 damage counter
 * from 1 of your opponent's Pokémon to another of your opponent's Pokémon.
 * (Don't apply Weakness and Resistance for Benched Pokémon.)"</p>
 *
 * <p>The attacker declares two targets: the source in
 * {@code ctx.selectedTargets[0]} and the destination in
 * {@code ctx.selectedTargets[1]}, both on the opponent's side (Active or
 * Bench). If the source has fewer counters than {@code count}, every available
 * counter is moved (the effect never throws). If fewer than 2 target refs are
 * present, or source/destination are the same slot, the effect is silently
 * skipped — and no event is published (#501).</p>
 */
public final class DamageCounterMoveEffect implements AttackEffectStrategy {

    private final MatchEventPublisher events;
    private final int count;

    public DamageCounterMoveEffect(MatchEventPublisher events, int count) {
        if (events == null) {
            throw new IllegalArgumentException("events must not be null");
        }
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive, got: " + count);
        }
        this.events = events;
        this.count = count;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        List<TargetRef> targets = ctx.getSelectedTargets();
        if (targets.size() < 2) {
            return;
        }
        CardInPlay source = resolveOppTarget(targets.get(0), ctx);
        CardInPlay destination = resolveOppTarget(targets.get(1), ctx);
        if (source == null || destination == null || source == destination) {
            return;
        }
        int moved = Math.min(source.getDamageCounters(), count);
        if (moved == 0) {
            return;
        }
        source.setDamageCounters(source.getDamageCounters() - moved);
        destination.setDamageCounters(destination.getDamageCounters() + moved);
        events.publish(new DamageCountersMovedEvent(
                ctx.getAttackerOwner(), source.getCard(), destination.getCard(), moved));
    }

    private static CardInPlay resolveOppTarget(TargetRef ref, AttackContext ctx) {
        return switch (ref.position().slot()) {
            case ACTIVE -> ctx.getDefender();
            case BENCH -> {
                int idx = ref.position().benchIndex();
                List<CardInPlay> bench = ctx.getOppBench();
                yield (idx >= 0 && idx < bench.size()) ? bench.get(idx) : null;
            }
        };
    }
}
