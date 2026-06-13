package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * RF-02: the card must be an Energy, only one Energy may be attached per turn
 * (Basic and Special share the limit), and the target Pokémon must exist.
 */
final class AttachEnergyRuleValidator implements ActionRuleValidator<AttachEnergyAction> {

    @Override
    public ValidationResult validate(GameState state, AttachEnergyAction action) {
        Card energy = action.energyCard();
        if (energy == null
                || (energy.getType() != CardType.ENERGIA_BASICA
                    && energy.getType() != CardType.ENERGIA_ESPECIAL)) {
            return ValidationResult.invalid("Esa carta no es una Energía.");
        }
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        // Básica y Especial comparten el mismo límite (RF-02 tabla de cartas).
        if (ps.isEnergyAttachedThisTurn()) {
            return ValidationResult.invalid(
                    "Ya uniste una Energía este turno: solo se permite una por turno.");
        }
        if (ValidatorSupport.resolveTarget(ps, action.target()) == null) {
            return ValidationResult.invalid(
                    "No hay un Pokémon en esa posición al cual unir la Energía.");
        }
        return ValidationResult.ok();
    }
}
