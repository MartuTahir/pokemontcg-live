package ar.edu.utn.frc.tup.piii.engine.effect;

/**
 * Where the cards found by a deck search effect are placed (#464).
 */
public enum SearchDestination {

    /** Cards go to the searching player's hand (Sylveon Magical Ribbon, Diancie Sparkling Wish). */
    HAND,

    /**
     * Cards are placed directly onto the searching player's Bench as new Basic
     * Pokémon (Frogadier Water Duplicates). Slots are filled left-to-right; if
     * the Bench is full the effect is capped silently.
     */
    BENCH,

    /**
     * Cards (basic Energy) are attached to any of the searching player's Pokémon
     * in any distribution the player chooses (Xerneas Geomancy). The
     * {@code DeckSearchResultAction.attachTargets} list provides the 1-to-1
     * pairing of energy → target Pokémon slot.
     */
    ATTACH_TO_ANY,

    /**
     * The first selected card is removed from the deck and used to evolve a Pokémon
     * in-place at the slot stored in {@code GameState.pendingTriggerSource}.
     * Used by activated abilities such as Inkay's Upside-Down Evolution (#505).
     */
    EVOLVE_FROM_DECK
}
