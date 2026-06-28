
package ar.edu.utn.frc.tup.piii.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.action.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.DeckSearchResultAction;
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
import ar.edu.utn.frc.tup.piii.engine.attack.AttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.attack.DefaultAttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackResolution;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.EnergyTransfer;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor;
import ar.edu.utn.frc.tup.piii.engine.event.AbilityUsedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.AttackResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.DefaultMatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.EffectDamageEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyAttachedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.KnockedOutEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventType;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.event.SuddenDeathRoundStartEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.DefaultKnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.validation.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryReason;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveContext;
import ar.edu.utn.frc.tup.piii.engine.action.DeckSearchResultAction;
import ar.edu.utn.frc.tup.piii.engine.effect.CardFilter;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TriggerKind;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.ArrayDeque;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * The {@code DefaultGameEngine} facade (RNF-04) coordinates the engine islands.
 * It validates every action first, then dispatches by {@link PlayerAction} type:
 * attacks flow through damage → KO → events, Trainers through the executor, and
 * unsupported actions are rejected without mutating the state.
 *
 * <p>Collaborators are mocked to assert the wiring; the {@link KnockoutResolver}
 * is a spy over the real {@link DefaultKnockoutResolver} so the KO aftermath
 * (discard + prize + cleared Active) actually happens and stays verifiable.</p>
 */
class DefaultGameEngineTest {

    private static final Attack ATTACK = Attack.builder().name("Tackle").build();

    private RuleValidator ruleValidator;
    private DamageCalculator damageCalculator;
    private KnockoutResolver knockoutResolver;
    private TrainerEffectExecutor trainerEffectExecutor;
    private TurnManager turnManager;
    private VictoryConditionChecker victoryConditionChecker;
    private SuddenDeathBoardResetter boardResetter;

    private DefaultGameEngine engine;

    @BeforeEach
    void setUp() {
        ruleValidator = mock(RuleValidator.class);
        damageCalculator = mock(DamageCalculator.class);
        knockoutResolver = spy(new DefaultKnockoutResolver());
        trainerEffectExecutor = mock(TrainerEffectExecutor.class);
        turnManager = mock(TurnManager.class);
        victoryConditionChecker = mock(VictoryConditionChecker.class);
        boardResetter = mock(SuddenDeathBoardResetter.class);
        MatchEventPublisher eventPublisher = new DefaultMatchEventPublisher();
        PassiveAbilityRegistry passiveRegistry = new PassiveAbilityRegistry(Map.of());
        AttackProcessor attackProcessor =
                new DefaultAttackProcessor(
                        damageCalculator, knockoutResolver, victoryConditionChecker, eventPublisher,
                        passiveRegistry, mock(CoinFlipper.class));
        engine = new DefaultGameEngine(
                ruleValidator, attackProcessor, trainerEffectExecutor,
                new AbilityEffectRegistry(Map.of()),
                turnManager, victoryConditionChecker, eventPublisher, knockoutResolver, boardResetter,
                mock(ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler.class),
                passiveRegistry);
    }

    // --- validation gate -----------------------------------------------------

