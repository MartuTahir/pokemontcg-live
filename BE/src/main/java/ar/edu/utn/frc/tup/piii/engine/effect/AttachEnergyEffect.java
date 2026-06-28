package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyAttachedByEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) that attaches an Energy card taken from
 * one of the attacker's zones onto a Pokémon they own — the "attach from
 * deck/discard" half of the ATTACH_ENERGY audit (#467). The complementary
 * "move an already-attached Energy" half lives in {@link MoveEnergyEffect}.
 *
 * <p>One leaf covers every XY1 attach-from-zone attack; variants differ only in
 * three parameters:</p>
 * <ul>
 *   <li>{@link EnergySource} — deck (search), top of deck, or discard pile;</li>
 *   <li>{@link ElementType} filter — a specific basic Energy, or {@code null}
 *       for "a basic Energy card" of any element (Gather Energy);</li>
 *   <li>{@link AttachDestination} — the attacking Pokémon itself, or the
 *       Pokémon(s) the attacker chose.</li>
 * </ul>
 *
 * <p>For {@link AttachDestination#SELECTED} one Energy is attached per declared
 * {@link TargetRef}, so Geomancy's "Choose 2 of your Benched Pokémon ... attach
 * to that Pokémon" attaches one Energy each. {@link EnergySource#DECK_SEARCH}
 * shuffles the deck once after all attaches ("Shuffle your deck afterward"),
 * using the injected {@link DeckShuffler}.</p>
 *
 * <p>The attacker's zones are read from {@link AttackContext#getAttackerSide()};
 * when it is {@code null} (pipeline invoked without player state, e.g. an
 * isolated unit test) the attach is silently skipped, mirroring
 * {@link DrawCardsEffect} and {@link DiscardEnergyEffect}. When no matching
 * Energy is available the attack simply attaches nothing — it never throws.
 * Attaching is a passive board change (the attached pile travels in each
 * Pokémon's slot), so no event is emitted.</p>
 */
public final class AttachEnergyEffect implements AttackEffectStrategy {

    private final MatchEventPublisher events;
    private final EnergySource source;
    /** {@code null} matches any basic Energy ("a basic Energy card"). */
    private final ElementType energyType;
    private final AttachDestination destination;
    /** Only used (and required) for {@link EnergySource#DECK_SEARCH}. */
    private final DeckShuffler shuffler;

    public AttachEnergyEffect(EnergySource source, ElementType energyType,
                              AttachDestination destination, DeckShuffler shuffler) {
        this(null, source, energyType, destination, shuffler);
    }

    public AttachEnergyEffect(MatchEventPublisher events, EnergySource source, ElementType energyType,
                              AttachDestination destination, DeckShuffler shuffler) {
        if (source == EnergySource.DECK_SEARCH && shuffler == null) {
            throw new IllegalArgumentException("DECK_SEARCH requires a DeckShuffler");
        }
        this.events = events;
        this.source = source;
        this.energyType = energyType;
        this.destination = destination;
        this.shuffler = shuffler;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        PlayerState side = ctx.getAttackerSide();
        if (side == null) {
            return;
        }
        boolean searchedDeck = false;
        for (CardInPlay target : resolveDestinations(ctx, side)) {
            if (target == null) {
                continue;
            }
            switch (source) {
                case DECK_SEARCH -> {
                    EnergyTransfer.takeBasicEnergy(side.getDeckPile(), energyType)
                            .ifPresent(energy -> attachAndEmit(ctx, target, energy, "DECK", "DECK_SEARCH"));
                    searchedDeck = true;
                }
                case DISCARD -> EnergyTransfer.takeBasicEnergy(side.getDiscardPile(), energyType)
                        .ifPresent(energy -> attachAndEmit(ctx, target, energy, "DISCARD", "DISCARD"));
                case DECK_TOP -> EnergyTransfer.pollTopCard(side.getDeckPile()).ifPresent(top -> {
                    if (EnergyTransfer.isBasicEnergy(top, energyType)) {
                        attachAndEmit(ctx, target, top, "DECK_TOP", "DECK_TOP");
                    } else {
                        side.getDiscardPile().add(top);
                    }
                });
            }
        }
        if (searchedDeck) {
            shuffler.shuffle(side.getDeckPile());
        }
    }

    private void attachAndEmit(AttackContext ctx, CardInPlay target, Card energy, String sourceLabel,
                                String destinationLabel) {
        EnergyTransfer.attach(target, energy);
        if (events != null) {
            events.publish(new EnergyAttachedByEffectEvent(
                    ctx.getAttackerOwner(),
                    target.getCard(),
                    energy.getElementType() == null ? null : energy.getElementType().name(),
                    sourceLabel,
                    destinationLabel));
        }
    }

    private List<CardInPlay> resolveDestinations(AttackContext ctx, PlayerState side) {
        if (destination == AttachDestination.SELF) {
            return Collections.singletonList(ctx.getAttacker());
        }
        List<CardInPlay> resolved = new ArrayList<>();
        for (TargetRef ref : ctx.getSelectedTargets()) {
            CardInPlay chosen = resolveOwnTarget(side, ref);
            if (chosen != null) {
                resolved.add(chosen);
            }
        }
        return resolved;
    }

    /**
     * Resolves a declared target to a live Pokémon on the attacker's own side
     * (Active or a Bench slot), or {@code null} when the reference addresses no
     * occupied slot.
     */
    private static CardInPlay resolveOwnTarget(PlayerState side, TargetRef ref) {
        if (ref == null || ref.position() == null) {
            return null;
        }
        BoardPosition position = ref.position();
        if (position.slot() == BoardPosition.Slot.ACTIVE) {
            return side.getActivePokemon();
        }
        List<CardInPlay> bench = side.getBench();
        int index = position.benchIndex();
        if (bench == null || index < 0 || index >= bench.size()) {
            return null;
        }
        return bench.get(index);
    }
}
