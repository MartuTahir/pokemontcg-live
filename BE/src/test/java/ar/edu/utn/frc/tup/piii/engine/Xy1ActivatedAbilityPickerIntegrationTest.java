package ar.edu.utn.frc.tup.piii.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.DeckSearchResultAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.AnyTargetDamageCounterEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.UpsideDownEvolutionEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.WaterShurikenEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.event.AbilityUsedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.DefaultMatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.DefaultKnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TriggerKind;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.DefaultTurnManager;
import ar.edu.utn.frc.tup.piii.engine.validation.DefaultRuleValidator;
import ar.edu.utn.frc.tup.piii.engine.victory.DefaultVictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * End-to-end integration for #505 — activated abilities with picker input:
 * <ul>
 *   <li>T14: Greninja (xy1-41) Water Shuriken — discard Water Energy, 3 counters on target.</li>
 *   <li>T15: Inkay (xy1-52) Upside-Down Evolution — in-place Malamar evolution from deck.</li>
 * </ul>
 *
 * <p>Uses real strategy implementations wired through a real {@link DefaultGameEngine}.</p>
 */
class Xy1ActivatedAbilityPickerIntegrationTest {

    private static final PassiveAbilityRegistry NO_PASSIVES =
            new PassiveAbilityRegistry(Map.of());
    private static final DeckShuffler NOOP_SHUFFLER = deck -> { };

    private DefaultMatchEventPublisher events;
    private List<MatchEvent> published;
    private GameEngine engine;

    @BeforeEach
    void setUp() {
        events = new DefaultMatchEventPublisher();
        published = new ArrayList<>();
        events.register(published::add);
        VictoryConditionChecker victoryChecker = new DefaultVictoryConditionChecker();
        AbilityEffectRegistry abilityRegistry = new AbilityEffectRegistry(
                Map.<String, AbilityEffectStrategy>of(
                        "Water Shuriken", new WaterShurikenEffect(new AnyTargetDamageCounterEffect(3)),
                        "Upside-Down Evolution", new UpsideDownEvolutionEffect("Malamar")));
        DefaultKnockoutResolver knockoutResolver = new DefaultKnockoutResolver();
        engine = new DefaultGameEngine(
                new DefaultRuleValidator(NO_PASSIVES),
                mock(AttackProcessor.class),
                mock(TrainerEffectExecutor.class),
                abilityRegistry,
                new DefaultTurnManager(
                        new DefaultStatusEffectManager(() -> true),
                        knockoutResolver,
                        victoryChecker,
                        events),
                victoryChecker,
                events,
                knockoutResolver,
                mock(SuddenDeathBoardResetter.class),
                NOOP_SHUFFLER,
                NO_PASSIVES);
    }

    // ── T14: Greninja / Water Shuriken ─────────────────────────────────────────

