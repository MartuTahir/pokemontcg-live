package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.PromoteAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.List;

/**
 * RF-01d / #407 — validates that the actor owes a promotion and is choosing a
 * Bench slot that actually holds a Pokémon. Phase gating
 * ({@code currentPhase == AWAIT_REPLACEMENT}) and "actor owes a promotion"
 * (membership in {@code GameState.pendingPromotions}) belong to
 * {@link DefaultRuleValidator}'s turn/phase layer; this validator focuses on
 * the resource/board layer: that the chosen Bench index points to a non-null
 * slot in the actor's board.
 */
final class PromoteRuleValidator implements ActionRuleValidator<PromoteAction> {

    @Override
    public ValidationResult validate(GameState state, PromoteAction action) {
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        if (ps == null) {
            return ValidationResult.invalid("No se encontró el tablero del jugador.");
        }
        List<CardInPlay> bench = ps.getBench();
        int index = action.benchIndex();
        if (index < 0 || index >= bench.size()) {
            return ValidationResult.invalid(
                    "Índice de banca inválido: elegí un Pokémon de tu banca para promover.");
        }
        if (bench.get(index) == null) {
            return ValidationResult.invalid(
                    "Ese slot de la banca está vacío: elegí un Pokémon real.");
        }
        return ValidationResult.ok();
    }
}
