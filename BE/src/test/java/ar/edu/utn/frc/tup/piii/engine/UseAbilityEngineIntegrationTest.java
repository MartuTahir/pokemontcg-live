package ar.edu.utn.frc.tup.piii.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.DrawUntilHandSizeEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.SwapActiveWithNamedCardInHandEffect;
import ar.edu.utn.frc.tup.piii.engine.event.AbilityUsedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.DefaultMatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.DefaultKnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.modifier.DisableAbilityModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier;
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

class UseAbilityEngineIntegrationTest {

    private DefaultMatchEventPublisher events;
    private List<MatchEvent> published;
    private GameEngine engine;

    @BeforeEach
    void setUp() {
        events = new DefaultMatchEventPublisher();
        published = new ArrayList<>();
        events.register(published::add);
        KnockoutResolver knockoutResolver = new DefaultKnockoutResolver();
        VictoryConditionChecker victoryChecker = new DefaultVictoryConditionChecker();
        AbilityEffectRegistry abilityRegistry = new AbilityEffectRegistry(
                Map.<String, AbilityEffectStrategy>of(
                        "Mystical Fire", new DrawUntilHandSizeEffect(events, 6),
                        "Stance Change", new SwapActiveWithNamedCardInHandEffect("Aegislash")));
        engine = new DefaultGameEngine(
                new DefaultRuleValidator(new ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry(java.util.Map.of())),
                mock(AttackProcessor.class),
                mock(TrainerEffectExecutor.class),
                abilityRegistry,
                new DefaultTurnManager(new DefaultStatusEffectManager(() -> true), knockoutResolver, victoryChecker, events),
                victoryChecker,
                events,
                knockoutResolver,
                mock(SuddenDeathBoardResetter.class),
                mock(DeckShuffler.class),
                new ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry(java.util.Map.of()));
    }

    @Test
    void mysticalFireDrawsUntilSixCardsAndEmitsEvents() {
        CardInPlay delphox = inPlay(cardWithAbility("xy1-26", "Delphox", "Mystical Fire", AbilityType.ACTIVATED));
        GameState state = state(delphox, PlayerState.builder()
                .hand(new ArrayList<>(List.of(card("h0"), card("h1"))))
                .deckPile(new ArrayDeque<>(cards("d", 5)))
                .build());

        ValidationResult result = engine.play(state,
                new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));

