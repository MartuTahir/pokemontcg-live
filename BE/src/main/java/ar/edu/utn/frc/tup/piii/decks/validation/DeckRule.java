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

    /**
     * At most 1 AS TÁCTICO card ({@code ENTRENADOR_AS_TACTICO}) in the whole
     * deck. Never triggers for the xy1 set (it has no AS TÁCTICO cards) but is
     * enforced as part of the contract.
     */
    MAX_ONE_AS_TACTICO,

    /** The deck must contain at least 1 basic Pokémon ({@code POKEMON_BASICO}). */
    MIN_ONE_BASIC
}
