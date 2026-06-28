package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyMovedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) for attacks that move one Energy card
 * from the attacking Active Pokémon to a chosen Benched Pokémon on the
 * attacker's own side (Cat. A interactive, #464).
 *
 * <p>XY1 representative: Dedenne "Entrainment" — "Move an Energy card
 * attached to your Active Pokémon to 1 of your Benched Pokémon." The
 * destination bench slot is declared in {@code ctx.selectedTargets[0]}. The
 * first energy on the attacker is moved; if no energy is attached, or the
 * destination does not resolve, the effect is silently skipped.</p>
 */
public final class MoveOwnEnergyEffect implements AttackEffectStrategy {

    private final MatchEventPublisher events;

    public MoveOwnEnergyEffect() {
        this(null);
    }

    public MoveOwnEnergyEffect(MatchEventPublisher events) {
        this.events = events;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        List<TargetRef> targets = ctx.getSelectedTargets();
        if (targets.isEmpty()) {
            return;
        }
        List<Card> activeEnergies = ctx.getAttacker().getAttachedEnergies();
        if (activeEnergies.isEmpty()) {
            return;
        }
        CardInPlay destination = resolveOwnBench(targets.get(0), ctx);
        if (destination == null) {
            return;
        }
        Card energy = activeEnergies.remove(0);
        destination.getAttachedEnergies().add(energy);
        if (events != null) {
            events.publish(new EnergyMovedEvent(
                    ctx.getAttackerOwner(), ctx.getAttacker().getCard(), destination.getCard(),
                    energy.getElementType() == null ? null : energy.getElementType().name()));
        }
    }

    private static CardInPlay resolveOwnBench(TargetRef ref, AttackContext ctx) {
        int idx = ref.position().benchIndex();
        List<CardInPlay> bench = ctx.getAttackerBench();
        return (idx >= 0 && idx < bench.size()) ? bench.get(idx) : null;
    }
}
