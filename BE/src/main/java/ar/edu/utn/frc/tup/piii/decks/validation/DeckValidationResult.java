package ar.edu.utn.frc.tup.piii.decks.validation;

import java.util.List;

/**
 * Outcome of validating a {@link DeckComposition}: whether the deck is legal
 * and, if not, every rule it broke.
 *
 * <p>All violations are reported together (the validator does not stop at the
 * first failure) so the deck builder can surface the complete list of problems
 * to the user at once (RNF-06).</p>
 *
 * @param valid      {@code true} when {@code violations} is empty
 * @param violations every rule the deck broke; empty when {@code valid}
 */
public record DeckValidationResult(boolean valid, List<DeckRuleViolation> violations) {

    /**
     * @param valid      whether the deck is legal
     * @param violations the rules the deck broke
     */
    public DeckValidationResult {
        violations = violations == null ? List.of() : List.copyOf(violations);
    }

    /**
     * A passing result with no violations.
     *
     * @return a valid result
     */
    public static DeckValidationResult passed() {
        return new DeckValidationResult(true, List.of());
    }

    /**
     * A failing result carrying the rules that were broken.
     *
     * @param violations the violations found; must be non-empty
     * @return an invalid result
     */
    public static DeckValidationResult failed(List<DeckRuleViolation> violations) {
        return new DeckValidationResult(false, violations);
    }
}