    @Test
    void rejectsAnIllegalActionWithoutTouchingAnyCollaboratorOrState() {
        CardInPlay defender = inPlay(pokemon("def", 60));
        GameState state = stateWith(inPlay(pokemon("att", 60)), defender);
        PlayerAction action = new AttackAction(Player.ONE, ATTACK);
        when(ruleValidator.validate(state, action))
                .thenReturn(ValidationResult.invalid("not your turn"));

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).isEqualTo("not your turn");
        assertThat(defender.getDamageCounters()).isZero();
        verifyNoInteractions(damageCalculator, trainerEffectExecutor, turnManager);
        verify(knockoutResolver, never()).resolve(any());
    }

    // --- dispatch ------------------------------------------------------------

    @Test
    void routesAttackActionToTheDamageCalculator() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));
        List<TargetRef> targets = List.of(TargetRef.active(Player.TWO));
        AttackAction action = new AttackAction(Player.ONE, ATTACK, targets);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());
        when(damageCalculator.compute(state, ATTACK, targets)).thenReturn(new AttackResolution(0, 0));

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        verify(damageCalculator).compute(state, ATTACK, targets);
        verify(knockoutResolver).resolve(state);
    }

    @Test
    void routesTrainerActionToTheExecutorWithAnEffectContextBuiltFromTargets() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));
        Card trainer = Card.builder().id("xy1-100").name("Super Potion").build();
        List<TargetRef> targets = List.of(TargetRef.active(Player.ONE));
        PlayTrainerAction action = new PlayTrainerAction(Player.ONE, trainer, targets);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());
        when(trainerEffectExecutor.execute(eq(state), eq(trainer), any(EffectContext.class)))
                .thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        ArgumentCaptor<EffectContext> ctx = ArgumentCaptor.forClass(EffectContext.class);
        verify(trainerEffectExecutor).execute(eq(state), eq(trainer), ctx.capture());
        assertThat(ctx.getValue().targets()).isEqualTo(targets);
    }

    @Test
    void propagatesTheTrainerExecutorValidationResult() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));
        Card trainer = Card.builder().id("xy1-100").name("Bad Trainer").build();
        PlayTrainerAction action = new PlayTrainerAction(Player.ONE, trainer);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());
        when(trainerEffectExecutor.execute(eq(state), eq(trainer), any(EffectContext.class)))
                .thenReturn(ValidationResult.invalid("no effect registered"));

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).isEqualTo("no effect registered");
    }

    @Test
    void useAbilityActionExecutesRegisteredStrategyAndMarksAbilityUsed() {
        CardInPlay attacker = inPlay(pokemonWithAbility("delphox", "Delphox", "Mystical Fire", AbilityType.ACTIVATED));
        GameState state = stateWith(attacker, inPlay(pokemon("def", 60)));
        UseAbilityAction action = new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire");
        List<String> calls = new ArrayList<>();
        AbilityEffectStrategy strategy = (s, ctx) -> {
            calls.add("called");
            // ctx now reflects action fields (forAbility factory) — not EffectContext.none()
            s.getPlayers().get(Player.ONE).getHand().add(pokemon("drawn", 40));
        };
        MatchEventPublisher abilityEvents = new DefaultMatchEventPublisher();
        List<MatchEvent> published = new ArrayList<>();
        abilityEvents.register(published::add);
        DefaultGameEngine abilityEngine = engineWithAbilityRegistry(
                new AbilityEffectRegistry(Map.of("Mystical Fire", strategy)), abilityEvents);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = abilityEngine.play(state, action);

        assertThat(result.valid()).isTrue();
        assertThat(calls).containsExactly("called");
        assertThat(attacker.getAbilitiesUsedThisTurn()).containsExactly("Mystical Fire");
        assertThat(state.getPlayers().get(Player.ONE).getHand()).extracting(Card::getId)
                .contains("drawn");
        assertThat(published).hasSize(1);
        AbilityUsedEvent event = (AbilityUsedEvent) published.get(0);
        assertThat(event.actor()).isEqualTo(Player.ONE);
        assertThat(event.sourceCardName()).isEqualTo("Delphox");
        assertThat(event.abilityName()).isEqualTo("Mystical Fire");
    }

    /**
     * T12 — useAbility() must build the EffectContext from the action fields
     * (forAbility factory) instead of EffectContext.none(), so strategies receive
     * the player's picker selections.
     */
    @Test
    void useAbilityBuildsContextFromAction() {
        CardInPlay attacker = inPlay(pokemonWithAbility("greninja", "Greninja", "Water Shuriken", AbilityType.ACTIVATED));
        GameState state = stateWith(attacker, inPlay(pokemon("def", 60)));
        List<TargetRef> targets = List.of(TargetRef.active(Player.TWO));
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Water Shuriken", targets, "we-1");
        List<EffectContext> capturedCtx = new ArrayList<>();
        AbilityEffectStrategy strategy = (s, ctx) -> capturedCtx.add(ctx);
        DefaultGameEngine eng = engineWithAbilityRegistry(
                new AbilityEffectRegistry(Map.of("Water Shuriken", strategy)));
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        eng.play(state, action);

        assertThat(capturedCtx).hasSize(1);
        EffectContext ctx = capturedCtx.get(0);
        assertThat(ctx.targets()).isEqualTo(targets);
        assertThat(ctx.handDiscardTarget()).isPresent().contains("we-1");
        assertThat(ctx.abilitySource()).isPresent().contains(BoardPosition.active());
    }

    @Test
    void useAbilityActionRejectsActivatedAbilityWithoutRegisteredStrategy() {
        CardInPlay attacker = inPlay(pokemonWithAbility("delphox", "Delphox", "Mystical Fire", AbilityType.ACTIVATED));
        GameState state = stateWith(attacker, inPlay(pokemon("def", 60)));
        UseAbilityAction action = new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire");
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("not supported");
        assertThat(attacker.getAbilitiesUsedThisTurn()).isEmpty();
    }

    @Test
    void routesEndTurnActionThroughTheTurnManager() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));
        PlayerAction action = new ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction(Player.ONE);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        verify(turnManager).endTurn(state);
        verify(turnManager).startTurn(state);
        verify(turnManager).advancePhase(state);
    }

    @Test
    void endTurnAction_matchAlreadyFinished_skipsStartTurn() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));
        state.setMatchState(MatchState.FINISHED);
        PlayerAction action = new ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction(Player.ONE);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        engine.play(state, action);

        verify(turnManager).endTurn(state);
        verify(turnManager, never()).startTurn(state);
        verify(turnManager, never()).advancePhase(state);
    }

    @Test
    void startTurn_delegatesToTurnManagerAndAdvancesPhase() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));

        engine.startTurn(state);

        verify(turnManager).startTurn(state);
        verify(turnManager).advancePhase(state);
    }

    @Test
    void placeBasicAction_movesCardFromHandToBench() {
        Card basic = Card.builder().id("b1").name("Bulbasaur").type(CardType.POKEMON_BASICO).build();
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));
        PlayerState ps = state.getPlayers().get(Player.ONE);
        ps.getHand().add(basic);
        PlaceBasicAction action = new PlaceBasicAction(Player.ONE, basic, 2);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        assertThat(ps.getHand()).doesNotContain(basic);
        assertThat(ps.getBench().get(2)).isNotNull();
        assertThat(ps.getBench().get(2).getCard()).isSameAs(basic);
        assertThat(ps.getBench().get(2).isEnteredPlayThisTurn()).isTrue();
    }

    @Test
    void attachEnergyAction_attachesToActiveAndSetsFlag() {
        Card energy = Card.builder().id("e1").name("Fire Energy").type(CardType.ENERGIA_BASICA).build();
        CardInPlay attacker = inPlay(pokemon("att", 60));
        GameState state = stateWith(attacker, inPlay(pokemon("def", 60)));
        PlayerState ps = state.getPlayers().get(Player.ONE);
        ps.getHand().add(energy);
        AttachEnergyAction action = new AttachEnergyAction(Player.ONE, energy, BoardPosition.active());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        assertThat(ps.getHand()).doesNotContain(energy);
        assertThat(attacker.getAttachedEnergies()).contains(energy);
        assertThat(ps.isEnergyAttachedThisTurn()).isTrue();
    }

    @Test
    void rainbowEnergyAttachDealsTenDamageAndPublishesEventsInOrder() {
        Card rainbow = Card.builder().id("xy1-rainbow").name("Rainbow Energy")
                .type(CardType.ENERGIA_ESPECIAL).build();
        CardInPlay attacker = inPlay(pokemon("Pikachu", 60));
        GameState state = stateWith(attacker, inPlay(pokemon("def", 60)));
        PlayerState ps = state.getPlayers().get(Player.ONE);
        ps.setBench(new ArrayList<>(List.of(inPlay(pokemon("bench-one", 60)))));
        ps.getHand().add(rainbow);
        List<MatchEvent> published = new ArrayList<>();
        engine.register(published::add);
        AttachEnergyAction action = new AttachEnergyAction(Player.ONE, rainbow, BoardPosition.active());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        assertThat(ps.getHand()).doesNotContain(rainbow);
        assertThat(attacker.getAttachedEnergies()).contains(rainbow);
        assertThat(attacker.getDamageCounters()).isEqualTo(1);
        assertThat(published).extracting(MatchEvent::type)
                .containsExactly(MatchEventType.ENERGY_ATTACHED, MatchEventType.EFFECT_DAMAGE);
        EnergyAttachedEvent attached = (EnergyAttachedEvent) published.get(0);
        assertThat(attached.energy()).isSameAs(rainbow);
        assertThat(attached.target()).isSameAs(attacker.getCard());
        EffectDamageEvent damage = (EffectDamageEvent) published.get(1);
        assertThat(damage.pokemon()).isSameAs(attacker.getCard());
        assertThat(damage.hpDamage()).isEqualTo(10);
        assertThat(damage.sourceName()).isEqualTo("Rainbow Energy");
    }

    @Test
    void rainbowEnergyAttachResolvesKnockoutImmediately() {
        Card rainbow = Card.builder().id("xy1-rainbow").name("Rainbow Energy")
                .type(CardType.ENERGIA_ESPECIAL).build();
        CardInPlay attacker = inPlay(pokemon("Pikachu", 10));
        GameState state = stateWith(attacker, inPlay(pokemon("def", 60)));
        PlayerState ps = state.getPlayers().get(Player.ONE);
        ps.setBench(new ArrayList<>(List.of(inPlay(pokemon("bench-one", 60)))));
        ps.getHand().add(rainbow);
        List<MatchEvent> published = new ArrayList<>();
        engine.register(published::add);
        AttachEnergyAction action = new AttachEnergyAction(Player.ONE, rainbow, BoardPosition.active());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        assertThat(ps.getActivePokemon()).isNull();
        assertThat(ps.getDiscardPile()).contains(attacker.getCard());
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.AWAIT_REPLACEMENT);
        assertThat(published).extracting(MatchEvent::type)
                .containsExactly(MatchEventType.ENERGY_ATTACHED, MatchEventType.EFFECT_DAMAGE,
                        MatchEventType.KNOCKOUT);
    }

    @Test
    void rainbowEnergyAttachedOutsideManualActionDoesNotDealDamage() {
        Card rainbow = Card.builder().id("xy1-rainbow").name("Rainbow Energy")
                .type(CardType.ENERGIA_ESPECIAL).build();
        CardInPlay target = inPlay(pokemon("Pikachu", 60));

        EnergyTransfer.attach(target, rainbow);

        assertThat(target.getAttachedEnergies()).contains(rainbow);
        assertThat(target.getDamageCounters()).isZero();
    }

    // --- retreat -------------------------------------------------------------

    @Test
    void retreatAction_swapsActiveWithBenchPokemon() {
        CardInPlay original = inPlay(pokemon("charmander", 70));
        CardInPlay benched = inPlay(pokemon("bulbasaur", 70));
        GameState state = stateWith(original, inPlay(pokemon("squirtle", 70)));
        PlayerState ps = state.getPlayers().get(Player.ONE);
        ps.getBench().add(null);
        ps.getBench().add(benched);
        RetreatAction action = new RetreatAction(Player.ONE, BoardPosition.bench(1), List.of());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        assertThat(ps.getActivePokemon()).isSameAs(benched);
        assertThat(ps.getBench().get(1)).isSameAs(original);
    }

    @Test
    void retreatAction_discardsChosenEnergiesFromActive() {
        Card fireEnergy = Card.builder().id("e1").name("Fire Energy").type(CardType.ENERGIA_BASICA).build();
        Card waterEnergy = Card.builder().id("e2").name("Water Energy").type(CardType.ENERGIA_BASICA).build();
        CardInPlay active = inPlay(pokemon("charizard", 120));
        active.getAttachedEnergies().add(fireEnergy);
        active.getAttachedEnergies().add(waterEnergy);
        GameState state = stateWith(active, inPlay(pokemon("squirtle", 70)));
        PlayerState ps = state.getPlayers().get(Player.ONE);
        CardInPlay benched = inPlay(pokemon("bulbasaur", 70));
        ps.getBench().add(benched);
        RetreatAction action = new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of(fireEnergy));
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        engine.play(state, action);

        assertThat(active.getAttachedEnergies()).doesNotContain(fireEnergy);
        assertThat(active.getAttachedEnergies()).contains(waterEnergy);
        assertThat(ps.getDiscardPile()).contains(fireEnergy);
        assertThat(ps.getDiscardPile()).doesNotContain(waterEnergy);
    }

    @Test
    void retreatAction_setsRetreatedThisTurnFlag() {
        CardInPlay active = inPlay(pokemon("pikachu", 60));
        GameState state = stateWith(active, inPlay(pokemon("squirtle", 70)));
        PlayerState ps = state.getPlayers().get(Player.ONE);
        ps.getBench().add(inPlay(pokemon("raichu", 90)));
        RetreatAction action = new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        assertThat(ps.isRetreatedThisTurn()).isFalse();
        engine.play(state, action);
        assertThat(ps.isRetreatedThisTurn()).isTrue();
    }

    @Test
    void retreatAction_zeroCostSwapsWithoutTouchingEnergies() {
        Card energy = Card.builder().id("e1").name("Fire Energy").type(CardType.ENERGIA_BASICA).build();
        CardInPlay active = inPlay(pokemon("jigglypuff", 60));
        active.getAttachedEnergies().add(energy);
        GameState state = stateWith(active, inPlay(pokemon("squirtle", 70)));
        PlayerState ps = state.getPlayers().get(Player.ONE);
        CardInPlay benched = inPlay(pokemon("clefairy", 60));
        ps.getBench().add(benched);
        RetreatAction action = new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        engine.play(state, action);

        assertThat(ps.getActivePokemon()).isSameAs(benched);
        assertThat(active.getAttachedEnergies()).containsExactly(energy);
        assertThat(ps.getDiscardPile()).isEmpty();
    }

    // --- attack flow ---------------------------------------------------------

    @Test
    void appliesDamageToTheDefenderWithoutAKnockOut() {
        CardInPlay defender = inPlay(pokemon("def", 60));
        GameState state = stateWith(inPlay(pokemon("att", 60)), defender);
        AttackAction action = new AttackAction(Player.ONE, ATTACK);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());
        when(damageCalculator.compute(state, ATTACK, List.of())).thenReturn(new AttackResolution(40, 0));

        engine.play(state, action);

        assertThat(defender.getDamageCounters()).isEqualTo(4); // 40 HP / 10
        assertThat(state.getPlayers().get(Player.TWO).getActivePokemon()).isSameAs(defender);
        assertThat(state.getPlayers().get(Player.ONE).getPrizeCards()).hasSize(1); // untouched
    }

    @Test
    void appliesAttackerSelfDamageToTheAttacker() {
        CardInPlay attacker = inPlay(pokemon("att", 100));
        GameState state = stateWith(attacker, inPlay(pokemon("def", 60)));
        AttackAction action = new AttackAction(Player.ONE, ATTACK);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());
        when(damageCalculator.compute(state, ATTACK, List.of())).thenReturn(new AttackResolution(0, 30));

        engine.play(state, action);

        assertThat(attacker.getDamageCounters()).isEqualTo(3); // 30 HP / 10
    }

    @Test
    void resolvesALethalAttackTakingAPrizeClearingTheActiveAndAwaitingReplacement() {
        CardInPlay defender = inPlay(pokemon("def", 60));
        GameState state = stateWith(inPlay(pokemon("att", 60)), defender);
        AttackAction action = new AttackAction(Player.ONE, ATTACK);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());
        when(damageCalculator.compute(state, ATTACK, List.of())).thenReturn(new AttackResolution(60, 0));

        engine.play(state, action);

        PlayerState two = state.getPlayers().get(Player.TWO);
        PlayerState one = state.getPlayers().get(Player.ONE);
        assertThat(two.getActivePokemon()).isNull();          // Active slot cleared
        assertThat(two.getDiscardPile()).contains(defender.getCard());
        // #409 — el premio NO se autotomA; queda elegible para que el atacante
        // elija (TakePrizeAction). pendingPrizeSelections cuenta el premio.
        assertThat(one.getPrizeCards())
                .as("#409: la pila de premios queda intacta hasta TakePrize")
                .isNotEmpty();
        assertThat(one.getHand())
                .as("#409: la mano del atacante no se toca hasta TakePrize")
                .isEmpty();
        assertThat(state.getPendingPrizeSelections())
                .as("#409: 1 premio queda pendiente de elegir")
                .isEqualTo(1);
        assertThat(state.getCurrentPhase())
                .as("#409: el flujo pausa en AWAIT_PRIZE_SELECTION (premios > reemplazo)")
                .isEqualTo(TurnPhase.AWAIT_PRIZE_SELECTION);
        assertThat(two.getBench()).isNotEmpty();              // still owes a new Active
    }

    @Test
    @DisplayName("#537 — KO of a POKEMON_EX awards 2 pending prize selections")
    void lethalAttackOnPokemonEx_awardsTwoPrizes() {
        Card defenderCard = Card.builder()
                .id("xy1-12").name("Charizard-EX").hp(180)
                .type(CardType.POKEMON_EX).build();
        CardInPlay defender = inPlay(defenderCard);
        GameState state = stateWith(inPlay(pokemon("att", 60)), defender);
        AttackAction action = new AttackAction(Player.ONE, ATTACK);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());
        when(damageCalculator.compute(state, ATTACK, List.of())).thenReturn(new AttackResolution(180, 0));

        engine.play(state, action);

        assertThat(state.getPendingPrizeSelections())
                .as("#537: noquear un POKEMON_EX otorga 2 premios pendientes")
                .isEqualTo(2);
        assertThat(state.getCurrentPhase())
                .as("#537: el flujo pausa en AWAIT_PRIZE_SELECTION incluso con 2 premios pendientes")
                .isEqualTo(TurnPhase.AWAIT_PRIZE_SELECTION);
    }

    @Test
    @DisplayName("#537 — KO of a MEGA_EX awards 2 pending prize selections")
    void lethalAttackOnMegaEx_awardsTwoPrizes() {
        Card defenderCard = Card.builder()
                .id("xy1-13").name("M Charizard-EX").hp(220)
                .type(CardType.MEGA_EX).build();
        CardInPlay defender = inPlay(defenderCard);
        GameState state = stateWith(inPlay(pokemon("att", 60)), defender);
        AttackAction action = new AttackAction(Player.ONE, ATTACK);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());
        when(damageCalculator.compute(state, ATTACK, List.of())).thenReturn(new AttackResolution(220, 0));

        engine.play(state, action);

        assertThat(state.getPendingPrizeSelections())
                .as("#537: noquear un MEGA_EX otorga 2 premios pendientes")
                .isEqualTo(2);
        assertThat(state.getCurrentPhase())
                .as("#537: el flujo pausa en AWAIT_PRIZE_SELECTION incluso con 2 premios pendientes")
                .isEqualTo(TurnPhase.AWAIT_PRIZE_SELECTION);
    }

    // --- endTurn / checkVictory ---------------------------------------------

    @Test
    void endTurnDelegatesToTheTurnManager() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));

        engine.endTurn(state);

        verify(turnManager).endTurn(state);
    }

    @Test
    void checkVictoryDelegatesToTheVictoryConditionChecker() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));
        VictoryResult victory = new VictoryResult(Player.ONE, VictoryReason.PRIZES_DEPLETED);
        when(victoryConditionChecker.check(state)).thenReturn(Optional.of(victory));

        Optional<VictoryResult> result = engine.checkVictory(state);

        assertThat(result).contains(victory);
    }

    // --- observer ------------------------------------------------------------

    @Test
    void publishesAttackKnockoutAndPrizeEventsToRegisteredListeners() {
        CardInPlay defender = inPlay(pokemon("def", 60));
        GameState state = stateWith(inPlay(pokemon("att", 60)), defender);
        AttackAction action = new AttackAction(Player.ONE, ATTACK);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());
        when(damageCalculator.compute(state, ATTACK, List.of())).thenReturn(new AttackResolution(60, 0));

        List<MatchEvent> received = new ArrayList<>();
        engine.register(received::add);

        engine.play(state, action);

        // #409 — tras el ataque solo se publican ATTACK_RESOLVED + KNOCKOUT.
        // El PRIZE_TAKEN se difiere a la resolución de TakePrizeAction.
        assertThat(received).extracting(MatchEvent::type)
                .containsExactly(
                        MatchEventType.ATTACK_RESOLVED,
                        MatchEventType.KNOCKOUT);
        AttackResolvedEvent attackEvent = (AttackResolvedEvent) received.get(0);
        assertThat(attackEvent.attacker()).isEqualTo(Player.ONE);
        assertThat(attackEvent.defenderDamage()).isEqualTo(60);
        KnockedOutEvent koEvent = (KnockedOutEvent) received.get(1);
        assertThat(koEvent.owner()).isEqualTo(Player.TWO);
        assertThat(koEvent.fromActive()).isTrue();
        assertThat(koEvent.awaitingReplacement()).isTrue();

        // Cuando el atacante despacha TakePrizeAction, ahí sí emitimos PRIZE_TAKEN.
        TakePrizeAction takePrize = new TakePrizeAction(Player.ONE, 0);
        when(ruleValidator.validate(state, takePrize)).thenReturn(ValidationResult.ok());
        engine.play(state, takePrize);

        assertThat(received).extracting(MatchEvent::type)
                .endsWith(MatchEventType.PRIZE_TAKEN);
        PrizeTakenEvent prizeEvent = (PrizeTakenEvent) received.get(received.size() - 1);
        assertThat(prizeEvent.taker()).isEqualTo(Player.ONE);
    }

    @Test
    void publishesForcedSwitchResolvedEvent_onPromoteDuringAwaitForcedSwitch() {
        CardInPlay defenderActive = inPlay(pokemon("def-active", 60));
        CardInPlay defenderBench = inPlay(pokemon("def-bench", 60));
        GameState state = stateWith(inPlay(pokemon("att", 60)), defenderActive);
        state.getPlayers().get(Player.TWO).setBench(new ArrayList<>(List.of(defenderBench)));
        state.setPendingForcedSwitch(Player.TWO);
        state.setCurrentPhase(TurnPhase.AWAIT_FORCED_SWITCH);

        PromoteAction action = new PromoteAction(Player.TWO, 0);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        List<MatchEvent> received = new ArrayList<>();
        engine.register(received::add);

        engine.play(state, action);

        assertThat(received).extracting(MatchEvent::type)
                .contains(MatchEventType.FORCED_SWITCH_RESOLVED);
        ar.edu.utn.frc.tup.piii.engine.event.ForcedSwitchResolvedEvent event = (ar.edu.utn.frc.tup.piii.engine.event.ForcedSwitchResolvedEvent)
                received.stream().filter(e -> e.type() == MatchEventType.FORCED_SWITCH_RESOLVED).findFirst().get();
        assertThat(event.player()).isEqualTo(Player.TWO);
        assertThat(event.defendingPlayer()).isEqualTo(Player.ONE);
        assertThat(event.newActiveCard().getName()).isEqualTo("def-bench");
    }

    @Test
    void publishesDeckSearchResolvedEvent_withAttackName_onDeckSearchResultAction() {
        CardInPlay attActive = inPlay(pokemon("att", 60));
        Card pickedCard = Card.builder().id("pick-1").name("Energy").build();
        GameState state = stateWith(attActive, inPlay(pokemon("def", 60)));
        state.getPlayers().get(Player.ONE).setDeckPile(new java.util.ArrayDeque<>(List.of(pickedCard)));
        state.getPlayers().get(Player.ONE).setHand(new ArrayList<>());
        ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec spec = new ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec(
                1,
                ar.edu.utn.frc.tup.piii.engine.effect.CardFilter.any(),
                ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination.HAND);
        state.setPendingDeckSearch(spec);
        state.setPendingDeckSearchAttackName("Magical Ribbon");
        state.setCurrentPhase(TurnPhase.AWAIT_DECK_SEARCH);

        DeckSearchResultAction action = new DeckSearchResultAction(Player.ONE, List.of("pick-1"), List.of());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        List<MatchEvent> received = new ArrayList<>();
        engine.register(received::add);

        engine.play(state, action);

        assertThat(received).extracting(MatchEvent::type)
                .contains(MatchEventType.DECK_SEARCH_RESOLVED);
        ar.edu.utn.frc.tup.piii.engine.event.DeckSearchResolvedEvent event =
                (ar.edu.utn.frc.tup.piii.engine.event.DeckSearchResolvedEvent)
                received.stream().filter(e -> e.type() == MatchEventType.DECK_SEARCH_RESOLVED).findFirst().get();
        assertThat(event.player()).isEqualTo(Player.ONE);
        assertThat(event.attackName()).isEqualTo("Magical Ribbon");
        assertThat(event.pickedCardNames()).containsExactly("Energy");
        assertThat(event.destination()).isEqualTo("HAND");
        assertThat(state.getPendingDeckSearchAttackName())
                .as("attackName se limpia al resolverse el pause")
                .isNull();
    }

    // --- sudden death --------------------------------------------------------

    @Test
    void suddenDeath_emitsSuddenDeathEventNotMatchFinishedAndResetsBoard() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));
        when(victoryConditionChecker.check(state))
                .thenReturn(Optional.of(new VictoryResult(null, VictoryReason.SUDDEN_DEATH)));
        doAnswer(inv -> { state.setMatchState(MatchState.FINISHED); return null; })
                .when(turnManager).endTurn(state);
        List<MatchEvent> received = new ArrayList<>();
        engine.register(received::add);

        engine.endTurn(state);

        assertThat(state.getMatchState()).isNotEqualTo(MatchState.FINISHED);
        assertThat(received).extracting(MatchEvent::type)
                .contains(MatchEventType.SUDDEN_DEATH_ROUND_START)
                .doesNotContain(MatchEventType.MATCH_FINISHED);
        verify(boardResetter).reset(state);
    }

    @Test
    void suddenDeath_roundNumberIncrementsOnConsecutiveTriggers() {
        GameState state = stateWith(inPlay(pokemon("att", 60)), inPlay(pokemon("def", 60)));
        when(victoryConditionChecker.check(state))
                .thenReturn(Optional.of(new VictoryResult(null, VictoryReason.SUDDEN_DEATH)));
        doAnswer(inv -> { state.setMatchState(MatchState.FINISHED); return null; })
                .when(turnManager).endTurn(state);
        List<MatchEvent> received = new ArrayList<>();
        engine.register(received::add);

        engine.endTurn(state);
        engine.endTurn(state);

        List<MatchEvent> sdEvents = received.stream()
                .filter(e -> e.type() == MatchEventType.SUDDEN_DEATH_ROUND_START)
                .toList();
        assertThat(sdEvents).hasSize(2);
        assertThat(((SuddenDeathRoundStartEvent) sdEvents.get(0)).roundNumber()).isEqualTo(1);
        assertThat(((SuddenDeathRoundStartEvent) sdEvents.get(1)).roundNumber()).isEqualTo(2);
    }

    // --- evolution -----------------------------------------------------------

    /**
     * Regression lock for T10: evolve() must always fire passiveRegistry.fireOnEnterPlay()
     * on the target slot after swapping the card. This test ensures the extracted
     * applyEvolutionToSlot() helper preserves the existing behavior.
     */
    @Test
    void applyEvolutionToSlotFiresOnEnterPlayPassives() {
        CardInPlay slot = inPlay(pokemon("inkay", 60));
        Card evolutionCard = Card.builder().id("malamar-1").name("Malamar")
                .type(CardType.POKEMON_FASE_1).hp(90).build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(slot)
                .hand(new ArrayList<>(List.of(evolutionCard)))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(inPlay(pokemon("opp", 60)))
                .build());
        GameState state = GameState.builder()
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
        EvolveAction action = new EvolveAction(Player.ONE, evolutionCard, BoardPosition.active());
        PassiveAbilityRegistry spyRegistry = spy(new PassiveAbilityRegistry(Map.of()));
        DefaultGameEngine eng = engineWithPassiveRegistry(spyRegistry);
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        eng.play(state, action);

        verify(spyRegistry).fireOnEnterPlay(any(PassiveContext.class), eq(slot));
    }

    // --- T16: abilitiesUsedThisTurn preserved after EVOLVE_FROM_DECK ----------

    /**
     * Regression lock for T16: applyEvolutionToSlot() must NOT clear
     * abilitiesUsedThisTurn. When Inkay evolves into Malamar via EVOLVE_FROM_DECK,
     * the "Upside-Down Evolution" marker (set by useAbility() before the pause)
     * must survive on the slot so the engine cannot re-use the ability this turn.
     */
    @Test
    void inkaySlotAbilitiesUsedThisTurnPreservedAfterEvolution() {
        CardInPlay inkaySlot = inPlay(pokemon("inkay", 60));
        // Simulate that useAbility() already marked the ability as used
        inkaySlot.getAbilitiesUsedThisTurn().add("Upside-Down Evolution");
        Card malamar = Card.builder().id("malamar-1").name("Malamar")
                .type(CardType.POKEMON_FASE_1).hp(90).build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(inkaySlot)
                .deckPile(new ArrayDeque<>(List.of(malamar)))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(inPlay(pokemon("opp", 60)))
                .build());
        GameState state = GameState.builder()
                .currentPlayer(Player.ONE)
                .currentPhase(TurnPhase.AWAIT_DECK_SEARCH)
                .players(players)
                .pendingDeckSearch(new DeckSearchSpec(1, CardFilter.byName("Malamar"),
                        SearchDestination.EVOLVE_FROM_DECK))
                .pendingTriggerKind(TriggerKind.ABILITY)
                .pendingTriggerSource(BoardPosition.active())
                .build();
        DeckSearchResultAction action =
                new DeckSearchResultAction(Player.ONE, List.of("malamar-1"), List.of());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        engine.play(state, action);

        // Slot now has Malamar but must still carry the ability-used marker from Inkay
        assertThat(inkaySlot.getCard()).isEqualTo(malamar);
        assertThat(inkaySlot.getAbilitiesUsedThisTurn())
                .containsExactly("Upside-Down Evolution");
    }

    // --- deck search resolution (T11) ----------------------------------------

    /**
     * Backward-compat (null triggerKind = ATTACK path): cards go to the destination
     * declared by the spec and turn ends normally. No slot mutation should occur.
     */
    @Test
    void resolveDeckSearchLegacyNullTriggerKindEndsTurn() {
        Card drawn = Card.builder().id("froakie-1").name("Froakie")
                .type(CardType.POKEMON_BASICO).hp(60).build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(inPlay(pokemon("att", 60)))
                .deckPile(new ArrayDeque<>(List.of(drawn)))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(inPlay(pokemon("def", 60)))
                .build());
        GameState state = GameState.builder()
                .currentPlayer(Player.ONE)
                .currentPhase(TurnPhase.AWAIT_DECK_SEARCH)
                .players(players)
                .pendingDeckSearch(new DeckSearchSpec(1, CardFilter.byName("Froakie"),
                        SearchDestination.HAND))
                // pendingTriggerKind intentionally left null (legacy attack path)
                .build();
        DeckSearchResultAction action =
                new DeckSearchResultAction(Player.ONE, List.of("froakie-1"), List.of());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        assertThat(state.getPlayers().get(Player.ONE).getHand()).contains(drawn);
        assertThat(state.getPlayers().get(Player.ONE).getDeckPile()).isEmpty();
        assertThat(state.getPendingDeckSearch()).isNull();
        assertThat(state.getPendingTriggerKind()).isNull();
    }

    /**
     * New path (#505): ABILITY trigger + EVOLVE_FROM_DECK → the selected card is placed
     * on the source slot (in-place evolution), discriminators are cleared, and the turn ends.
     */
    @Test
    void resolveDeckSearchEvolvesFromDeckWhenTriggerKindIsAbility() {
        CardInPlay inkaySlot = inPlay(pokemon("inkay", 60));
        Card malamar = Card.builder().id("malamar-1").name("Malamar")
                .type(CardType.POKEMON_FASE_1).hp(90).build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(inkaySlot)
                .deckPile(new ArrayDeque<>(List.of(malamar)))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(inPlay(pokemon("def", 60)))
                .build());
        GameState state = GameState.builder()
                .currentPlayer(Player.ONE)
                .currentPhase(TurnPhase.AWAIT_DECK_SEARCH)
                .players(players)
                .pendingDeckSearch(new DeckSearchSpec(1, CardFilter.byName("Malamar"),
                        SearchDestination.EVOLVE_FROM_DECK))
                .pendingTriggerKind(TriggerKind.ABILITY)
                .pendingTriggerSource(BoardPosition.active())
                .build();
        DeckSearchResultAction action =
                new DeckSearchResultAction(Player.ONE, List.of("malamar-1"), List.of());
        when(ruleValidator.validate(state, action)).thenReturn(ValidationResult.ok());

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        // Slot must now hold Malamar (in-place evolution)
        assertThat(inkaySlot.getCard()).isEqualTo(malamar);
        // Deck must be empty (Malamar removed)
        assertThat(state.getPlayers().get(Player.ONE).getDeckPile()).isEmpty();
        // Discriminators must be cleared
        assertThat(state.getPendingDeckSearch()).isNull();
        assertThat(state.getPendingTriggerKind()).isNull();
        assertThat(state.getPendingTriggerSource()).isNull();
    }

    // --- fixtures ------------------------------------------------------------

    private static Card pokemonWithAbility(
            String id, String name, String abilityName, AbilityType abilityType) {
        return Card.builder()
                .id(id)
                .name(name)
                .hp(90)
                .abilities(List.of(Ability.builder()
                        .name(abilityName)
                        .text("ability text")
                        .abilityType(abilityType)
                        .build()))
                .build();
    }

    private static Card pokemon(String id, int hp) {
        // #537 — PrizeReward.forKnockout requires a non-null CardType; default
        // to POKEMON_BASICO so fixtures behave as regular (1-prize) Pokémon.
        return Card.builder().id(id).name(id).hp(hp).type(CardType.POKEMON_BASICO).build();
    }

    private static CardInPlay inPlay(Card card) {
        return CardInPlay.builder().card(card).build();
    }

    /**
     * State with ONE to move; ONE holds one prize, TWO has a Benched Pokémon so
     * a KO of its Active leaves it owing a replacement.
     */
    private DefaultGameEngine engineWithPassiveRegistry(PassiveAbilityRegistry registry) {
        return new DefaultGameEngine(
                ruleValidator,
                mock(AttackProcessor.class),
                trainerEffectExecutor,
                new AbilityEffectRegistry(Map.of()),
                turnManager,
                victoryConditionChecker,
                new DefaultMatchEventPublisher(),
                knockoutResolver,
                boardResetter,
                mock(ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler.class),
                registry);
    }

    private DefaultGameEngine engineWithAbilityRegistry(AbilityEffectRegistry registry) {
        return engineWithAbilityRegistry(registry, new DefaultMatchEventPublisher());
    }

    private DefaultGameEngine engineWithAbilityRegistry(
            AbilityEffectRegistry registry, MatchEventPublisher events) {
        return new DefaultGameEngine(
                ruleValidator,
                mock(AttackProcessor.class),
                trainerEffectExecutor,
                registry,
                turnManager,
                victoryConditionChecker,
                events,
                knockoutResolver,
                boardResetter,
                mock(ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler.class),
                new PassiveAbilityRegistry(Map.of()));
    }

    private static GameState stateWith(CardInPlay oneActive, CardInPlay twoActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(oneActive)
                .prizeCards(new ArrayList<>(List.of(pokemon("prize", 60))))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(twoActive)
                .bench(new ArrayList<>(List.of(inPlay(pokemon("bench", 60)))))
                .build());
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }
}
