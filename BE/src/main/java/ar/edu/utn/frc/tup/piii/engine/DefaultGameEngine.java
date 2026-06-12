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
import ar.edu.utn.frc.tup.piii.engine.damage.AttackResolution;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor;
import ar.edu.utn.frc.tup.piii.engine.event.AttackResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.KnockedOutEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.validation.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Default {@link GameEngine} facade (RNF-04): the single entry point that hides
 * the rules engine behind a small API and coordinates its otherwise isolated
 * components. It holds no rules of its own — it validates, dispatches, applies
 * the numbers the components produce, and notifies listeners (Observer, RF-06).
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

    /** Each damage counter equals 10 HP (RF-01c/RF-01d). */
    private static final int HP_PER_COUNTER = 10;

    private final RuleValidator ruleValidator;
    private final DamageCalculator damageCalculator;
    private final KnockoutResolver knockoutResolver;
    private final TrainerEffectExecutor trainerEffectExecutor;
    private final TurnManager turnManager;
    private final VictoryConditionChecker victoryConditionChecker;

    private final List<MatchEventListener> listeners = new ArrayList<>();

    public DefaultGameEngine(
            RuleValidator ruleValidator,
            DamageCalculator damageCalculator,
            KnockoutResolver knockoutResolver,
            TrainerEffectExecutor trainerEffectExecutor,
            TurnManager turnManager,
            VictoryConditionChecker victoryConditionChecker) {
        this.ruleValidator = ruleValidator;
        this.damageCalculator = damageCalculator;
        this.knockoutResolver = knockoutResolver;
        this.trainerEffectExecutor = trainerEffectExecutor;
        this.turnManager = turnManager;
        this.victoryConditionChecker = victoryConditionChecker;
    }

    @Override
    public ValidationResult play(GameState state, PlayerAction action) {
        ValidationResult validation = ruleValidator.validate(state, action);
        if (!validation.valid()) {
            return validation;
        }
        return switch (action) {
            case AttackAction attack -> resolveAttack(state, attack);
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
        listeners.add(listener);
    }

    // --- dispatch targets ----------------------------------------------------

    private ValidationResult resolveAttack(GameState state, AttackAction action) {
        Player attacker = state.getCurrentPlayer();
        CardInPlay attackerActive = activePokemon(state, attacker);
        CardInPlay defenderActive = activePokemon(state, attacker.opponent());

        AttackResolution resolution =
                damageCalculator.compute(state, action.attack(), action.selectedTargets());
        applyDamage(defenderActive, resolution.defenderDamage());
        applyDamage(attackerActive, resolution.additionalAttackerDamage());
        publish(new AttackResolvedEvent(
                attacker, resolution.defenderDamage(), resolution.additionalAttackerDamage()));

        KnockoutOutcome outcome = knockoutResolver.resolve(state);
        publishKnockouts(state, outcome);
        return ValidationResult.ok();
    }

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

    // --- helpers -------------------------------------------------------------

    /** Adds the damage to the Pokémon as counters (each counter = 10 HP). */
    private static void applyDamage(CardInPlay pokemon, int hp) {
        if (pokemon == null || hp <= 0) {
            return;
        }
        pokemon.setDamageCounters(pokemon.getDamageCounters() + hp / HP_PER_COUNTER);
    }

    private void publishKnockouts(GameState state, KnockoutOutcome outcome) {
        for (KnockoutEvent ko : outcome.knockouts()) {
            publish(new KnockedOutEvent(
                    ko.owner(), ko.pokemon(), ko.fromActive(),
                    outcome.isAwaitingReplacement(ko.owner())));
            if (ko.prizeTaken()) {
                Player taker = ko.owner().opponent();
                publish(new PrizeTakenEvent(taker, prizesRemaining(state, taker)));
            }
        }
    }

    private static int prizesRemaining(GameState state, Player player) {
        PlayerState side = state.getPlayers().get(player);
        return side == null ? 0 : side.getPrizeCards().size();
    }

    private static CardInPlay activePokemon(GameState state, Player player) {
        PlayerState side = state.getPlayers().get(player);
        return side == null ? null : side.getActivePokemon();
    }

    private void publish(MatchEvent event) {
        for (MatchEventListener listener : listeners) {
            listener.onMatchEvent(event);
        }
    }
}
