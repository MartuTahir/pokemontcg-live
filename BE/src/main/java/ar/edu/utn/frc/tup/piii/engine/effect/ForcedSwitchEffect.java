package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;

/**
 * Post-damage effect for Whirlwind / Fling Away (XY1, #464 Cat. B).
 *
 * <p>Signals that the defending player must swap their Active Pokémon with one
 * of their Benched Pokémon after the attack resolves. The actual swap is
 * deferred to the game-flow layer: this effect only sets the flag in the
 * {@link AttackContext}; {@code DefaultAttackProcessor} reads it and stores
 * {@code pendingForcedSwitch} on the {@code GameState}, which then drives
 * the {@link ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase#AWAIT_FORCED_SWITCH}
 * pause.</p>
 *
 * <p>The flag is only raised when the opponent has at least one non-null Bench
 * entry — if their Bench is empty there is nobody to switch in, so the effect
 * becomes a no-op (consistent with the printed ruling: "your opponent switches
 * their Active Pokémon with 1 of their Benched Pokémon" requires a Bench).</p>
 */
public final class ForcedSwitchEffect implements AttackEffectStrategy {

    @Override
    public void applyPostDamage(AttackContext ctx) {
        boolean oppHasBench = ctx.getOppBench().stream().anyMatch(c -> c != null);
        if (oppHasBench) {
            ctx.setNeedsForcedSwitch(true);
        }
    }
}
