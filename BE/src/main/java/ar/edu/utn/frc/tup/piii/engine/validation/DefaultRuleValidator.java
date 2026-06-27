package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.action.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlaceBasicAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PromoteAction;
import ar.edu.utn.frc.tup.piii.engine.action.RetreatAction;
import ar.edu.utn.frc.tup.piii.engine.action.TakePrizeAction;
import ar.edu.utn.frc.tup.piii.engine.action.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * Default {@link RuleValidator}. Implements RF-01 / RF-03 in two cohesive
 * layers, in this order:
 *
 * <ol>
 *   <li><strong>Turn / phase / ownership</strong> — only the current player may
 *       act, MAIN-phase actions are bound to MAIN, an attack only happens in
 *       ATTACK and never on the starting player's first turn (RF-01b, RF-03).
 *       Handled here, in this class, reading only the turn-level fields of
 *       {@link GameState}.</li>
 *   <li><strong>Resource / board</strong> — bench space, evolution timing,
 *       energy/trainer per-turn limits, retreat cost, attack blocked by a
 *       special condition. Delegated to a per-action {@link ActionRuleValidator}
 *       (Strategy).</li>
 * </ol>
 *
 * <h2>Why a Strategy of per-action validators</h2>
 * <p>RF-01b's resource rules are specific to each action type and already
 * ordered semantically (you cannot meaningfully test "attack blocked by DORMIDO"
 * before "is it the ATTACK phase"). This class runs the shared turn/phase layer,
 * then the exhaustive {@code switch} over the sealed {@link PlayerAction} routes
 * to the validator that owns that action's rules — so no single class
 * concentrates every rule (#199). A new action type will not compile until it is
 * handled in the {@code switch}.</p>
 *
 * <p>Like the rest of the engine, this component only reads the {@link GameState}
 * — it never mutates it (RF-03).</p>
 */
public class DefaultRuleValidator implements RuleValidator {

    private final ActionRuleValidator<PlaceBasicAction> placeBasic = new PlaceBasicRuleValidator();
    private final ActionRuleValidator<EvolveAction> evolve = new EvolveRuleValidator();
    private final ActionRuleValidator<AttachEnergyAction> attachEnergy =
            new AttachEnergyRuleValidator();
    private final ActionRuleValidator<PlayTrainerAction> playTrainer =
            new PlayTrainerRuleValidator();
    private final ActionRuleValidator<RetreatAction> retreat = new RetreatRuleValidator();
    private final ActionRuleValidator<AttackAction> attackTarget = new AttackTargetRuleValidator();
    private final ActionRuleValidator<PromoteAction> promote = new PromoteRuleValidator();
    private final ActionRuleValidator<TakePrizeAction> takePrize = new TakePrizeRuleValidator();

    @Override
    public ValidationResult validate(GameState state, PlayerAction action) {
        // RF-03 — solo el jugador en turno puede actuar. Excepción #407: una
        // PromoteAction la dispara el jugador KO'd (en pendingPromotions), que
        // NO necesariamente es el turn-holder. TakePrize (#409) SÍ la dispara
        // el turn-holder (el atacante gana el premio).
        if (action.type() == PlayerAction.Type.PROMOTE) {
            if (!state.getPendingPromotions().contains(action.actor())) {
                return ValidationResult.invalid(
                        "No te corresponde promover: tu Activo no fue derrotado.");
            }
        } else if (action.actor() != state.getCurrentPlayer()) {
            return ValidationResult.invalid(
                    "No es tu turno: esperá a que el oponente termine su turno.");
        }

        // RF-01b — fase/turno (independiente del payload).
        ValidationResult phaseCheck = validatePhase(state, action);
        if (!phaseCheck.valid()) {
            return phaseCheck;
        }

        // RF-01b — capa de recurso/board, específica por tipo de acción.
        // Pattern matching exhaustivo sobre el sealed PlayerAction: si mañana
        // se agrega una acción nueva, el compilador obliga a manejarla acá.
        return switch (action) {
            case PlaceBasicAction a   -> placeBasic.validate(state, a);
            case EvolveAction a       -> evolve.validate(state, a);
            case AttachEnergyAction a -> attachEnergy.validate(state, a);
            case PlayTrainerAction a  -> playTrainer.validate(state, a);
            case RetreatAction a      -> retreat.validate(state, a);
            case AttackAction a       -> attackTarget.validate(state, a);
            case PromoteAction a      -> promote.validate(state, a);
            case TakePrizeAction a    -> takePrize.validate(state, a);
            // #59 solo ubica el uso de habilidad en MAIN; las reglas por
            // Habilidad (costo, restricciones, targets) quedan fuera de alcance.
            // Pero de acuerdo con #470, si tiene DisableAbilityModifier, el uso de habilidad se rechaza.
            case UseAbilityAction a   -> validateAbility(state, a);
            case EndTurnAction a      -> ValidationResult.ok();
        };
    }

    private ValidationResult validateAbility(GameState state, UseAbilityAction action) {
        ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        CardInPlay card = ValidatorSupport.resolveTarget(ps, action.source());
        if (card != null && card.hasModifierOfType(ar.edu.utn.frc.tup.piii.engine.modifier.DisableAbilityModifier.class)) {
            return ValidationResult.invalid("Ability disabled this turn.");
        }
        return ValidationResult.ok();
    }

    // ---------- layer 1: turn / phase / ownership ----------

    private ValidationResult validatePhase(GameState state, PlayerAction action) {
        // #407 — mientras el motor espera una promoción, solo aceptamos
        // PromoteActions; cualquier otra acción queda bloqueada hasta que
        // pendingPromotions drene.
        if (state.getCurrentPhase() == TurnPhase.AWAIT_REPLACEMENT
                && action.type() != PlayerAction.Type.PROMOTE) {
            return ValidationResult.invalid(
                    "Esperando elección de Pokémon de reemplazo: nadie puede actuar todavía.");
        }
        // #409 — durante AWAIT_PRIZE_SELECTION solo se acepta TakePrizeAction.
        if (state.getCurrentPhase() == TurnPhase.AWAIT_PRIZE_SELECTION
                && action.type() != PlayerAction.Type.TAKE_PRIZE) {
            return ValidationResult.invalid(
                    "Esperando elección de carta de premio: nadie puede actuar todavía.");
        }
        if (action.type() == PlayerAction.Type.ATTACK) {
            return validateAttackTiming(state);
        }
        if (action.type() == PlayerAction.Type.PROMOTE) {
            return validatePromoteTiming(state);
        }
        if (action.type() == PlayerAction.Type.TAKE_PRIZE) {
            return validateTakePrizeTiming(state);
        }
        if (isMainPhaseAction(action.type()) && state.getCurrentPhase() != TurnPhase.MAIN) {
            return ValidationResult.invalid(
                    "Esa acción solo puede realizarse en la fase principal (MAIN) del turno.");
        }
        return ValidationResult.ok();
    }

    /**
     * A {@code PromoteAction} is legal only during {@link TurnPhase#AWAIT_REPLACEMENT}
     * (#407). When the engine is in any other phase the promotion has no role.
     */
    private ValidationResult validatePromoteTiming(GameState state) {
        if (state.getCurrentPhase() != TurnPhase.AWAIT_REPLACEMENT) {
            return ValidationResult.invalid(
                    "Solo podés promover tras un KO, mientras el juego espera tu elección.");
        }
        return ValidationResult.ok();
    }

    /**
     * A {@code TakePrizeAction} is legal only during
     * {@link TurnPhase#AWAIT_PRIZE_SELECTION} (#409).
     */
    private ValidationResult validateTakePrizeTiming(GameState state) {
        if (state.getCurrentPhase() != TurnPhase.AWAIT_PRIZE_SELECTION) {
            return ValidationResult.invalid(
                    "Solo podés tomar un premio tras causar un KO, mientras el juego espera tu elección.");
        }
        return ValidationResult.ok();
    }

    /**
     * An attack is legal during {@link TurnPhase#MAIN} or {@link TurnPhase#ATTACK} and
     * never on the starting player's first turn (RF-01b). Declaring an attack from
     * MAIN is the player-driven entry into the attack phase (#391); the engine
     * auto-advances {@code MAIN → ATTACK} after this validator approves.
     */
    private ValidationResult validateAttackTiming(GameState state) {
        TurnPhase phase = state.getCurrentPhase();
        if (phase != TurnPhase.MAIN && phase != TurnPhase.ATTACK) {
            return ValidationResult.invalid(
                    "No podés atacar ahora: el ataque solo es posible en la fase de ataque.");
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
            case ATTACK, END_TURN, PROMOTE, TAKE_PRIZE -> false;
        };
    }
}