        PlayerState board = state.getPlayers().get(Player.ONE);
        assertThat(result.valid()).isTrue();
        assertThat(board.getHand()).extracting(Card::getId)
                .containsExactly("h0", "h1", "d0", "d1", "d2", "d3");
        assertThat(delphox.getAbilitiesUsedThisTurn()).containsExactly("Mystical Fire");
        assertThat(published).contains(new CardDrawnEvent(Player.ONE, 4));
        assertThat(published.stream().filter(AbilityUsedEvent.class::isInstance)
                .map(AbilityUsedEvent.class::cast)
                .toList())
                .singleElement()
                .satisfies(used -> {
                    assertThat(used.sourceCardName()).isEqualTo("Delphox");
                    assertThat(used.abilityName()).isEqualTo("Mystical Fire");
                });
    }

    @Test
    void mysticalFireWithSixCardsIsAllowedAsNoOpAndStillUsesAbility() {
        CardInPlay delphox = inPlay(cardWithAbility("xy1-26", "Delphox", "Mystical Fire", AbilityType.ACTIVATED));
        GameState state = state(delphox, PlayerState.builder()
                .hand(new ArrayList<>(cards("h", 6)))
                .deckPile(new ArrayDeque<>(cards("d", 2)))
                .build());

        ValidationResult result = engine.play(state,
                new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));

        assertThat(result.valid()).isTrue();
        assertThat(state.getPlayers().get(Player.ONE).getHand()).extracting(Card::getId)
                .containsExactly("h0", "h1", "h2", "h3", "h4", "h5");
        assertThat(published).noneMatch(CardDrawnEvent.class::isInstance);
        assertThat(published).anyMatch(AbilityUsedEvent.class::isInstance);
    }

    @Test
    void stanceChangeSwapsAegislashPrintsAndPreservesMutableState() {
        Card xy185 = cardWithAbility("xy1-85", "Aegislash", "Stance Change", AbilityType.ACTIVATED);
        Card xy186 = cardWithAbility("xy1-86", "Aegislash", "Stance Change", AbilityType.ACTIVATED);
        Card energy = card("energy");
        Card tool = card("tool");
        CardInPlay active = CardInPlay.builder()
                .card(xy185)
                .damageCounters(3)
                .attachedEnergies(new ArrayList<>(List.of(energy)))
                .attachedTool(tool)
                .conditions(new ArrayList<>(List.of(StatusCondition.PARALIZADO)))
                .enteredPlayThisTurn(true)
                .build();
        active.addModifier(new PreventDamageModifier(Player.ONE, 1));
        PlayerState board = PlayerState.builder()
                .hand(new ArrayList<>(List.of(xy186)))
                .build();
        GameState state = state(active, board);

        ValidationResult result = engine.play(state,
                new UseAbilityAction(Player.ONE, BoardPosition.active(), "Stance Change"));

        assertThat(result.valid()).isTrue();
        assertThat(active.getCard()).isSameAs(xy186);
        assertThat(active.getAttachedEnergies()).containsExactly(energy);
        assertThat(active.getAttachedTool()).isSameAs(tool);
        assertThat(active.getDamageCounters()).isEqualTo(3);
        assertThat(active.getConditions()).containsExactly(StatusCondition.PARALIZADO);
        assertThat(active.getActiveModifiers()).hasSize(1);
        assertThat(active.isEnteredPlayThisTurn()).isTrue();
        assertThat(active.getAbilitiesUsedThisTurn()).containsExactly("Stance Change");
        assertThat(state.getPlayers().get(Player.ONE).getHand()).containsExactly(xy185);
        assertThat(published).anyMatch(AbilityUsedEvent.class::isInstance);
    }

    @Test
    void abilityCannotBeUsedTwiceUntilNextOwnTurn() {
        CardInPlay delphox = inPlay(cardWithAbility("xy1-26", "Delphox", "Mystical Fire", AbilityType.ACTIVATED));
        GameState state = state(delphox, PlayerState.builder()
                .hand(new ArrayList<>(cards("h", 6)))
                .deckPile(new ArrayDeque<>(cards("d", 2)))
                .build());

        assertThat(engine.play(state,
                new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire")).valid()).isTrue();
        ValidationResult repeated = engine.play(state,
                new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));
        engine.startTurn(state);
        ValidationResult nextOwnTurn = engine.play(state,
                new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));

        assertThat(repeated.valid()).isFalse();
        assertThat(repeated.errorMessage()).contains("already used");
        assertThat(nextOwnTurn.valid()).isTrue();
    }

    @Test
    void passiveAbilityCannotBeInvoked() {
        CardInPlay aromatisse = inPlay(cardWithAbility("xy1-95", "Aromatisse", "Sweet Veil", AbilityType.PASSIVE));
        GameState state = state(aromatisse, PlayerState.builder().build());

        ValidationResult result = engine.play(state,
                new UseAbilityAction(Player.ONE, BoardPosition.active(), "Sweet Veil"));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("activated");
    }

    @Test
    void disabledAbilityCannotBeInvoked() {
        CardInPlay delphox = inPlay(cardWithAbility("xy1-26", "Delphox", "Mystical Fire", AbilityType.ACTIVATED));
        delphox.addModifier(new DisableAbilityModifier(Player.ONE, 1));
        GameState state = state(delphox, PlayerState.builder().build());

        ValidationResult result = engine.play(state,
                new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("disabled");
    }

    private static GameState state(CardInPlay active, PlayerState overrides) {
        PlayerState one = PlayerState.builder()
                .activePokemon(active)
                .hand(overrides.getHand())
                .deckPile(overrides.getDeckPile())
                .build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(inPlay(card("opponent")))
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

    private static CardInPlay inPlay(Card card) {
        return CardInPlay.builder().card(card).build();
    }

    private static Card card(String id) {
        return Card.builder().id(id).name(id).type(CardType.POKEMON_BASICO).hp(70).build();
    }

    private static List<Card> cards(String prefix, int amount) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < amount; i++) {
            cards.add(card(prefix + i));
        }
        return cards;
    }

    private static Card cardWithAbility(String id, String name, String abilityName, AbilityType abilityType) {
        return Card.builder()
                .id(id)
                .name(name)
                .type(CardType.POKEMON_BASICO)
                .hp(120)
                .abilities(List.of(Ability.builder()
                        .name(abilityName)
                        .text("ability text")
                        .abilityType(abilityType)
                        .build()))
                .build();
    }
}