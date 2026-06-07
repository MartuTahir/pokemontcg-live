package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultEnergyCostValidator;
import ar.edu.utn.frc.tup.piii.engine.damage.EnergyCostValidator;

/**
 * Step 1 of RF-01c: "Validar Energía". Aborts the chain when the attacker's
 * attached energies do not cover the attack's cost.
 *
 * <p>The matching rule (typed cost paid by matching energy, COLORLESS by any)
 * lives in an injectable {@link EnergyCostValidator}; this handler only
 * translates the verdict into {@link AttackContext#setAborted(boolean)}, so the
 * pipeline short-circuits and the attack deals no damage. The validator's
 * actionable message (RNF-06) is reused by the action/UI layer; once
 * {@code AttackContext} carries a reason field it can be surfaced here too.</p>
 */
public class ValidateEnergyHandler implements AttackHandler {

    private final EnergyCostValidator validator;

    public ValidateEnergyHandler() {
        this(new DefaultEnergyCostValidator());
    }

    public ValidateEnergyHandler(EnergyCostValidator validator) {
        this.validator = validator;
    }

    @Override
    public void handle(AttackContext ctx) {
        ValidationResult result = validator.validate(ctx.getAttacker(), ctx.getAttack());
        if (!result.valid()) {
            ctx.setAborted(true);
        }
    }
}
