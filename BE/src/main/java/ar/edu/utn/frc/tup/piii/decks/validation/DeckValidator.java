package ar.edu.utn.frc.tup.piii.decks.validation;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Validates a {@link DeckComposition} against the deck-construction rules of
 * RF-04 (mirrored in docs/game-rules.md). Pure domain logic: no Spring, no JPA,
 * no transport — callers map their own model into a {@link DeckComposition}
 * first.
 *
 * <p>The four rules enforced ({@link DeckRule}):</p>
 * <ol>
 *   <li>{@link DeckRule#SIZE_60} — exactly 60 cards.</li>
 *   <li>{@link DeckRule#MAX_COPIES_PER_NAME} — at most 4 copies of any one card
 *       name, except basic Energy ({@code ENERGIA_BASICA}), which is unlimited.</li>
 *   <li>{@link DeckRule#MAX_ONE_AS_TACTICO} — at most 1 AS TÁCTICO card in the
 *       whole deck (never fires for xy1, which has none, but enforced anyway).</li>
 *   <li>{@link DeckRule#MIN_ONE_BASIC} — at least 1 basic Pokémon.</li>
 * </ol>
 *
 * <p>Validation does not stop at the first failure: every broken rule is
 * collected so the deck builder can show all problems at once (RNF-06).</p>
 */
public class DeckValidator {

    /** Required total number of cards in a legal deck. */
    static final int REQUIRED_DECK_SIZE = 60;

    /** Maximum copies of a single card name (basic Energy excepted). */
    static final int MAX_COPIES_PER_NAME = 4;

    /** Maximum AS TÁCTICO cards allowed in the whole deck. */
    static final int MAX_AS_TACTICO = 1;

    /**
     * Validates a deck composition against all four deck-construction rules.
     *
     * @param deck the deck to validate; must not be {@code null}
     * @return a {@link DeckValidationResult} that is valid when no rule is
     *         broken, otherwise carries every violation found
     */
    public DeckValidationResult validate(DeckComposition deck) {
        List<DeckRuleViolation> violations = new ArrayList<>();

        checkSize(deck, violations);
        checkCopiesPerName(deck, violations);
        checkAsTactico(deck, violations);
        checkAtLeastOneBasic(deck, violations);

        return violations.isEmpty()
                ? DeckValidationResult.passed()
                : DeckValidationResult.failed(violations);
    }

    /** Rule 1: the deck must contain exactly 60 cards. */
    private void checkSize(DeckComposition deck, List<DeckRuleViolation> violations) {
        int total = deck.totalCards();
        if (total != REQUIRED_DECK_SIZE) {
            violations.add(new DeckRuleViolation(DeckRule.SIZE_60,
                    "El mazo debe tener exactamente %d cartas (tiene %d)."
                            .formatted(REQUIRED_DECK_SIZE, total)));
        }
    }

    /**
     * Rule 2: at most {@value #MAX_COPIES_PER_NAME} copies of any one card name.
     * Basic Energy is exempt (unlimited copies). Copies are counted by name
     * (not by card id), summed across every line that shares the name.
     */
    private void checkCopiesPerName(DeckComposition deck, List<DeckRuleViolation> violations) {
        Map<String, Integer> copiesByName = deck.lines().stream()
                .filter(line -> line.type() != CardType.ENERGIA_BASICA)
                .collect(Collectors.groupingBy(DeckLine::cardName,
                        Collectors.summingInt(DeckLine::quantity)));

        copiesByName.entrySet().stream()
                .filter(entry -> entry.getValue() > MAX_COPIES_PER_NAME)
                .forEach(entry -> violations.add(new DeckRuleViolation(DeckRule.MAX_COPIES_PER_NAME,
                        "La carta '%s' supera el máximo de %d copias (tiene %d)."
                                .formatted(entry.getKey(), MAX_COPIES_PER_NAME, entry.getValue()))));
    }

    /** Rule 3: at most one AS TÁCTICO card in the whole deck. */
    private void checkAsTactico(DeckComposition deck, List<DeckRuleViolation> violations) {
        int asTactico = deck.lines().stream()
                .filter(line -> line.type() == CardType.ENTRENADOR_AS_TACTICO)
                .mapToInt(DeckLine::quantity)
                .sum();

        if (asTactico > MAX_AS_TACTICO) {
            violations.add(new DeckRuleViolation(DeckRule.MAX_ONE_AS_TACTICO,
                    "El mazo solo puede tener %d carta de AS TÁCTICO (tiene %d)."
                            .formatted(MAX_AS_TACTICO, asTactico)));
        }
    }

    /** Rule 4: the deck must contain at least one basic Pokémon. */
    private void checkAtLeastOneBasic(DeckComposition deck, List<DeckRuleViolation> violations) {
        boolean hasBasic = deck.lines().stream()
                .anyMatch(line -> line.type() == CardType.POKEMON_BASICO && line.quantity() > 0);

        if (!hasBasic) {
            violations.add(new DeckRuleViolation(DeckRule.MIN_ONE_BASIC,
                    "El mazo debe incluir al menos 1 Pokémon Básico."));
        }
    }
}
