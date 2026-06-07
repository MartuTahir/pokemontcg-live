package ar.edu.utn.frc.tup.piii.engine.damage;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * RF-01c step 1 — "Validar Energía". Typed cost must be paid by matching
 * energy; COLORLESS is paid by any remaining energy.
 */
class DefaultEnergyCostValidatorTest {

    private DefaultEnergyCostValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DefaultEnergyCostValidator();
    }

    @Nested
    @DisplayName("Valid attacks")
    class Valid {

        @Test
        void noCostAttackIsAlwaysValid() {
            ValidationResult result = validator.validate(attackerWith(), attackCosting());
            assertThat(result.valid()).isTrue();
            assertThat(result.errorMessage()).isNull();
        }

        @Test
        void exactTypedMatch() {
            ValidationResult result = validator.validate(
                    attackerWith(ElementType.FIRE), attackCosting(ElementType.FIRE));
            assertThat(result.valid()).isTrue();
        }

        @Test
        void extraEnergyStillValid() {
            ValidationResult result = validator.validate(
                    attackerWith(ElementType.FIRE, ElementType.WATER),
                    attackCosting(ElementType.FIRE));
            assertThat(result.valid()).isTrue();
        }

        @Test
        void colorlessPaidByAnyEnergy() {
            ValidationResult result = validator.validate(
                    attackerWith(ElementType.WATER), attackCosting(ElementType.COLORLESS));
            assertThat(result.valid()).isTrue();
        }

        @Test
        void typedPlusColorlessPaidByDifferentElement() {
            // cost {FIRE, COLORLESS}; FIRE pays FIRE, GRASS pays the colorless.
            ValidationResult result = validator.validate(
                    attackerWith(ElementType.FIRE, ElementType.GRASS),
                    attackCosting(ElementType.FIRE, ElementType.COLORLESS));
            assertThat(result.valid()).isTrue();
        }

        @Test
        void typedEnergyCanCoverColorlessWhenItIsTheSurplus() {
            // cost {FIRE, COLORLESS}; one FIRE pays the typed, the other pays colorless.
            ValidationResult result = validator.validate(
                    attackerWith(ElementType.FIRE, ElementType.FIRE),
                    attackCosting(ElementType.FIRE, ElementType.COLORLESS));
            assertThat(result.valid()).isTrue();
        }
    }

    @Nested
    @DisplayName("Invalid attacks")
    class Invalid {

        @Test
        void missingTypedEnergy() {
            ValidationResult result = validator.validate(
                    attackerWith(), attackCosting(ElementType.FIRE));
            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage())
                    .isEqualTo("No puedes atacar: te falta 1 Energía de Fuego para este ataque.");
        }

        @Test
        void wrongElementDoesNotPayTypedCost() {
            // A Water energy cannot pay a Fire requirement.
            ValidationResult result = validator.validate(
                    attackerWith(ElementType.WATER), attackCosting(ElementType.FIRE));
            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Fuego");
        }

        @Test
        void missingColorlessEnergy() {
            // cost {COLORLESS, COLORLESS}; only one energy attached.
            ValidationResult result = validator.validate(
                    attackerWith(ElementType.FIRE),
                    attackCosting(ElementType.COLORLESS, ElementType.COLORLESS));
            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage())
                    .isEqualTo("No puedes atacar: te falta 1 Energía de Incoloro para este ataque.");
        }

        @Test
        void typedEnergyConsumedLeavesNoneForColorless() {
            // cost {FIRE, COLORLESS}; only one FIRE attached: it pays the typed,
            // leaving nothing for the colorless.
            ValidationResult result = validator.validate(
                    attackerWith(ElementType.FIRE),
                    attackCosting(ElementType.FIRE, ElementType.COLORLESS));
            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Incoloro");
        }

        @Test
        void pluralVerbAndNounWhenMissingMoreThanOne() {
            // need 2 FIRE, have 0 -> "te faltan 2 Energías de Fuego".
            ValidationResult result = validator.validate(
                    attackerWith(), attackCosting(ElementType.FIRE, ElementType.FIRE));
            assertThat(result.errorMessage())
                    .isEqualTo("No puedes atacar: te faltan 2 Energías de Fuego para este ataque.");
        }

        @Test
        void listsEveryMissingTypedElement() {
            // need FIRE + WATER, have none -> both listed, plural verb (2 missing total).
            ValidationResult result = validator.validate(
                    attackerWith(), attackCosting(ElementType.FIRE, ElementType.WATER));
            assertThat(result.errorMessage())
                    .isEqualTo("No puedes atacar: te faltan 1 Energía de Fuego "
                            + "y 1 Energía de Agua para este ataque.");
        }
    }

    // --- helpers ------------------------------------------------------------

    private static CardInPlay attackerWith(ElementType... energyElements) {
        List<Card> energies = new ArrayList<>();
        for (ElementType element : energyElements) {
            energies.add(Card.builder().elementType(element).build());
        }
        return CardInPlay.builder().attachedEnergies(energies).build();
    }

    private static Attack attackCosting(ElementType... cost) {
        return Attack.builder().name("Test Attack").energyCost(List.of(cost)).build();
    }
}
