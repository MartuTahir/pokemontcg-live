package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.RetreatAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;

/**
 * RF-01b retreat rules: only once per turn, needs an Active that can retreat,
 * a Bench replacement, and enough Energy attached to pay the adjusted cost.
 */
final class RetreatRuleValidator implements ActionRuleValidator<RetreatAction> {

    /** Fairy Garden (xy1-117): Fairy-type Pokemon have no Retreat Cost (#119). */
    private static final String FAIRY_GARDEN_ID = "xy1-117";

    @Override
    public ValidationResult validate(GameState state, RetreatAction action) {
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        if (ps.isRetreatedThisTurn()) {
            return ValidationResult.invalid(
                    "Ya retiraste a tu Activo este turno: solo se permite una vez por turno.");
        }
        CardInPlay active = ps.getActivePokemon();
        if (active == null) {
            return ValidationResult.invalid("No hay un Pokemon Activo para retirar.");
        }
        if (active.hasModifierOfType(ar.edu.utn.frc.tup.piii.engine.modifier.DisableRetreatModifier.class)) {
            return ValidationResult.invalid("Pokemon cannot retreat this turn.");
        }
        if (active.getConditions().contains(StatusCondition.DORMIDO)
                || active.getConditions().contains(StatusCondition.PARALIZADO)) {
            return ValidationResult.invalid(
                    "El Activo no puede retirarse mientras este DORMIDO o PARALIZADO.");
        }
        if (ValidatorSupport.resolveTarget(ps, action.replacement()) == null) {
            return ValidationResult.invalid(
                    "No hay un Pokemon en la Banca para reemplazar al Activo.");
        }
        int retreatCost = effectiveRetreatCost(state, active);
        if (active.getAttachedEnergies().size() < retreatCost) {
            return ValidationResult.invalid(
                    "No tenes Energias suficientes unidas al Activo para pagar el costo de retiro"
                    + " (necesitas " + retreatCost + ").");
        }
        return ValidationResult.ok();
    }

    /**
     * Effective retreat cost after passive Stadium effects (#119). Fairy Garden
     * (xy1-117) makes any Fairy-type Pokemon retreat for free; every other
     * combination falls back to the card's printed {@code retreatCost}. A null
     * printed cost is treated as 0.
     */
    private static int effectiveRetreatCost(GameState state, CardInPlay active) {
        if (isFairyGardenActiveFor(state, active)) {
            return 0;
        }
        Integer printedCost = active.getCard().getRetreatCost();
        return printedCost == null ? 0 : printedCost;
    }

    private static boolean isFairyGardenActiveFor(GameState state, CardInPlay active) {
        StadiumInPlay stadium = state.getSharedField();
        if (stadium == null || !FAIRY_GARDEN_ID.equals(stadium.getCard().getId())) {
            return false;
        }
        return active.getCard().getElementType() == ElementType.FAIRY;
    }
}
