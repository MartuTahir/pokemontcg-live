package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.EnergyCostValidator;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * RF-01c step 1 handler. Verifies it translates the validator's verdict into
 * {@code ctx.aborted}, and (with the real validator) the suficiente /
 * insuficiente / Colorless cases.
 */
class ValidateEnergyHandlerTest {

    @Nested
    @DisplayName("Verdict translation (stubbed validator)")
    class Translation {

        @Test
        void validResultDoesNotAbort() {
            EnergyCostValidator stub = (attacker, attack) -> ValidationResult.ok();
            AttackContext ctx = contextWith(attackCosting(ElementType.FIRE), attackerWith());

            new ValidateEnergyHandler(stub).handle(ctx);

            assertThat(ctx.isAborted()).isFalse();
        }

        @Test
        void invalidResultAborts() {
            EnergyCostValidator stub = (attacker, attack) -> ValidationResult.invalid("falta energía");
            AttackContext ctx = contextWith(attackCosting(ElementType.FIRE), attackerWith());

            new ValidateEnergyHandler(stub).handle(ctx);

            assertThat(ctx.isAborted()).isTrue();
        }
    }

    @Nested
    @DisplayName("End-to-end with the real validator")
    class RealValidator {

        private final ValidateEnergyHandler handler = new ValidateEnergyHandler();

        @Test
        void sufficientTypedEnergyDoesNotAbort() {
            AttackContext ctx = contextWith(
                    attackCosting(ElementType.FIRE), attackerWith(ElementType.FIRE));
            handler.handle(ctx);
            assertThat(ctx.isAborted()).isFalse();
        }

        @Test
        void colorlessPaidByAnyEnergyDoesNotAbort() {
            AttackContext ctx = contextWith(
                    attackCosting(ElementType.COLORLESS), attackerWith(ElementType.WATER));
            handler.handle(ctx);
            assertThat(ctx.isAborted()).isFalse();
        }

        @Test
        void insufficientEnergyAborts() {
            AttackContext ctx = contextWith(
                    attackCosting(ElementType.FIRE), attackerWith());
            handler.handle(ctx);
            assertThat(ctx.isAborted()).isTrue();
        }
    }

    // --- helpers ------------------------------------------------------------

    private static AttackContext contextWith(Attack attack, CardInPlay attacker) {
        return AttackContext.builder().attacker(attacker).attack(attack).build();
    }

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
