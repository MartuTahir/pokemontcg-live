package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.modifier.DisableAttackModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier;

/**
 * Per-action layer of an attack: timing already passed in {@code
 * DefaultRuleValidator}. Here we only check the special-condition block (RF-01e:
 * DORMIDO and PARALIZADO disable attack). Energy-cost match for the chosen attack
 * is handled by the damage pipeline (#60 AttackHandler) and is intentionally not
 * duplicated here.
 */
final class AttackTargetRuleValidator implements ActionRuleValidator<AttackAction> {

    @Override
    public ValidationResult validate(GameState state, AttackAction action) {
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        CardInPlay active = ps.getActivePokemon();
        if (active == null) {
            return ValidationResult.invalid("No hay un Pokémon Activo para atacar.");
        }
        if (active.hasModifierOfType(DisableAttackModifier.class)) {
            return ValidationResult.invalid("Pokemon cannot attack this turn.");
        }
        if (active.hasModifierOfType(ReuseLockModifier.class)) {
            ReuseLockModifier lock = active.findModifier(ReuseLockModifier.class).get();
            if (action.attack() != null && lock.attackName().equalsIgnoreCase(action.attack().getName())) {
                return ValidationResult.invalid("Pokemon cannot reuse " + lock.attackName() + " this turn.");
            }
        }
        if (active.getConditions().contains(StatusCondition.DORMIDO)
                || active.getConditions().contains(StatusCondition.PARALIZADO)) {
            return ValidationResult.invalid(
                    "El Activo no puede atacar mientras esté DORMIDO o PARALIZADO.");
        }
        return ValidationResult.ok();
    }
}

