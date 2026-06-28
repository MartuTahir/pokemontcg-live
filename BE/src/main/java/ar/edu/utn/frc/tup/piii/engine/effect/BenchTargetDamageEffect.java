package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.BenchDamagedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) for attacks that deal a fixed amount of
 * direct damage to a single Pokémon on the opponent's Bench chosen by the
 * attacker before attacking (Cat. A interactive, #464).
 *
 * <p>The chosen bench slot travels in {@code ctx.selectedTargets[0]} as a
 * {@link TargetRef} referencing a {@link BoardPosition.Slot#BENCH} position on
 * the opponent's side. Weakness and Resistance are never applied to Benched
 * Pokémon (XY rulebook §3). The KO resolver in {@code DefaultAttackProcessor}
 * picks up any KO produced here at the end of {@code process()}.</p>
 *
 * <p>If {@code selectedTargets} is empty, the target slot does not resolve to
 * a BENCH position, or the bench index is out of range, the effect is silently
 * skipped — validation belongs to {@code RuleValidator}, not here.</p>
 *
 * <p>XY1 representative: Venusaur-EX "Jungle Hammer" — "This attack does 30
 * damage to 1 of your opponent's Benched Pokémon." Composed with
 * {@link HealEffect} in the registry because Jungle Hammer also heals the
 * attacker. Publishes a {@code BENCH_DAMAGED} event on every actual hit (#501).</p>
 */
public final class BenchTargetDamageEffect implements AttackEffectStrategy {

    private static final int HP_PER_COUNTER = 10;

    private final MatchEventPublisher events;
    private final int amount;

    public BenchTargetDamageEffect(MatchEventPublisher events, int amount) {
        if (events == null) {
            throw new IllegalArgumentException("events must not be null");
        }
        if (amount <= 0 || amount % HP_PER_COUNTER != 0) {
            throw new IllegalArgumentException(
                    "amount must be a positive multiple of 10, got: " + amount);
        }
        this.events = events;
        this.amount = amount;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        List<TargetRef> targets = ctx.getSelectedTargets();
        if (targets.isEmpty()) {
            return;
        }
        CardInPlay target = resolveOppBench(targets.get(0), ctx);
        if (target == null) {
            return;
        }
        target.setDamageCounters(target.getDamageCounters() + amount / HP_PER_COUNTER);
        events.publish(new BenchDamagedEvent(ctx.getAttackerOwner(), target.getCard(), amount));
    }

    private static CardInPlay resolveOppBench(TargetRef ref, AttackContext ctx) {
        if (ref.position().slot() != BoardPosition.Slot.BENCH) {
            return null;
        }
        int idx = ref.position().benchIndex();
        List<CardInPlay> bench = ctx.getOppBench();
        return (idx >= 0 && idx < bench.size()) ? bench.get(idx) : null;
    }
}
