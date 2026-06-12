package ar.edu.utn.frc.tup.piii.services.exceptions;

import ar.edu.utn.frc.tup.piii.decks.validation.DeckRuleViolation;
import java.util.List;
import lombok.Getter;

/**
 * Raised when a {@code POST}/{@code PUT} deck request fails semantic
 * validation: the deck either breaks an RF-04 construction rule or references
 * a card that does not exist in the catalog.
 *
 * <p>Mapped to {@code HTTP 422} by the exception handler, with the full list
 * of violations in the body so the deck-builder UI can highlight every
 * problem at once (RNF-06).</p>
 */
@Getter
public class DeckInvalidException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient List<DeckRuleViolation> violations;

    public DeckInvalidException(List<DeckRuleViolation> violations) {
        super("Deck failed validation with " + violations.size() + " violation(s).");
        this.violations = List.copyOf(violations);
    }
}
