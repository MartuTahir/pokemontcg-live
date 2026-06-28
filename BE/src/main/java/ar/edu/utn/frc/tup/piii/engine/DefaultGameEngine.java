package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.action.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.DeckSearchResultAction;
import ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.action.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlaceBasicAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PromoteAction;
import ar.edu.utn.frc.tup.piii.engine.action.RetreatAction;
import ar.edu.utn.frc.tup.piii.engine.action.TakePrizeAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectException;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveContext;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.NoAbilityEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor;
import ar.edu.utn.frc.tup.piii.engine.event.AbilityUsedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EffectDamageEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyAttachedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.ForcedSwitchResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.DeckSearchResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.KnockedOutEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.SuddenDeathRoundStartEvent;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.knockout.PrizeReward;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import java.util.Deque;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.validation.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryReason;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryResult;
import java.util.List;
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
    private final AbilityEffectRegistry abilityEffectRegistry;
    private final TurnManager turnManager;
    private final VictoryConditionChecker victoryConditionChecker;
    private final MatchEventPublisher eventPublisher;
    private final KnockoutResolver knockoutResolver;
    private final SuddenDeathBoardResetter boardResetter;
    private final DeckShuffler deckShuffler;
    private final PassiveAbilityRegistry passiveRegistry;
    private int suddenDeathRound = 0;

    public DefaultGameEngine(
            RuleValidator ruleValidator,
            AttackProcessor attackProcessor,
            TrainerEffectExecutor trainerEffectExecutor,
            AbilityEffectRegistry abilityEffectRegistry,
            TurnManager turnManager,
            VictoryConditionChecker victoryConditionChecker,
            MatchEventPublisher eventPublisher,
            KnockoutResolver knockoutResolver,
            SuddenDeathBoardResetter boardResetter,
            DeckShuffler deckShuffler,
            PassiveAbilityRegistry passiveRegistry) {
        this.ruleValidator = ruleValidator;
        this.attackProcessor = attackProcessor;
        this.trainerEffectExecutor = trainerEffectExecutor;
        this.abilityEffectRegistry = abilityEffectRegistry;
        this.turnManager = turnManager;
        this.victoryConditionChecker = victoryConditionChecker;
        this.eventPublisher = eventPublisher;
        this.knockoutResolver = knockoutResolver;
        this.boardResetter = boardResetter;
        this.deckShuffler = deckShuffler;
        this.passiveRegistry = passiveRegistry;
    }

    @Override
    public ValidationResult play(GameState state, PlayerAction action) {
        boolean wasFinished = state.getMatchState() == MatchState.FINISHED;
        ValidationResult result = doPlay(state, action);
        emitMatchFinishedIfTransitioned(state, wasFinished);
        return result;
    }

    private ValidationResult doPlay(GameState state, PlayerAction action) {
        ValidationResult validation = ruleValidator.validate(state, action);
        if (!validation.valid()) {
            return validation;
        }
        return switch (action) {
            case AttackAction attack -> {
                // #391 — declarar un ataque desde MAIN entra a la fase de ATTACK.
                // El validator ya autorizó tanto MAIN como ATTACK; acá materializamos
                // la transición para que el estado refleje "estoy atacando".
                if (state.getCurrentPhase() == TurnPhase.MAIN) {
                    turnManager.advancePhase(state);
                }
                ValidationResult result = attackProcessor.process(state, attack);
                if (result.valid() && !isFlowPaused(state)) {
                    // #406 — atacar es la única vez por turno (RF-03), así que el
                    // turno se cierra automáticamente tras un ataque válido.
                    // #407 / #409 — si quedó pendiente alguna pausa (premio o
                    // reemplazo), el cierre lo dispara el handler correspondiente
                    // cuando la pausa se complete.
                    endTurnAndStartNext(state);
                }
                yield result;
            }
            case PlayTrainerAction trainer -> playTrainer(state, trainer);
            case EndTurnAction endTurnAction -> resolveEndTurn(state);
            case PlaceBasicAction placeBasic -> placeBasic(state, placeBasic);
            case AttachEnergyAction attachEnergy -> attachEnergy(state, attachEnergy);
            case PromoteAction promote -> resolvePromotion(state, promote);
            case TakePrizeAction takePrize -> resolvePrizeTake(state, takePrize);
            case DeckSearchResultAction deckSearch -> resolveDeckSearch(state, deckSearch);
            case EvolveAction evolveAction -> evolve(state, evolveAction);
            case UseAbilityAction useAbility -> useAbility(state, useAbility);
            case RetreatAction retreat -> resolveRetreat(state, retreat);
        };
    }

    /** Whether the engine is currently paused on a player decision (#407 / #409 / #464). */
    private static boolean isFlowPaused(GameState state) {
        TurnPhase phase = state.getCurrentPhase();
        return phase == TurnPhase.AWAIT_REPLACEMENT
                || phase == TurnPhase.AWAIT_PRIZE_SELECTION
                || phase == TurnPhase.AWAIT_FORCED_SWITCH
                || phase == TurnPhase.AWAIT_DECK_SEARCH;
    }

    @Override
    public void startTurn(GameState state) {
        boolean wasFinished = state.getMatchState() == MatchState.FINISHED;
        turnManager.startTurn(state);
        if (state.getMatchState() != MatchState.FINISHED) {
            turnManager.advancePhase(state);
        }
        emitMatchFinishedIfTransitioned(state, wasFinished);
    }

    @Override
    public void endTurn(GameState state) {
        boolean wasFinished = state.getMatchState() == MatchState.FINISHED;
        turnManager.endTurn(state);
        emitMatchFinishedIfTransitioned(state, wasFinished);
    }

    /**
     * #452 — emits a {@link MatchFinishedEvent} when this entry point observed the
     * {@code ACTIVE → FINISHED} transition on {@code state}. The reason is recovered
     * by re-running {@link VictoryConditionChecker} (idempotent, pure over state).
     * Inner methods that call back into {@link #endTurn(GameState)} or {@link
     * #startTurn(GameState)} after the match already finished see {@code wasFinished
     * == true} and skip the emit, so the event fires exactly once per transition.
     */
    private void emitMatchFinishedIfTransitioned(GameState state, boolean wasFinished) {
        if (wasFinished || state.getMatchState() != MatchState.FINISHED) {
            return;
        }
        VictoryResult result = victoryConditionChecker.check(state).orElse(null);
        VictoryReason reason = result == null ? null : result.reason();
        if (reason == VictoryReason.SUDDEN_DEATH) {
            state.setMatchState(MatchState.ACTIVE);
            suddenDeathRound++;
            eventPublisher.publish(new SuddenDeathRoundStartEvent(suddenDeathRound));
            boardResetter.reset(state);
            return;
        }
        Player winner = result == null ? null : result.winner();
        eventPublisher.publish(new MatchFinishedEvent(winner, reason));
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
        TargetRef[] targets = action.targets().toArray(new TargetRef[0]);
        EffectContext context;
        if (action.discardTargetCardId() != null) {
            context = EffectContext.withDiscardTarget(action.discardTargetCardId(), targets);
        } else if (action.deckTargetCardIds() != null && !action.deckTargetCardIds().isEmpty()) {
            context = EffectContext.withDeckTargets(action.deckTargetCardIds());
        } else {
            context = EffectContext.of(targets);
        }
        return trainerEffectExecutor.execute(state, action.trainerCard(), context);
    }

    private ValidationResult resolveEndTurn(GameState state) {
        endTurnAndStartNext(state);
        return ValidationResult.ok();
    }

    /**
     * Cierra el turno actual y arranca el del rival cuando la partida sigue ACTIVA.
     * Compartido entre {@code EndTurnAction} (jugador termina su turno explícito) y
     * la rama de {@code AttackAction} de #406 (atacar cierra el turno automáticamente).
     *
     * <p>#407 — si {@code endTurn} detectó un KO por status effects y dejó la fase
     * en {@link TurnPhase#AWAIT_REPLACEMENT}, NO se arranca el siguiente turno:
     * el handler de {@code PromoteAction} retoma el flujo una vez que la
     * promoción se complete.</p>
     */
    private void endTurnAndStartNext(GameState state) {
        endTurn(state);
        if (state.getMatchState() == MatchState.FINISHED) {
            return;
        }
        // #407 / #409 — endTurn → BetweenTurnsState puede haber paused el flujo
        // (KO por status effects que devenga premio o reemplazo). En ese caso
        // no arrancamos el siguiente turno: el handler del action paused resume.
        if (isFlowPaused(state)) {
            return;
        }
        startTurn(state);
    }

    /**
     * #407 / #464 — dispatches a {@link PromoteAction} to the correct handler
     * depending on the current pause phase.
     * <ul>
     *   <li>{@link TurnPhase#AWAIT_REPLACEMENT} — KO replacement: bench → empty active.</li>
     *   <li>{@link TurnPhase#AWAIT_FORCED_SWITCH} — Whirlwind swap: bench ↔ current active.</li>
     * </ul>
     */
    private ValidationResult resolvePromotion(GameState state, PromoteAction action) {
        if (state.getCurrentPhase() == TurnPhase.AWAIT_FORCED_SWITCH) {
            return resolveForcedSwitch(state, action);
        }
        PlayerState board = state.getPlayers().get(action.actor());
        CardInPlay promoted = board.getBench().remove(action.benchIndex());
        board.setActivePokemon(promoted);
        state.getPendingPromotions().remove(action.actor());
        if (state.getPendingPromotions().isEmpty()) {
            // Si el AWAIT_REPLACEMENT vino de un ataque, el turno del atacante
            // aún no se cerró: hay que cerrarlo y arrancar el del rival. Si vino
            // del BetweenTurns, el turno ya estaba terminando y solo falta pasar
            // al rival + startTurn; endTurnAndStartNext re-corre BetweenTurnsState
            // pero sobre el activo recién promovido (sin condiciones), o sobre el
            // del atacante (que ahora SÍ recibe sus status effects).
            if (state.getPendingForcedSwitch() != null) {
                state.setCurrentPhase(TurnPhase.AWAIT_FORCED_SWITCH);
            } else if (state.getPendingDeckSearch() != null) {
                state.setCurrentPhase(TurnPhase.AWAIT_DECK_SEARCH);
            } else {
                endTurnAndStartNext(state);
            }
        }
        return ValidationResult.ok();
    }

    /**
     * #464 — resolves a forced-switch {@link PromoteAction}: swaps the chosen
     * bench Pokémon into the Active slot and puts the previous Active onto the
     * bench at the vacated index.
     */
    private ValidationResult resolveForcedSwitch(GameState state, PromoteAction action) {
        PlayerState board = state.getPlayers().get(action.actor());
        int idx = action.benchIndex();
        CardInPlay incoming = board.getBench().get(idx);
        board.getBench().set(idx, board.getActivePokemon());
        board.setActivePokemon(incoming);
        eventPublisher.publish(new ForcedSwitchResolvedEvent(
                action.actor(), action.actor().opponent(), incoming == null ? null : incoming.getCard()));
        state.setPendingForcedSwitch(null);
        // Defensive clear of ability-trigger discriminators (#505).
        // Forced-switch never follows an ability-triggered deck search, but clearing
        // defensively prevents stale state if the phase queue is ever reordered.
        state.setPendingTriggerKind(null);
        state.setPendingTriggerSource(null);
        if (state.getPendingDeckSearch() != null) {
            state.setCurrentPhase(TurnPhase.AWAIT_DECK_SEARCH);
        } else {
            endTurnAndStartNext(state);
        }
        return ValidationResult.ok();
    }

    /**
     * #464 — resolves a deck-search {@link DeckSearchResultAction}: removes the
     * selected cards from the actor's deck, places them at the destination
     * specified by the pending {@link DeckSearchSpec}, and shuffles the remainder.
     */
    private ValidationResult resolveDeckSearch(GameState state, DeckSearchResultAction action) {
        DeckSearchSpec spec = state.getPendingDeckSearch();
        PlayerState board = state.getPlayers().get(action.actor());
        Deque<Card> deck = board.getDeckPile();

        // Resolve and remove from deck; validator already confirmed existence and filter.
        List<Card> selected = action.selectedCardIds().stream()
                .map(id -> {
                    Card found = deck.stream().filter(c -> id.equals(c.getId())).findFirst()
                            .orElseThrow(() -> new IllegalStateException(
                                    "Card " + id + " not in deck during resolution"));
                    deck.remove(found);
                    return found;
                })
                .toList();

        switch (spec.destination()) {
            case HAND -> board.getHand().addAll(selected);
            case BENCH -> placeToBench(board, selected);
            case ATTACH_TO_ANY -> attachToTargets(state, action, selected);
            // #505 — Inkay's Upside-Down Evolution: in-place evolve the source slot.
            case EVOLVE_FROM_DECK -> {
                BoardPosition src = state.getPendingTriggerSource() != null
                        ? state.getPendingTriggerSource() : BoardPosition.active();
                applyEvolutionToSlot(resolveTargetSlot(board, src), selected.get(0), board);
            }
        }

        deckShuffler.shuffle(deck);
        eventPublisher.publish(new DeckSearchResolvedEvent(
                action.actor(),
                state.getPendingDeckSearchAttackName(),
                selected.stream().map(Card::getName).toList(),
                spec.destination().name()));
        state.setPendingDeckSearch(null);
        state.setPendingDeckSearchAttackName(null);
        // Clear ability-trigger discriminators set by UpsideDownEvolutionEffect (#505).
        // No-op when null (attack-path deck searches never set these fields).
        state.setPendingTriggerKind(null);
        state.setPendingTriggerSource(null);
        endTurnAndStartNext(state);
        return ValidationResult.ok();
    }

    private static void placeToBench(PlayerState board, List<Card> cards) {
        List<CardInPlay> bench = board.getBench();
        for (Card card : cards) {
            boolean placed = false;
            for (int i = 0; i < bench.size(); i++) {
                if (bench.get(i) == null) {
                    bench.set(i, CardInPlay.builder().card(card).build());
                    placed = true;
                    break;
                }
            }
            if (!placed && bench.size() < 5) {
                bench.add(CardInPlay.builder().card(card).build());
            }
        }
    }

    private void attachToTargets(GameState state, DeckSearchResultAction action, List<Card> cards) {
        PlayerState board = state.getPlayers().get(action.actor());
        for (int i = 0; i < cards.size(); i++) {
            Card energy = cards.get(i);
            TargetRef target = action.attachTargets().get(i);
            CardInPlay pokemon = resolveTargetSlot(
                    state.getPlayers().get(target.owner()), target.position());
            if (pokemon != null) {
                pokemon.getAttachedEnergies().add(energy);
            }
        }
    }

    /**
     * #409 — el atacante elige una carta de su pila de premios. La mueve a su
     * mano y emite {@link PrizeTakenEvent}. Si era la última pendiente, encadena
     * con AWAIT_REPLACEMENT (si quedó alguien KO'd por promover) o cierra el
     * turno y arranca el del rival.
     */
    private ValidationResult resolvePrizeTake(GameState state, TakePrizeAction action) {
        PlayerState board = state.getPlayers().get(action.actor());
        Card prize = board.getPrizeCards().remove(action.prizeIndex());
        board.getHand().add(prize);
        state.setPendingPrizeSelections(state.getPendingPrizeSelections() - 1);
        eventPublisher.publish(new PrizeTakenEvent(action.actor(), board.getPrizeCards().size()));

        // #449 — si el atacante tomó su último premio gana por PRIZES (RF-01f). Sale
        // antes de seguir drenando la cola: no tiene sentido encadenar AWAIT_REPLACEMENT
        // sobre una partida ya terminada.
        if (victoryConditionChecker.check(state).isPresent()) {
            state.setMatchState(MatchState.FINISHED);
            return ValidationResult.ok();
        }

        if (state.getPendingPrizeSelections() > 0) {
            // Quedan premios por elegir (KOs simultáneos). Mantenemos la pausa.
            return ValidationResult.ok();
        }
        // Drenamos AWAIT_PRIZE_SELECTION. Orden: REPLACEMENT → FORCED_SWITCH → DECK_SEARCH → endTurn.
        if (!state.getPendingPromotions().isEmpty()) {
            state.setCurrentPhase(TurnPhase.AWAIT_REPLACEMENT);
        } else if (state.getPendingForcedSwitch() != null) {
            state.setCurrentPhase(TurnPhase.AWAIT_FORCED_SWITCH);
        } else if (state.getPendingDeckSearch() != null) {
            state.setCurrentPhase(TurnPhase.AWAIT_DECK_SEARCH);
        } else {
            endTurnAndStartNext(state);
        }
        return ValidationResult.ok();
    }

    private ValidationResult placeBasic(GameState state, PlaceBasicAction action) {
        PlayerState ps = state.getPlayers().get(action.actor());
        ps.getHand().remove(action.card());
        List<CardInPlay> bench = ps.getBench();
        while (bench.size() <= action.benchIndex()) {
            bench.add(null);
        }
        CardInPlay placed = CardInPlay.builder()
                .card(action.card())
                .enteredPlayThisTurn(true)
                .build();
        bench.set(action.benchIndex(), placed);
        // Sweet Veil sweep: if the placed card itself has a passive onEnterPlay hook (#506).
        PassiveContext ctx = PassiveContext.builder()
                .attackerSide(ps)
                .eventPublisher(eventPublisher)
                .build();
        passiveRegistry.fireOnEnterPlay(ctx, placed);
        return ValidationResult.ok();
    }

    private ValidationResult evolve(GameState state, EvolveAction action) {
        PlayerState ps = state.getPlayers().get(action.actor());
        ps.getHand().remove(action.evolutionCard());
        CardInPlay target = resolveTargetSlot(ps, action.target());
        applyEvolutionToSlot(target, action.evolutionCard(), ps);
        return ValidationResult.ok();
    }

    /**
     * Mutates {@code slot} in-place: swaps the card, clears status conditions,
     * marks the slot as having entered play this turn, and fires
     * {@link PassiveAbilityRegistry#fireOnEnterPlay} so passive hooks trigger.
     *
     * <p>Called from both {@link #evolve} (normal hand-evolution) and the
     * {@code EVOLVE_FROM_DECK} branch of {@link #resolveDeckSearch} (Inkay's
     * Upside-Down Evolution, #505).</p>
     */
    private void applyEvolutionToSlot(CardInPlay slot, Card evolutionCard, PlayerState ps) {
        slot.setCard(evolutionCard);
        slot.getConditions().clear();
        slot.setEnteredPlayThisTurn(true);
        // Sweet Veil sweep: if the evolution card has a passive onEnterPlay hook (#506).
        PassiveContext ctx = PassiveContext.builder()
                .attackerSide(ps)
                .eventPublisher(eventPublisher)
                .build();
        passiveRegistry.fireOnEnterPlay(ctx, slot);
    }

    private ValidationResult attachEnergy(GameState state, AttachEnergyAction action) {
        PlayerState ps = state.getPlayers().get(action.actor());
        ps.getHand().remove(action.energyCard());
        CardInPlay target = resolveTargetSlot(ps, action.target());
        target.getAttachedEnergies().add(action.energyCard());
        ps.setEnergyAttachedThisTurn(true);
        eventPublisher.publish(new EnergyAttachedEvent(action.actor(), action.energyCard(), target.getCard()));
        if (isRainbowEnergy(action.energyCard())) {
            applyEffectDamage(target, 10);
            eventPublisher.publish(new EffectDamageEvent(
                    action.actor(), target.getCard(), 10, action.energyCard().getName()));
            resolveKnockoutsAfterEffectDamage(state);
        }
        // Sweet Veil sweep: any passive onEnergyAttached hooks on this side (#506).
        PassiveContext ctx = PassiveContext.builder()
                .attackerSide(ps)
                .eventPublisher(eventPublisher)
                .build();
        passiveRegistry.fireOnEnergyAttached(ctx, ps, target);
        return ValidationResult.ok();
    }

    private static boolean isRainbowEnergy(Card card) {
        return card != null && "Rainbow Energy".equals(card.getName());
    }

    private static void applyEffectDamage(CardInPlay pokemon, int hp) {
        if (pokemon == null || hp <= 0) {
            return;
        }
        pokemon.setDamageCounters(pokemon.getDamageCounters() + hp / 10);
    }

    private void resolveKnockoutsAfterEffectDamage(GameState state) {
        KnockoutOutcome outcome = knockoutResolver.resolve(state);
        publishKnockouts(outcome);
        if (victoryConditionChecker.check(state).isPresent()) {
            state.setMatchState(MatchState.FINISHED);
            return;
        }
        if (!outcome.awaitingActiveReplacement().isEmpty()) {
            state.setPendingPromotions(java.util.EnumSet.copyOf(outcome.awaitingActiveReplacement()));
        }
        // #537 — EX y MEGA_EX otorgan 2 premios; el resto otorga 1 (PrizeReward).
        int prizesOwed = outcome.knockouts().stream()
                .filter(KnockoutEvent::prizeTaken)
                .mapToInt(ko -> PrizeReward.forKnockout(ko.pokemon().getType()))
                .sum();
        if (prizesOwed > 0) {
            state.setPendingPrizeSelections(state.getPendingPrizeSelections() + prizesOwed);
            state.setCurrentPhase(TurnPhase.AWAIT_PRIZE_SELECTION);
        } else if (!state.getPendingPromotions().isEmpty()) {
            state.setCurrentPhase(TurnPhase.AWAIT_REPLACEMENT);
        }
    }

    private void publishKnockouts(KnockoutOutcome outcome) {
        for (KnockoutEvent ko : outcome.knockouts()) {
            eventPublisher.publish(new KnockedOutEvent(
                    ko.owner(), ko.pokemon(), ko.fromActive(),
                    outcome.isAwaitingReplacement(ko.owner())));
        }
    }

    private static CardInPlay resolveTargetSlot(PlayerState ps, BoardPosition pos) {
        return switch (pos.slot()) {
            case ACTIVE -> ps.getActivePokemon();
            case BENCH -> {
                int i = pos.benchIndex();
                yield (i >= 0 && i < ps.getBench().size()) ? ps.getBench().get(i) : null;
            }
        };
    }

    private ValidationResult useAbility(GameState state, UseAbilityAction action) {
        PlayerState ps = state.getPlayers().get(action.actor());
        CardInPlay source = resolveTargetSlot(ps, action.source());
        if (source == null) {
            return ValidationResult.invalid("No Pokemon found at ability source.");
        }
        Ability ability = source.getCard().getAbilities().stream()
                .filter(a -> a.getName().equals(action.abilityId()))
                .findFirst()
                .orElse(null);
        if (ability == null) {
            return ValidationResult.invalid("Ability " + action.abilityId() + " does not exist on this Pokemon.");
        }
        AbilityEffectStrategy strategy = abilityEffectRegistry.find(ability);
        if (strategy == NoAbilityEffect.INSTANCE) {
            return ValidationResult.invalid("Ability " + ability.getName() + " is not supported by the engine.");
        }
        EffectContext ctx = EffectContext.forAbility(
                action.targets(), action.handDiscardCardId(), action.source());
        try {
            strategy.apply(state, ctx);
        } catch (AbilityEffectException ex) {
            return ValidationResult.invalid(ex.getMessage());
        }
        // Mark-used and event fire unconditionally after strategy returns —
        // even when the strategy paused flow (e.g. UpsideDownEvolutionEffect sets
        // AWAIT_DECK_SEARCH) so the FE always receives AbilityUsedEvent before the
        // deck-search prompt (#505).
        source.getAbilitiesUsedThisTurn().add(action.abilityId());
        eventPublisher.publish(new AbilityUsedEvent(
                action.actor(), source.getCard().getName(), ability.getName()));
        return ValidationResult.ok();
    }
    private ValidationResult resolveRetreat(GameState state, RetreatAction action) {
        PlayerState ps = state.getPlayers().get(action.actor());
        CardInPlay active = ps.getActivePokemon();

        for (Card energy : action.energiesToDiscard()) {
            if (active.getAttachedEnergies().remove(energy)) {
                ps.getDiscardPile().add(energy);
            }
        }

        int benchIdx = action.replacement().benchIndex();
        CardInPlay incoming = ps.getBench().get(benchIdx);
        ps.getBench().set(benchIdx, active);
        ps.setActivePokemon(incoming);
        ps.setRetreatedThisTurn(true);

        return ValidationResult.ok();
    }

    private static ValidationResult unsupported(PlayerAction action) {
        return ValidationResult.invalid(
                "Action " + action.type() + " is not yet supported by the engine");
    }
}
