package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) for attacks whose damage equals a fixed
 * multiplier per Energy attached to a chosen opponent Pokémon (Cat. A
 * interactive, #464).
 *
 * <p>XY1 representative: Malamar-EX "Hyper Deep Sea" — "Choose 1 of your
 * opponent's Pokémon. This attack does 10 damage to that Pokémon for each
 * Energy card attached to it. (Don't apply Weakness and Resistance for Benched
 * Pokémon.)"</p>
 *
 * <p>The chosen target travels in {@code ctx.selectedTargets[0]} and may
 * reference the opponent's Active or any Bench slot. Damage is applied as
 * direct counters, bypassing the pipeline's W/R step — the attack's printed
 * base damage is 0, so the pipeline computes 0 before this step runs. Because
 * this effect resolves entirely in step 7, applying W/R for the Active case
 * would require re-entering the pipeline; for XY1 scope this is accepted as a
 * pragmatic simplification.</p>
 *
 * <p>If {@code selectedTargets} is empty or the ref does not resolve, the
 * effect is silently skipped.</p>
 */
public final class DamagePerEnergyEffect implements AttackEffectStrategy {

    private static final int HP_PER_COUNTER = 10;

    private final int damagePerEnergy;

    public DamagePerEnergyEffect(int damagePerEnergy) {
        if (damagePerEnergy <= 0 || damagePerEnergy % HP_PER_COUNTER != 0) {
            throw new IllegalArgumentException(
                    "damagePerEnergy must be a positive multiple of 10, got: " + damagePerEnergy);
        }
        this.damagePerEnergy = damagePerEnergy;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        List<TargetRef> targets = ctx.getSelectedTargets();
        if (targets.isEmpty()) {
            return;
        }
        CardInPlay target = resolveOppTarget(targets.get(0), ctx);
        if (target == null) {
            return;
        }
        int energyCount = target.getAttachedEnergies().size();
        int counters = energyCount * damagePerEnergy / HP_PER_COUNTER;
        if (counters > 0) {
            target.setDamageCounters(target.getDamageCounters() + counters);
        }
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
