package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * RF-01b: a Pokémon cannot evolve on its owner's first turn nor on the same turn
 * it entered play.
 */
final class EvolveRuleValidator implements ActionRuleValidator<EvolveAction> {

    @Override
    public ValidationResult validate(GameState state, EvolveAction action) {
        if (isFirstTurnOf(state, action.actor())) {
            return ValidationResult.invalid("No podés evolucionar en tu primer turno.");
        }
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        CardInPlay target = ValidatorSupport.resolveTarget(ps, action.target());
        if (target == null) {
            return ValidationResult.invalid("No hay un Pokémon en esa posición para evolucionar.");
        }
        if (target.isEnteredPlayThisTurn()) {
            return ValidationResult.invalid(
                    "Ese Pokémon entró en juego este turno; no podés evolucionarlo todavía.");
        }
        String evolvesFrom = action.evolutionCard().getEvolvesFrom();
        if (evolvesFrom == null || !evolvesFrom.equalsIgnoreCase(target.getCard().getName())) {
            return ValidationResult.invalid("Esa carta no puede evolucionar al Pokémon en esa posición.");
        }
        return ValidationResult.ok();
    }

    /**
     * "First turn of the player" per RF-01b: the starter's turn 1 AND the
     * non-starter's turn 2 (their first time acting).
     */
    private static boolean isFirstTurnOf(GameState state, Player actor) {
        return (state.getTurnNumber() == 1 && actor == state.getStartingPlayer())
                || (state.getTurnNumber() == 2 && actor != state.getStartingPlayer());
    }
}
