
package ar.edu.utn.frc.tup.piii.engine.attack;

import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackResolution;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveContext;
import ar.edu.utn.frc.tup.piii.engine.event.AttackResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ConditionAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyDiscardedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.KnockedOutEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.knockout.PrizeReward;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Default {@link AttackProcessor}. Plain POJO with every collaborator injected by
 * constructor (DIP, fully mockable); like the rest of the engine it must not
 * depend on Spring ({@code EngineIsolationArchTest}).
 *
 * <p>Holds the attack-resolution chain that used to live inside
 * {@code DefaultGameEngine} (#199): apply damage to both Pokémon, run the
 * knock-out resolver and publish {@link AttackResolvedEvent}, {@link
 * KnockedOutEvent} and {@link PrizeTakenEvent} through the shared {@link
 * MatchEventPublisher}.</p>
 */
public class DefaultAttackProcessor implements AttackProcessor {

    /** Each damage counter equals 10 HP (RF-01c/RF-01d). */
    private static final int HP_PER_COUNTER = 10;

    private final DamageCalculator damageCalculator;
    private final KnockoutResolver knockoutResolver;
    private final VictoryConditionChecker victoryConditionChecker;
    private final MatchEventPublisher eventPublisher;
    private final PassiveAbilityRegistry passiveRegistry;
    private final CoinFlipper coinFlipper;

    public DefaultAttackProcessor(
            DamageCalculator damageCalculator,
            KnockoutResolver knockoutResolver,
            VictoryConditionChecker victoryConditionChecker,
            MatchEventPublisher eventPublisher,
            PassiveAbilityRegistry passiveRegistry,
            CoinFlipper coinFlipper) {
        this.damageCalculator = damageCalculator;
        this.knockoutResolver = knockoutResolver;
        this.victoryConditionChecker = victoryConditionChecker;
        this.eventPublisher = eventPublisher;
        this.passiveRegistry = passiveRegistry;
        this.coinFlipper = coinFlipper;
    }

    @Override
    public ValidationResult process(GameState state, AttackAction action) {
        Player attacker = state.getCurrentPlayer();
        CardInPlay attackerActive = activePokemon(state, attacker);
        CardInPlay defenderActive = activePokemon(state, attacker.opponent());
        Set<StatusCondition> attackerConditionsBefore = conditionsOf(attackerActive);
        Set<StatusCondition> defenderConditionsBefore = conditionsOf(defenderActive);
        // Snapshot attached energies before compute: effects (e.g. DiscardEnergyEffect) may
        // remove cards during the pipeline, so we diff before vs. after to publish events (#462).
        List<Card> attackerEnergiesBefore = energiesOf(attackerActive);
        List<Card> defenderEnergiesBefore = energiesOf(defenderActive);

        AttackResolution resolution =
                damageCalculator.compute(state, action.attack(), action.selectedTargets());
        applyDamage(defenderActive, resolution.defenderDamage());
        applyDamage(attackerActive, resolution.additionalAttackerDamage());
        eventPublisher.publish(new AttackResolvedEvent(
                attacker, resolution.defenderDamage(), resolution.additionalAttackerDamage()));
        publishNewConditions(attacker, attackerActive, attackerConditionsBefore);
        publishNewConditions(attacker.opponent(), defenderActive, defenderConditionsBefore);
        publishDiscardedEnergies(attacker, attackerActive, attackerEnergiesBefore);
        publishDiscardedEnergies(attacker.opponent(), defenderActive, defenderEnergiesBefore);

        KnockoutOutcome outcome = knockoutResolver.resolve(state);
        // Passive hook: onDefenderTookDamage — Spiky Shield (Chesnaught) and Destiny Burst (Voltorb).
        // Fired after KO resolution so wasKnockedOut is accurate. The defender reference is preserved
        // even if the card was removed from the active slot by the KO resolver (#506).
        if (resolution.defenderDamage() > 0 && defenderActive != null) {
            boolean wasKnockedOut = outcome.knockouts().stream()
                    .anyMatch(ko -> ko.pokemon() == defenderActive.getCard());
            PassiveContext passiveCtx = PassiveContext.builder()
                    .attacker(attackerActive)
                    .defender(defenderActive)
                    .damageApplied(resolution.defenderDamage())
                    .wasKnockedOut(wasKnockedOut)
                    .coinFlipper(coinFlipper)
                    .eventPublisher(eventPublisher)
                    .attackerSide(state.getPlayers().get(attacker))
                    .defenderSide(state.getPlayers().get(attacker.opponent()))
                    .build();
            passiveRegistry.fireOnDefenderTookDamage(passiveCtx, defenderActive);
        }
        publishKnockouts(outcome);
        // #449 — si el KO dejó a algún jugador sin Pokémon en juego (activo + banca),
        // el match termina inmediatamente por RF-01f. No seteamos pausas (premio o
        // reemplazo) porque no tiene sentido pedirlas sobre una partida terminada.
        // Decisión #449: la victoria gana sobre la elección de premio (Opción A).
        if (victoryConditionChecker.check(state).isPresent()) {
            state.setMatchState(MatchState.FINISHED);
            return ValidationResult.ok();
        }
        // #407 — guardamos los jugadores que deben promover (no cambia la fase
        // todavía: AWAIT_PRIZE_SELECTION tiene prioridad sobre AWAIT_REPLACEMENT
        // por #409).
        if (!outcome.awaitingActiveReplacement().isEmpty()) {
            state.setPendingPromotions(EnumSet.copyOf(outcome.awaitingActiveReplacement()));
        }
        // #409 — contamos los premios que el atacante debe elegir. La carta NO
        // se mueve a la mano todavía: el handler de TakePrizeAction lo hace
        // cuando el jugador elige.
        // #537 — EX y MEGA_EX otorgan 2 premios; el resto otorga 1. Centralizado
        // en PrizeReward para que las 3 paths de KO (ataque, efecto, status entre
        // turnos) compartan la misma regla.
        int prizesOwed = outcome.knockouts().stream()
                .filter(KnockoutEvent::prizeTaken)
                .mapToInt(ko -> PrizeReward.forKnockout(ko.pokemon().getType()))
                .sum();
        if (prizesOwed > 0) {
            state.setPendingPrizeSelections(state.getPendingPrizeSelections() + prizesOwed);
        }
        // #464 — Whirlwind / Fling Away: effect sets needsForcedSwitch in pipeline.
        // Only propagate when the defender was NOT itself knocked out (if it was, the
        // AWAIT_REPLACEMENT flow already handles bringing in a new Active — forced
        // switch has no live target).
        if (resolution.needsForcedSwitch() && !outcome.isAwaitingReplacement(attacker.opponent())) {
            state.setPendingForcedSwitch(attacker.opponent());
        }
        // #464 — deck-search effects (Frogadier, Sylveon, Xerneas, Diancie).
        if (resolution.pendingDeckSearch() != null) {
            state.setPendingDeckSearch(resolution.pendingDeckSearch());
            // #501 PR3 — remember the attack name so the resolution event can name it.
            state.setPendingDeckSearchAttackName(action.attack().getName());
        }
        // Orden de pausa: PRIZE_SELECTION → REPLACEMENT → FORCED_SWITCH → DECK_SEARCH.
        if (state.getPendingPrizeSelections() > 0) {
            state.setCurrentPhase(TurnPhase.AWAIT_PRIZE_SELECTION);
        } else if (!state.getPendingPromotions().isEmpty()) {
            state.setCurrentPhase(TurnPhase.AWAIT_REPLACEMENT);
        } else if (state.getPendingForcedSwitch() != null) {
            state.setCurrentPhase(TurnPhase.AWAIT_FORCED_SWITCH);
        } else if (state.getPendingDeckSearch() != null) {
            state.setCurrentPhase(TurnPhase.AWAIT_DECK_SEARCH);
        }
        return ValidationResult.ok();
    }

    /** Adds the damage to the Pokémon as counters (each counter = 10 HP). */
    private static void applyDamage(CardInPlay pokemon, int hp) {
        if (pokemon == null || hp <= 0) {
            return;
        }
        pokemon.setDamageCounters(pokemon.getDamageCounters() + hp / HP_PER_COUNTER);
    }

    private void publishKnockouts(KnockoutOutcome outcome) {
        // #409 — solo emitimos KnockedOutEvent acá. El PrizeTakenEvent se
        // emite cuando el jugador realmente elige la carta (handler de
        // TakePrizeAction en DefaultGameEngine).
        for (KnockoutEvent ko : outcome.knockouts()) {
            eventPublisher.publish(new KnockedOutEvent(
                    ko.owner(), ko.pokemon(), ko.fromActive(),
                    outcome.isAwaitingReplacement(ko.owner())));
        }
    }

    private static CardInPlay activePokemon(GameState state, Player player) {
        PlayerState side = state.getPlayers().get(player);
        return side == null ? null : side.getActivePokemon();
    }

    private static Set<StatusCondition> conditionsOf(CardInPlay pokemon) {
        return pokemon == null ? Set.of() : new HashSet<>(pokemon.getConditions());
    }

    private void publishNewConditions(
            Player target, CardInPlay defenderActive, Set<StatusCondition> conditionsBefore) {
        if (defenderActive == null) {
            return;
        }
        for (StatusCondition condition : defenderActive.getConditions()) {
            if (!conditionsBefore.contains(condition)) {
                eventPublisher.publish(new ConditionAppliedEvent(target, condition));
            }
        }
    }

    private static List<Card> energiesOf(CardInPlay pokemon) {
        return pokemon == null ? List.of() : List.copyOf(pokemon.getAttachedEnergies());
    }

    /**
     * Publishes one {@link EnergyDiscardedEvent} for every energy card that was
     * present before {@code compute} but is absent after. Mirrors the
     * {@link #publishNewConditions} pattern (RF-01c step 7, #462).
     */
    private void publishDiscardedEnergies(
            Player owner, CardInPlay pokemon, List<Card> energiesBefore) {
        if (pokemon == null) {
            return;
        }
        List<Card> energiesAfter = pokemon.getAttachedEnergies();
        for (Card energy : energiesBefore) {
            if (!energiesAfter.contains(energy)) {
                eventPublisher.publish(new EnergyDiscardedEvent(owner, energy));
            }
        }
    }
}
