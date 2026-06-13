package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.action.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.action.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlaceBasicAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.RetreatAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.validation.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryResult;
import java.util.Optional;

/**
 * Default {@link GameEngine} facade (RNF-04): the single entry point that hides
 * the rules engine behind a small API and coordinates its otherwise isolated
 * components. It holds no rules of its own — it validates, dispatches and
 * delegates: the attack chain to the {@link AttackProcessor}, Trainer effects to
 * the {@link TrainerEffectExecutor}, and event fan-out to the {@link
 * MatchEventPublisher} (Observer, RF-06).
 *
 * <p>Plain POJO with every collaborator injected by constructor (DIP, fully
 * mockable). It must not depend on Spring — the engine stays isolated from the
 * transport (architecture.md, {@code EngineIsolationArchTest}).</p>
 *
 * <p>{@code play} validates with the {@link RuleValidator} first, then routes by
 * {@link PlayerAction} type. Only {@link AttackAction} and {@link PlayTrainerAction}
 * are wired today; the remaining action types are rejected with a clear message
 * until their components exist. The exhaustive {@code switch} over the sealed
 * hierarchy means a new action type will not compile until it is handled here.</p>
 */
public class DefaultGameEngine implements GameEngine {

    private final RuleValidator ruleValidator;
    private final AttackProcessor attackProcessor;
    private final TrainerEffectExecutor trainerEffectExecutor;
    private final TurnManager turnManager;
    private final VictoryConditionChecker victoryConditionChecker;
    private final MatchEventPublisher eventPublisher;

    public DefaultGameEngine(
            RuleValidator ruleValidator,
            AttackProcessor attackProcessor,
            TrainerEffectExecutor trainerEffectExecutor,
            TurnManager turnManager,
            VictoryConditionChecker victoryConditionChecker,
            MatchEventPublisher eventPublisher) {
        this.ruleValidator = ruleValidator;
        this.attackProcessor = attackProcessor;
        this.trainerEffectExecutor = trainerEffectExecutor;
        this.turnManager = turnManager;
        this.victoryConditionChecker = victoryConditionChecker;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public ValidationResult play(GameState state, PlayerAction action) {
        ValidationResult validation = ruleValidator.validate(state, action);
        if (!validation.valid()) {
            return validation;
        }
        return switch (action) {
            case AttackAction attack -> attackProcessor.process(state, attack);
            case PlayTrainerAction trainer -> playTrainer(state, trainer);
            case EndTurnAction endTurnAction -> resolveEndTurn(state);
            case PlaceBasicAction placeBasic -> unsupported(placeBasic);
            case EvolveAction evolve -> unsupported(evolve);
            case AttachEnergyAction attachEnergy -> unsupported(attachEnergy);
            case UseAbilityAction useAbility -> unsupported(useAbility);
            case RetreatAction retreat -> unsupported(retreat);
        };
    }

    @Override
    public void endTurn(GameState state) {
        turnManager.endTurn(state);
    }

    @Override
    public Optional<VictoryResult> checkVictory(GameState state) {
        return victoryConditionChecker.check(state);
    }

    @Override
    public void register(MatchEventListener listener) {
        eventPublisher.register(listener);
    }

    // --- dispatch targets ----------------------------------------------------

    private ValidationResult playTrainer(GameState state, PlayTrainerAction action) {
        EffectContext context = EffectContext.of(action.targets().toArray(new TargetRef[0]));
        return trainerEffectExecutor.execute(state, action.trainerCard(), context);
    }

    private ValidationResult resolveEndTurn(GameState state) {
        endTurn(state);
        return ValidationResult.ok();
    }

    private static ValidationResult unsupported(PlayerAction action) {
        return ValidationResult.invalid(
                "Action " + action.type() + " is not yet supported by the engine");
    }
}
