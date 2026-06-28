package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyMovedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) that moves one already-attached Energy
 * from an Active Pokémon to one of that same side's Benched Pokémon — the
 * "Move an Energy" sub-family of the ATTACH_ENERGY audit (#467). Two XY1 attacks
 * use it:
 *
 * <ul>
 *   <li>{@link Side#OWN} — Yveltal-EX "Y Cyclone" (xy1-79, xy1-144):
 *       "Move an Energy from this Pokémon to 1 of your Benched Pokémon."</li>
 *   <li>{@link Side#OPPONENT} — Grumpig "Tricky Steps" (xy1-50):
 *       "You may move an Energy attached to your opponent's Active Pokémon to 1
 *       of your opponent's Benched Pokémon."</li>
 * </ul>
 *
 * <p>Both XY1 cases move within a single side (Active -> Bench of that side), so
 * the leaf is parameterised by which {@link Side} owns both ends. The destination
 * Bench slot is the first Bench {@link TargetRef} in
 * {@link AttackContext#getSelectedTargets()}; how that target reaches the engine
 * (the interactive picker) is #464's concern — this leaf only consumes the
 * already-declared selection.</p>
 *
 * <p>Which Energy to move when several are attached is likewise a player choice
 * (#464); absent that, the first attached Energy is moved
 * ({@link EnergyTransfer#detachFirstEnergy}). The move is a no-op — leaving the
 * board untouched — when there is no valid destination (no Bench target chosen,
 * an empty slot, or an out-of-range index) or when the source has no Energy.
 * Tricky Steps' "you may" decline maps onto the no-destination no-op.</p>
 *
 * <p>The destination is resolved <em>before</em> any Energy is detached, so a
 * failed resolution can never strand an Energy off the board.</p>
 */
public final class MoveEnergyEffect implements AttackEffectStrategy {

    /** Which side owns both the source Active Pokémon and the destination Bench. */
    public enum Side {
        /** The attacker's own side (Y Cyclone). */
        OWN,
        /** The opponent's side (Tricky Steps). */
        OPPONENT
    }

    private final Side side;
    private final MatchEventPublisher events;

    public MoveEnergyEffect(Side side) {
        this(side, null);
    }

    public MoveEnergyEffect(Side side, MatchEventPublisher events) {
        this.side = side;
        this.events = events;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        CardInPlay source = side == Side.OWN ? ctx.getAttacker() : ctx.getDefender();
        List<CardInPlay> bench = side == Side.OWN ? ctx.getAttackerBench() : ctx.getOppBench();
        if (source == null || bench == null) {
            return;
        }
        CardInPlay destination = resolveBenchTarget(bench, ctx.getSelectedTargets());
        if (destination == null) {
            return;
        }
        EnergyTransfer.detachFirstEnergy(source)
                .ifPresent(energy -> moveAndEmit(ctx, source, destination, energy));
    }

    private void moveAndEmit(AttackContext ctx, CardInPlay source, CardInPlay destination, Card energy) {
        EnergyTransfer.attach(destination, energy);
        if (events != null) {
            events.publish(new EnergyMovedEvent(
                    ctx.getAttackerOwner(), source.getCard(), destination.getCard(),
                    energy.getElementType() == null ? null : energy.getElementType().name()));
        }
    }

    /**
     * Resolves the first Bench slot declared in the selections to a live
     * {@link CardInPlay} on the given bench.
     *
     * @return the chosen Benched Pokémon, or {@code null} when no selection
     *         addresses a valid, occupied Bench slot
     */
    private static CardInPlay resolveBenchTarget(List<CardInPlay> bench, List<TargetRef> selections) {
        if (selections == null) {
            return null;
        }
        for (TargetRef ref : selections) {
            if (ref == null) {
                continue;
            }
            BoardPosition position = ref.position();
            if (position == null || position.slot() != BoardPosition.Slot.BENCH) {
                continue;
            }
            int index = position.benchIndex();
            if (index >= 0 && index < bench.size()) {
                CardInPlay slot = bench.get(index);
                if (slot != null) {
                    return slot;
                }
            }
        }
        return null;
    }
}
