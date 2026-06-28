package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.DeckSearchResultAction;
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
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.List;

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
    private final ActionRuleValidator<PlayTrainerAction> playTrainer;
    private final ActionRuleValidator<RetreatAction> retreat = new RetreatRuleValidator();
    private final ActionRuleValidator<AttackAction> attackTarget = new AttackTargetRuleValidator();
    private final ActionRuleValidator<PromoteAction> promote = new PromoteRuleValidator();
    private final ActionRuleValidator<TakePrizeAction> takePrize = new TakePrizeRuleValidator();
    private final ActionRuleValidator<DeckSearchResultAction> deckSearch =
            new DeckSearchRuleValidator();

    public DefaultRuleValidator(PassiveAbilityRegistry passiveRegistry) {
        this(passiveRegistry, null);
    }

    public DefaultRuleValidator(PassiveAbilityRegistry passiveRegistry,
                                TrainerEffectRegistry trainerEffectRegistry) {
        this.playTrainer = new PlayTrainerRuleValidator(passiveRegistry, trainerEffectRegistry);
    }

    @Override
    public ValidationResult validate(GameState state, PlayerAction action) {
        // RF-03 — solo el jugador en turno puede actuar. Excepciones:
        // #407: PromoteAction por KO → actor está en pendingPromotions (no necesariamente turn-holder).
        // #464: PromoteAction por cambio forzado → actor es pendingForcedSwitch.
        if (action.type() == PlayerAction.Type.PROMOTE) {
            boolean owesReplacement = state.getPendingPromotions().contains(action.actor());
            boolean owesForcedSwitch = action.actor() == state.getPendingForcedSwitch();
            if (!owesReplacement && !owesForcedSwitch) {
                return ValidationResult.invalid(
                        "No te corresponde promover en este momento.");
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
            case DeckSearchResultAction a -> deckSearch.validate(state, a);
            // #59 solo ubica el uso de habilidad en MAIN; las reglas por
            // Habilidad (costo, restricciones, targets) quedan fuera de alcance.
            // Pero de acuerdo con #470, si tiene DisableAbilityModifier, el uso de habilidad se rechaza.
            case UseAbilityAction a   -> validateAbility(state, a);
            case EndTurnAction a      -> ValidationResult.ok();
        };
    }

    private ValidationResult validateAbility(GameState state, UseAbilityAction action) {
        ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState ps =
                ValidatorSupport.playerStateOf(state, action.actor());
        if (ps == null) {
            return ValidationResult.invalid("No board found for ability actor.");
        }
        CardInPlay card = ValidatorSupport.resolveTarget(ps, action.source());
        if (card == null) {
            return ValidationResult.invalid("No Pokemon found at ability source.");
        }
        if (card.hasModifierOfType(ar.edu.utn.frc.tup.piii.engine.modifier.DisableAbilityModifier.class)) {
            return ValidationResult.invalid("Ability disabled this turn.");
        }
        Ability ability = card.getCard().getAbilities().stream()
                .filter(a -> a.getName().equals(action.abilityId()))
                .findFirst()
                .orElse(null);
        if (ability == null) {
            return ValidationResult.invalid("Ability " + action.abilityId() + " does not exist on this Pokemon.");
        }
        if (ability.getAbilityType() != AbilityType.ACTIVATED) {
            return ValidationResult.invalid("Only activated abilities can be used.");
        }
        if (card.getAbilitiesUsedThisTurn().contains(action.abilityId())) {
            return ValidationResult.invalid("Ability already used this turn.");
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
        // #464 — durante AWAIT_FORCED_SWITCH solo se acepta PromoteAction del defensor.
        if (state.getCurrentPhase() == TurnPhase.AWAIT_FORCED_SWITCH
                && action.type() != PlayerAction.Type.PROMOTE) {
            return ValidationResult.invalid(
                    "Esperando cambio forzado del defensor: nadie puede actuar todavía.");
        }
        // #464 — durante AWAIT_DECK_SEARCH solo se acepta DeckSearchResultAction del atacante.
        if (state.getCurrentPhase() == TurnPhase.AWAIT_DECK_SEARCH
                && action.type() != PlayerAction.Type.DECK_SEARCH_RESULT) {
            return ValidationResult.invalid(
                    "Esperando la búsqueda de mazo: nadie puede actuar todavía.");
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
     * A {@code PromoteAction} is legal during {@link TurnPhase#AWAIT_REPLACEMENT}
     * (#407) or {@link TurnPhase#AWAIT_FORCED_SWITCH} (#464).
     */
    private ValidationResult validatePromoteTiming(GameState state) {
        TurnPhase phase = state.getCurrentPhase();
        if (phase != TurnPhase.AWAIT_REPLACEMENT && phase != TurnPhase.AWAIT_FORCED_SWITCH) {
            return ValidationResult.invalid(
                    "Solo podés promover tras un KO o un efecto de cambio forzado.");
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
            case ATTACK, END_TURN, PROMOTE, TAKE_PRIZE, DECK_SEARCH_RESULT -> false;
        };
    }
}
