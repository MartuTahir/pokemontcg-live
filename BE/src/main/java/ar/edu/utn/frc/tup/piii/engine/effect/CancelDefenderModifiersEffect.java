package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.WeaknessResistanceCancelledEvent;

/**
 * Cancel-modifier strategy (RF-01c step 5) that nullifies the defender's
 * damage-affecting modifiers for the current attack only. Covers XY1 attacks
 * whose text reads "This attack's damage isn't affected by Weakness / Resistance
 * / any other effects on your opponent's Active Pokémon" (#469) — Dugtrio's
 * "Rock Tumble" (Resistance, xy1-59) and Greninja's "Mist Slash" (all, xy1-41)
 * being the canonical cases.
 *
 * <p>Runs before {@code CalculateDamageHandler} (step 6), setting flags on the
 * {@link AttackContext} that the damage step then honours. {@code cancelAll}
 * (the "any other effects" wording) suppresses Weakness, Resistance and the
 * defender's Tool reduction at once; the narrower flags only cancel their own
 * modifier.</p>
 */
public final class CancelDefenderModifiersEffect implements AttackEffectStrategy {

    private final boolean cancelWeakness;
    private final boolean cancelResistance;
    private final boolean cancelAll;
    private final MatchEventPublisher events;

    public CancelDefenderModifiersEffect(boolean cancelWeakness, boolean cancelResistance,
                                          boolean cancelAll) {
        this(cancelWeakness, cancelResistance, cancelAll, null);
    }

    public CancelDefenderModifiersEffect(boolean cancelWeakness, boolean cancelResistance,
                                         boolean cancelAll, MatchEventPublisher events) {
        this.cancelWeakness = cancelWeakness;
        this.cancelResistance = cancelResistance;
        this.cancelAll = cancelAll;
        this.events = events;
    }

    @Override
    public void applyCancelModifiers(AttackContext ctx) {
        if (cancelAll) {
            ctx.setAllDefenderEffectsCancelled(true);
            if (events != null) {
                events.publish(new WeaknessResistanceCancelledEvent(
                        ctx.getAttackerOwner(), ctx.getAttack().getName(), ctx.getDefender().getCard(),
                        true, true, true));
            }
            return;
        }
        if (cancelWeakness) {
            ctx.setWeaknessCancelled(true);
        }
        if (cancelResistance) {
            ctx.setResistanceCancelled(true);
        }
        if (events != null && (cancelWeakness || cancelResistance)) {
            events.publish(new WeaknessResistanceCancelledEvent(
                    ctx.getAttackerOwner(), ctx.getAttack().getName(), ctx.getDefender().getCard(),
                    cancelWeakness, cancelResistance, false));
        }
    }
}
