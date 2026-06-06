package ar.edu.utn.frc.tup.piii.decks.validation;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link DeckValidator} — the four RF-04 deck-construction rules.
 *
 * <p>Each rule is exercised both in isolation (the rest of the deck kept legal)
 * and through the all-violations-at-once behaviour. A small builder
 * ({@link Deck}) keeps the 60-card decks readable.</p>
 */
class DeckValidatorTest {

    private final DeckValidator validator = new DeckValidator();

    // --- happy path -------------------------------------------------------

    @Test
    void validDeck_passesWithNoViolations() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 4)
                .line("Wartortle", CardType.POKEMON_FASE_1, 3)
                .trainer("Professor's Letter", 4)
                .basicEnergy("Water Energy", 49)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isTrue();
        assertThat(result.violations()).isEmpty();
    }

    // --- rule 1: exactly 60 cards ----------------------------------------

    @Test
    void deckWithFewerThan60Cards_violatesSizeRule() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 4)
                .basicEnergy("Water Energy", 55)
                .build(); // 59

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isFalse();
        assertThat(result.violations())
                .extracting(DeckRuleViolation::rule)
                .containsExactly(DeckRule.SIZE_60);
        assertThat(result.violations().get(0).message()).contains("59");
    }

    @Test
    void deckWithMoreThan60Cards_violatesSizeRule() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 4)
                .basicEnergy("Water Energy", 57)
                .build(); // 61

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isFalse();
        assertThat(result.violations())
                .extracting(DeckRuleViolation::rule)
                .containsExactly(DeckRule.SIZE_60);
        assertThat(result.violations().get(0).message()).contains("61");
    }

    @Test
    void emptyDeck_violatesSizeAndMinBasic() {
        DeckComposition deck = new DeckComposition(List.of());

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isFalse();
        assertThat(result.violations())
                .extracting(DeckRuleViolation::rule)
                .containsExactlyInAnyOrder(DeckRule.SIZE_60, DeckRule.MIN_ONE_BASIC);
    }

    // --- rule 2: max 4 copies per name -----------------------------------

    @Test
    void fiveCopiesOfTheSameNonEnergyCard_violatesCopyLimit() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 5)
                .basicEnergy("Water Energy", 55)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isFalse();
        assertThat(result.violations())
                .extracting(DeckRuleViolation::rule)
                .containsExactly(DeckRule.MAX_COPIES_PER_NAME);
        assertThat(result.violations().get(0).message()).contains("Squirtle").contains("5");
    }

    @Test
    void exactlyFourCopies_isAllowed() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 4)
                .basicEnergy("Water Energy", 56)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isTrue();
    }

    @Test
    void copiesAreCountedByName_acrossMultipleLines() {
        // Same name split across two lines (e.g. two different card numbers):
        // 3 + 3 = 6 copies of "Squirtle" → over the limit.
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 3)
                .basic("Squirtle", 3)
                .basicEnergy("Water Energy", 54)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isFalse();
        assertThat(result.violations())
                .extracting(DeckRuleViolation::rule)
                .containsExactly(DeckRule.MAX_COPIES_PER_NAME);
        assertThat(result.violations().get(0).message()).contains("6");
    }

    @Test
    void basicEnergy_hasNoCopyLimit() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 4)
                .basicEnergy("Water Energy", 56) // 56 copies of basic Energy is fine
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isTrue();
    }

    @Test
    void specialEnergy_isStillCappedAtFour() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 4)
                .line("Double Colorless Energy", CardType.ENERGIA_ESPECIAL, 5)
                .basicEnergy("Water Energy", 51)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isFalse();
        assertThat(result.violations())
                .extracting(DeckRuleViolation::rule)
                .containsExactly(DeckRule.MAX_COPIES_PER_NAME);
    }

    @Test
    void multipleOverLimitNames_reportOneViolationEach() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 5)
                .line("Wartortle", CardType.POKEMON_FASE_1, 5)
                .basicEnergy("Water Energy", 50)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.violations())
                .filteredOn(v -> v.rule() == DeckRule.MAX_COPIES_PER_NAME)
                .hasSize(2);
    }

    // --- rule 3: max 1 AS TÁCTICO ----------------------------------------

    @Test
    void twoAsTacticoCards_violateTheAsTacticoRule() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 4)
                .line("Computer Search", CardType.ENTRENADOR_AS_TACTICO, 1)
                .line("Dowsing Machine", CardType.ENTRENADOR_AS_TACTICO, 1)
                .basicEnergy("Water Energy", 54)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isFalse();
        assertThat(result.violations())
                .extracting(DeckRuleViolation::rule)
                .containsExactly(DeckRule.MAX_ONE_AS_TACTICO);
        assertThat(result.violations().get(0).message()).contains("2");
    }

    @Test
    void oneAsTactico_isAllowed() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 4)
                .line("Computer Search", CardType.ENTRENADOR_AS_TACTICO, 1)
                .basicEnergy("Water Energy", 55)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isTrue();
    }

    // --- rule 4: at least 1 basic Pokémon --------------------------------

    @Test
    void deckWithoutBasicPokemon_violatesMinBasicRule() {
        DeckComposition deck = Deck.builder()
                .line("Wartortle", CardType.POKEMON_FASE_1, 4)
                .basicEnergy("Water Energy", 56)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isFalse();
        assertThat(result.violations())
                .extracting(DeckRuleViolation::rule)
                .containsExactly(DeckRule.MIN_ONE_BASIC);
    }

    @Test
    void exactlyOneBasicPokemon_satisfiesMinBasicRule() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 1)
                .line("Wartortle", CardType.POKEMON_FASE_1, 3)
                .basicEnergy("Water Energy", 56)
                .build();

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isTrue();
    }

    // --- combined --------------------------------------------------------

    @Test
    void deckBreakingEveryRule_reportsAllViolations() {
        DeckComposition deck = Deck.builder()
                .line("Wartortle", CardType.POKEMON_FASE_1, 5) // copy limit + no basic
                .line("Computer Search", CardType.ENTRENADOR_AS_TACTICO, 2) // as táctico
                .build(); // 7 cards total → size

        DeckValidationResult result = validator.validate(deck);

        assertThat(result.valid()).isFalse();
        assertThat(result.violations())
                .extracting(DeckRuleViolation::rule)
                .containsExactlyInAnyOrder(DeckRule.SIZE_60, DeckRule.MAX_COPIES_PER_NAME,
                        DeckRule.MAX_ONE_AS_TACTICO, DeckRule.MIN_ONE_BASIC);
    }

    // --- result factories & helpers --------------------------------------

    @Test
    void passedFactory_isValidAndEmpty() {
        DeckValidationResult result = DeckValidationResult.passed();

        assertThat(result.valid()).isTrue();
        assertThat(result.violations()).isEmpty();
    }

    @Test
    void composition_totalCards_sumsEveryLineQuantity() {
        DeckComposition deck = Deck.builder()
                .basic("Squirtle", 4)
                .basicEnergy("Water Energy", 10)
                .build();

        assertThat(deck.totalCards()).isEqualTo(14);
    }

    /** Minimal fluent builder to keep 60-card decks readable in tests. */
    private static final class Deck {
        private final List<DeckLine> lines = new ArrayList<>();

        static Deck builder() {
            return new Deck();
        }

        Deck line(String name, CardType type, int quantity) {
            lines.add(new DeckLine(name, type, quantity));
            return this;
        }

        Deck basic(String name, int quantity) {
            return line(name, CardType.POKEMON_BASICO, quantity);
        }

        Deck trainer(String name, int quantity) {
            return line(name, CardType.ENTRENADOR_OBJETO, quantity);
        }

        Deck basicEnergy(String name, int quantity) {
            return line(name, CardType.ENERGIA_BASICA, quantity);
        }

        DeckComposition build() {
            return new DeckComposition(lines);
        }
    }
}
