package ar.edu.utn.frc.tup.piii.decks.validation;

/**
 * The deck-construction rules enforced by the {@link DeckValidator} (RF-04,
 * mirrored from docs/game-rules.md). Each constant is a machine-readable code
 * for a single rule, so a {@link DeckRuleViolation} can be matched on the rule
 * that failed rather than on a free-text message.
 */
public enum DeckRule {

    /** The deck must contain exactly 60 cards. */
    SIZE_60,

    /**
     * At most 4 copies of any single card name, with the sole exception of
     * basic Energy ({@code ENERGIA_BASICA}), which has no copy limit.
     */
    MAX_COPIES_PER_NAME,

    /** The deck must contain at least 1 basic Pokémon ({@code POKEMON_BASICO}). */
    MIN_ONE_BASIC
}
