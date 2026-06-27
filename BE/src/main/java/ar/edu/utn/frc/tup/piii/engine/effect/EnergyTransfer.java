package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import java.util.Collection;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Zone-level Energy primitives shared by the ATTACH_ENERGY attack family (#467):
 * taking an Energy card out of a player's zone, peeking the top of the deck,
 * detaching an Energy from a Pokémon, and attaching one. Every XY1 attach/move
 * attack (Flame Charge, Energy Glide, Gather Energy, Geomancy, Dig Out,
 * Seafaring, Oblivion Wing, Y Cyclone, Tricky Steps) is a composition of these
 * four operations over a {@code source -> destination} pair.
 *
 * <p>The engine has no reusable zone helpers today — every Trainer effect inlines
 * its own {@code iterator().remove()} loop (e.g. {@code ProfessorsLetterEffect},
 * {@code TeamFlareGruntEffect}). This class extracts that duplicated logic so the
 * attack-effect leaves stay declarative. It is intentionally a pure operation
 * over the domain model ({@link Card}, {@link CardInPlay}, {@link PlayerState}'s
 * zone collections) and holds no rule logic: who may attach, where, and how many
 * lives in the strategy that calls it.</p>
 *
 * <p>Mutating methods remove from the source collection in place; the caller owns
 * shuffling the deck afterward (RF: "Shuffle your deck afterward") and emitting
 * any energy-attached event.</p>
 */
public final class EnergyTransfer {

    private EnergyTransfer() {
        // Utility class: no instances.
    }

    /**
     * @param card a card, possibly {@code null}
     * @return {@code true} when the card is an Energy card, basic or special
     */
    public static boolean isEnergy(Card card) {
        return card != null
                && (card.getType() == CardType.ENERGIA_BASICA
                || card.getType() == CardType.ENERGIA_ESPECIAL);
    }

    /**
     * Tests whether a card is a basic Energy of the wanted element. Special
     * energies never match (they carry no single {@link ElementType}); a
     * {@code null} {@code element} matches any basic Energy ("a basic Energy
     * card", as in Wigglytuff's Gather Energy).
     *
     * @param card    a card, possibly {@code null}
     * @param element the wanted element, or {@code null} for any basic Energy
     * @return {@code true} when the card is a matching basic Energy
     */
    public static boolean isBasicEnergy(Card card, ElementType element) {
        return card != null
                && card.getType() == CardType.ENERGIA_BASICA
                && (element == null || card.getElementType() == element);
    }

    /**
     * Removes and returns the first basic Energy matching {@code element} from a
     * player's zone (discard pile or deck). Scans in iteration order and stops at
     * the first match, leaving the rest of the zone untouched.
     *
     * @param zone    the source collection (e.g. discard pile or deck pile);
     *                {@code null} is treated as empty
     * @param element the wanted element, or {@code null} for any basic Energy
     * @return the removed Energy card, or {@link Optional#empty()} when the zone
     *         holds no matching basic Energy
     */
    public static Optional<Card> takeBasicEnergy(Collection<Card> zone, ElementType element) {
        if (zone == null) {
            return Optional.empty();
        }
        for (Iterator<Card> it = zone.iterator(); it.hasNext();) {
            Card card = it.next();
            if (isBasicEnergy(card, element)) {
                it.remove();
                return Optional.of(card);
            }
        }
        return Optional.empty();
    }

    /**
     * Removes and returns the top card of the deck (the draw end). Used by
     * Dig Out (xy1-60), which discards the top card and attaches it only when it
     * turns out to be the wanted Energy; the caller inspects the returned card.
     *
     * @param deck the player's deck pile; {@code null} is treated as empty
     * @return the former top card, or {@link Optional#empty()} for an empty deck
     */
    public static Optional<Card> pollTopCard(Deque<Card> deck) {
        if (deck == null || deck.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(deck.pollFirst());
    }

    /**
     * Detaches and returns the first Energy attached to a Pokémon (basic or
     * special), backing the "Move an Energy" attacks (Y Cyclone, Tricky Steps).
     * Which Energy to move when several are attached is a player selection
     * handled upstream (#464); this primitive moves the first by default.
     *
     * @param from the Pokémon to detach from; {@code null} or a Pokémon with no
     *             attached Energy yields {@link Optional#empty()}
     * @return the detached Energy card, or {@link Optional#empty()}
     */
    public static Optional<Card> detachFirstEnergy(CardInPlay from) {
        if (from == null) {
            return Optional.empty();
        }
        List<Card> energies = from.getAttachedEnergies();
        if (energies == null) {
            return Optional.empty();
        }
        for (Iterator<Card> it = energies.iterator(); it.hasNext();) {
            Card card = it.next();
            if (isEnergy(card)) {
                it.remove();
                return Optional.of(card);
            }
        }
        return Optional.empty();
    }

    /**
     * Attaches an Energy card to a Pokémon in play.
     *
     * @param to     the destination Pokémon; must not be {@code null}
     * @param energy the Energy card to attach; must not be {@code null}
     * @throws NullPointerException if either argument is {@code null}
     */
    public static void attach(CardInPlay to, Card energy) {
        Objects.requireNonNull(to, "destination Pokémon");
        Objects.requireNonNull(energy, "energy card");
        to.getAttachedEnergies().add(energy);
    }
}