    /**
     * Full success flow: Water Energy in hand, valid opponent target →
     * energy discarded, 3 counters on target, AbilityUsedEvent fired.
     */
    @Test
    void waterShuriken_discardEnergyAndPlaceThreeCountersOnOpponentActive() {
        Card waterEnergy = waterEnergy("we-1");
        CardInPlay greninja = grenijaWithWaterShuriken();
        CardInPlay oppActive = pokemon("opp-active");
        GameState state = stateForWaterShuriken(greninja, List.of(waterEnergy), oppActive, null);
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Water Shuriken",
                List.of(TargetRef.active(Player.TWO)), "we-1");

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        PlayerState actor = state.getPlayers().get(Player.ONE);
        assertThat(actor.getHand()).doesNotContain(waterEnergy);
        assertThat(actor.getDiscardPile()).contains(waterEnergy);
        assertThat(oppActive.getDamageCounters()).isEqualTo(3);
        assertThat(greninja.getAbilitiesUsedThisTurn()).containsExactly("Water Shuriken");
        assertThat(published.stream().filter(AbilityUsedEvent.class::isInstance)
                .map(AbilityUsedEvent.class::cast).toList())
                .singleElement()
                .satisfies(e -> {
                    assertThat(e.abilityName()).isEqualTo("Water Shuriken");
                    assertThat(e.sourceCardName()).isEqualTo("Greninja");
                });
    }

    @Test
    void waterShuriken_benchtarget_placesThreeCountersOnBenchSlot() {
        Card waterEnergy = waterEnergy("we-1");
        CardInPlay greninja = grenijaWithWaterShuriken();
        CardInPlay bench0 = pokemon("bench-0");
        GameState state = stateForWaterShuriken(greninja, List.of(waterEnergy), pokemon("opp-active"), bench0);
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Water Shuriken",
                List.of(TargetRef.bench(Player.TWO, 0)), "we-1");

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        assertThat(bench0.getDamageCounters()).isEqualTo(3);
    }

    @Test
    void waterShuriken_missingEnergyInHand_rejected() {
        CardInPlay greninja = grenijaWithWaterShuriken();
        GameState state = stateForWaterShuriken(greninja, List.of(), pokemon("opp"), null);
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Water Shuriken",
                List.of(TargetRef.active(Player.TWO)), "we-missing");

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isFalse();
    }

    @Test
    void waterShuriken_wrongEnergyType_rejected() {
        Card fireEnergy = Card.builder().id("fe-1").name("Fire Energy")
                .type(CardType.ENERGIA_BASICA).elementType(ElementType.FIRE).build();
        CardInPlay greninja = grenijaWithWaterShuriken();
        GameState state = stateForWaterShuriken(greninja, List.of(fireEnergy), pokemon("opp"), null);
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Water Shuriken",
                List.of(TargetRef.active(Player.TWO)), "fe-1");

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isFalse();
    }

    @Test
    void waterShuriken_ownSideTarget_rejected() {
        Card waterEnergy = waterEnergy("we-1");
        CardInPlay greninja = grenijaWithWaterShuriken();
        GameState state = stateForWaterShuriken(greninja, List.of(waterEnergy), pokemon("opp"), null);
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Water Shuriken",
                List.of(TargetRef.active(Player.ONE)), "we-1");

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isFalse();
    }

    // ── T15: Inkay / Upside-Down Evolution ────────────────────────────────────

    /**
     * Step 1 — ability triggers: AWAIT_DECK_SEARCH set with EVOLVE_FROM_DECK destination,
     * AbilityUsedEvent fired, Inkay marked as having used the ability.
     */
    @Test
    void upsideDownEvolution_confusedInkayWithMalamar_pausesForDeckSearch() {
        Card malamar = malamar("malamar-1");
        CardInPlay inkay = inkayWithConfusion();
        GameState state = stateForInkay(inkay, List.of(malamar));
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Upside-Down Evolution");

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isTrue();
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.AWAIT_DECK_SEARCH);
        assertThat(state.getPendingDeckSearch()).isNotNull();
        assertThat(state.getPendingDeckSearch().destination())
                .isEqualTo(SearchDestination.EVOLVE_FROM_DECK);
        assertThat(state.getPendingTriggerKind()).isEqualTo(TriggerKind.ABILITY);
        assertThat(state.getPendingTriggerSource()).isEqualTo(BoardPosition.active());
        // AbilityUsedEvent must fire BEFORE the deck-search prompt
        assertThat(published.stream().filter(AbilityUsedEvent.class::isInstance)
                .map(AbilityUsedEvent.class::cast).toList())
                .singleElement()
                .satisfies(e -> assertThat(e.abilityName()).isEqualTo("Upside-Down Evolution"));
        assertThat(inkay.getAbilitiesUsedThisTurn()).containsExactly("Upside-Down Evolution");
    }

    /**
     * Step 2 — full resume: player submits DeckSearchResultAction with Malamar →
     * slot holds Malamar, deck empty, discriminators cleared.
     */
    @Test
    void upsideDownEvolution_deckSearchResume_evolvesInkayToMalamar() {
        Card malamar = malamar("malamar-1");
        CardInPlay inkay = inkayWithConfusion();
        GameState state = stateForInkay(inkay, List.of(malamar));

        // Step 1: trigger ability
        engine.play(state, new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Upside-Down Evolution"));
        // Step 2: submit deck search result
        ValidationResult resume = engine.play(state,
                new DeckSearchResultAction(Player.ONE, List.of("malamar-1"), List.of()));

        assertThat(resume.valid()).isTrue();
        assertThat(inkay.getCard()).isEqualTo(malamar);
        assertThat(state.getPlayers().get(Player.ONE).getDeckPile()).isEmpty();
        assertThat(state.getPendingDeckSearch()).isNull();
        assertThat(state.getPendingTriggerKind()).isNull();
        assertThat(state.getPendingTriggerSource()).isNull();
    }

    @Test
    void upsideDownEvolution_inkayNotConfused_rejected() {
        Card malamar = malamar("malamar-1");
        CardInPlay inkay = inkayWithoutConditions();
        GameState state = stateForInkay(inkay, List.of(malamar));
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Upside-Down Evolution");

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isFalse();
    }

    @Test
    void upsideDownEvolution_noMalamarInDeck_rejected() {
        CardInPlay inkay = inkayWithConfusion();
        GameState state = stateForInkay(inkay, List.of());
        UseAbilityAction action = new UseAbilityAction(
                Player.ONE, BoardPosition.active(), "Upside-Down Evolution");

        ValidationResult result = engine.play(state, action);

        assertThat(result.valid()).isFalse();
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private static CardInPlay grenijaWithWaterShuriken() {
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-41").name("Greninja")
                        .type(CardType.POKEMON_FASE_2).hp(130)
                        .abilities(List.of(Ability.builder()
                                .name("Water Shuriken")
                                .text("Discard a Water Energy from your hand. Place 3 damage counters on 1 of your opponent's Pokémon.")
                                .abilityType(AbilityType.ACTIVATED)
                                .build()))
                        .build())
                .build();
    }

    private static CardInPlay inkayWithConfusion() {
        CardInPlay slot = CardInPlay.builder()
                .card(Card.builder().id("xy1-52").name("Inkay")
                        .type(CardType.POKEMON_BASICO).hp(60)
                        .abilities(List.of(Ability.builder()
                                .name("Upside-Down Evolution")
                                .text("If this Pokémon is Confused, you may search your deck for a Malamar, and evolve this Pokémon into that card.")
                                .abilityType(AbilityType.ACTIVATED)
                                .build()))
                        .build())
                .build();
        slot.getConditions().add(StatusCondition.CONFUNDIDO);
        return slot;
    }

    private static CardInPlay inkayWithoutConditions() {
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-52").name("Inkay")
                        .type(CardType.POKEMON_BASICO).hp(60)
                        .abilities(List.of(Ability.builder()
                                .name("Upside-Down Evolution")
                                .text("If this Pokémon is Confused...")
                                .abilityType(AbilityType.ACTIVATED)
                                .build()))
                        .build())
                .build();
    }

    private static Card waterEnergy(String id) {
        return Card.builder().id(id).name("Water Energy")
                .type(CardType.ENERGIA_BASICA).elementType(ElementType.WATER).build();
    }

    private static Card malamar(String id) {
        return Card.builder().id(id).name("Malamar")
                .type(CardType.POKEMON_FASE_1).hp(90).build();
    }

    private static CardInPlay pokemon(String id) {
        return CardInPlay.builder()
                .card(Card.builder().id(id).name(id)
                        .type(CardType.POKEMON_BASICO).hp(100).build())
                .build();
    }

    private static GameState stateForWaterShuriken(
            CardInPlay greninja, List<Card> hand, CardInPlay oppActive, CardInPlay oppBench0) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(greninja)
                .hand(new ArrayList<>(hand))
                .build());
        PlayerState.PlayerStateBuilder twoBuilder = PlayerState.builder()
                .activePokemon(oppActive);
        if (oppBench0 != null) {
            twoBuilder.bench(new ArrayList<>(List.of(oppBench0)));
        }
        players.put(Player.TWO, twoBuilder.build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .players(players)
                .build();
    }

    private static GameState stateForInkay(CardInPlay inkay, List<Card> deck) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(inkay)
                .deckPile(new ArrayDeque<>(deck))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(pokemon("opp"))
                .build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .players(players)
                .build();
    }
}
