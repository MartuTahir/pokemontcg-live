package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * Default {@link RuleValidator}. This class owns the <strong>turn / phase /
 * ownership</strong> layer of RF-01: the rules that depend only on whose turn it
 * is and which phase is active, independent of any per-action payload.
 *
 * <ul>
 *   <li>Only the player whose turn it is may act (RF-03).</li>
 *   <li>Each action category is bound to its phase (RF-01b): the MAIN-phase
 *       actions during {@link TurnPhase#MAIN}, an attack only during
 *       {@link TurnPhase#ATTACK}.</li>
 *   <li>The starting player may not attack on their very first turn (RF-01b).</li>
 * </ul>
 *
 * <p>The resource/board rules (bench space, energy/Trainer per-turn limits,
 * retreat cost, attack blocked by a special condition) build on top of this and
 * read the per-action payload; they are validated in their own layer.</p>
 *
 * <p>Like the rest of the engine, this component only reads the {@link GameState}
 * — it never mutates it (RF-03).</p>
 */
public class DefaultRuleValidator implements RuleValidator {

    @Override
    public ValidationResult validate(GameState state, PlayerAction action) {
        // RF-03 — solo el jugador en turno puede actuar.
        if (action.actor() != state.getCurrentPlayer()) {
            return ValidationResult.invalid(
                    "No es tu turno: espera a que el oponente termine su turno.");
        }

        // RF-01b — cada categoría de acción solo es legal en su fase.
        if (action.type() == PlayerAction.Type.ATTACK) {
            return validateAttackTiming(state);
        }
        if (isMainPhaseAction(action.type()) && state.getCurrentPhase() != TurnPhase.MAIN) {
            return ValidationResult.invalid(
                    "Esa acción solo puede realizarse en la fase principal (MAIN) del turno.");
        }

        return ValidationResult.ok();
    }

    /**
     * An attack is legal only during the {@link TurnPhase#ATTACK} phase and never
     * on the starting player's first turn (RF-01b).
     */
    private ValidationResult validateAttackTiming(GameState state) {
        if (state.getCurrentPhase() != TurnPhase.ATTACK) {
            return ValidationResult.invalid(
                    "No puedes atacar ahora: el ataque solo es posible en la fase de ataque.");
        }
        boolean startingPlayersFirstTurn = state.getTurnNumber() == 1
                && state.getCurrentPlayer() == state.getStartingPlayer();
        if (startingPlayersFirstTurn) {
            return ValidationResult.invalid(
                    "El jugador que empieza no puede atacar en su primer turno.");
        }
        return ValidationResult.ok();
    }

    /** Action categories that the rules confine to the MAIN phase (RF-01b). */
    private boolean isMainPhaseAction(PlayerAction.Type type) {
        return switch (type) {
            case PLACE_BASIC, EVOLVE, ATTACH_ENERGY, PLAY_TRAINER, USE_ABILITY, RETREAT -> true;
            case ATTACK, END_TURN -> false;
        };
    }
}
