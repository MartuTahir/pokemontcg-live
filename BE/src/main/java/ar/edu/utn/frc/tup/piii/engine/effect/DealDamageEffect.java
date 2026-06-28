package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.BenchDamagedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.RecoilAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) that deals a fixed amount of direct
 * damage to a logical {@link Target} — independent of the normal
 * Weakness/Resistance pipeline (#463).
 *
 * <p>Covers three XY1 sub-families:</p>
 * <ul>
 *   <li><b>Recoil</b> ({@link Target#ATTACKER}): the attacking Pokémon hurts
 *       itself (e.g. "Wood Hammer — this Pokémon does 10 damage to itself").
 *       Routed through {@code additionalAttackerDamage} so the existing
 *       {@code DefaultAttackProcessor} path applies it without duplication;
 *       emits a {@code RECOIL_APPLIED} event for the log (#501).</li>
 *   <li><b>Own-bench splash</b> ({@link Target#OWN_BENCH}): damage lands on
 *       every non-null slot of the attacker's Bench simultaneously
 *       (e.g. "Earthquake — does 10 to each of your Benched Pokémon"). One
 *       {@code BENCH_DAMAGED} event per slot hit.</li>
 *   <li><b>Opp-bench splash</b> ({@link Target#OPP_BENCH}): same, targeting
 *       every non-null slot of the opponent's Bench. One event per slot.</li>
 * </ul>
 *
 * <p>Bench KOs produced by this effect are captured by the
 * {@code DefaultKnockoutResolver} that runs in {@code DefaultAttackProcessor}
 * after the pipeline completes — no extra resolver call is needed (#463).</p>
 *
 * <p>Damage is always in HP (multiples of 10); counters = {@code amount / 10}.</p>
 */
public final class DealDamageEffect implements AttackEffectStrategy {

    private static final int HP_PER_COUNTER = 10;

    private final MatchEventPublisher events;
    private final Target target;
    private final int amount;

    public DealDamageEffect(MatchEventPublisher events, Target target, int amount) {
        if (events == null) {
            throw new IllegalArgumentException("events must not be null");
        }
        if (target == Target.DEFENDER || target == Target.BOTH_ACTIVE) {
            throw new IllegalArgumentException(
                    "DealDamageEffect does not support target " + target
                            + "; defender damage belongs to the main pipeline.");
        }
        if (amount <= 0 || amount % HP_PER_COUNTER != 0) {
            throw new IllegalArgumentException(
                    "amount must be a positive multiple of 10, got: " + amount);
        }
        this.events = events;
        this.target = target;
        this.amount = amount;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        switch (target) {
            case ATTACKER -> {
                ctx.setAdditionalAttackerDamage(ctx.getAdditionalAttackerDamage() + amount);
                CardInPlay attacker = ctx.getAttacker();
                events.publish(new RecoilAppliedEvent(
                        ctx.getAttackerOwner(),
                        attacker == null ? null : attacker.getCard(),
                        amount));
            }
            case OWN_BENCH -> applyToBench(ctx, ctx.getAttackerBench());
            case OPP_BENCH -> applyToBench(ctx, ctx.getOppBench());
            default -> throw new IllegalStateException("Unhandled target: " + target);
        }
    }

    private void applyToBench(AttackContext ctx, List<CardInPlay> bench) {
        int counters = amount / HP_PER_COUNTER;
        for (CardInPlay slot : bench) {
            if (slot != null) {
                slot.setDamageCounters(slot.getDamageCounters() + counters);
                events.publish(new BenchDamagedEvent(
                        ctx.getAttackerOwner(), slot.getCard(), amount));
            }
        }
    }
}
