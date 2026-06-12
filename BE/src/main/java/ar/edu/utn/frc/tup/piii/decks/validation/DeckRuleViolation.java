package ar.edu.utn.frc.tup.piii.decks.validation;

/**
 * A single deck rule that a {@link DeckComposition} failed, paired with a
 * human-readable, actionable message.
 *
 * <p>The {@link DeckRule} lets callers react programmatically (e.g. the live
 * deck-builder UI in #72 highlighting the offending rule); the {@code message}
 * is the text shown to the user, satisfying the "actionable error messages"
 * requirement (RNF-06).</p>
 *
 * @param rule    the rule that was violated
 * @param message a human-readable explanation of the violation
 */
public record DeckRuleViolation(DeckRule rule, String message) {
}
