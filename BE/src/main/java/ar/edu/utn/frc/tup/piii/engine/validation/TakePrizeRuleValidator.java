package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.TakePrizeAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.List;

/**
 * RF-01f / #409 — validates the resource layer of a prize claim: the chosen
 * {@code prizeIndex} must point to an existing Prize slot in the actor's pile.
 *
 * <p>Phase gating ({@code currentPhase == AWAIT_PRIZE_SELECTION}) and ownership
 * (actor must be the {@code currentPlayer}, i.e. the attacker who earned the
 * prize) live in {@link DefaultRuleValidator}'s turn/phase layer; this validator
 * focuses on the index-in-range check.</p>
 */
final class TakePrizeRuleValidator implements ActionRuleValidator<TakePrizeAction> {

    @Override
    public ValidationResult validate(GameState state, TakePrizeAction action) {
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        if (ps == null) {
            return ValidationResult.invalid("No se encontró el tablero del jugador.");
        }
        List<Card> prizes = ps.getPrizeCards();
        int index = action.prizeIndex();
        if (index < 0 || index >= prizes.size()) {
            return ValidationResult.invalid(
                    "Índice de premio inválido: elegí una carta de tu pila de premios.");
        }
        return ValidationResult.ok();
    }
}
