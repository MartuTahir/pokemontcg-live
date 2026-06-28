package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frc.tup.piii.engine.DefaultGameEngine;
import ar.edu.utn.frc.tup.piii.engine.SuddenDeathBoardResetter;
import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.attack.DefaultAttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultAttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultDamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.event.DefaultMatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.knockout.DefaultKnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.turn.DefaultTurnManager;
import ar.edu.utn.frc.tup.piii.engine.validation.DefaultRuleValidator;
import ar.edu.utn.frc.tup.piii.engine.victory.DefaultVictoryConditionChecker;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Integration tests for Evosoda (#538) — verifies the full engine pipeline:
 * validation gate rejects invalid plays before the effect runs.
 */
class EvosodaIntegrationTest {

    private static final String EVOSODA = "xy1-116";
    private static final int TURN_3 = 3;

    private DefaultGameEngine engine;

    @BeforeEach
    void setUp() {
        boolean[] shuffled = {false};
        DeckShuffler shuffler = deck -> shuffled[0] = true;
        EvosodaEffect evosodaEffect = new EvosodaEffect(shuffler);

        TrainerEffectRegistry registry = id ->
                EVOSODA.equals(id) ? Optional.of(evosodaEffect) : Optional.empty();

        MatchEventPublisher events = new DefaultMatchEventPublisher();
        PassiveAbilityRegistry passive = new PassiveAbilityRegistry(Map.of());
        TrainerEffectExecutor executor = new TrainerEffectExecutor(registry, events);

        DefaultDamageCalculator calc = new DefaultDamageCalculator(
                new DefaultAttackPipeline(List.of()));
        DefaultKnockoutResolver ko = new DefaultKnockoutResolver();
        DefaultVictoryConditionChecker victory = new DefaultVictoryConditionChecker();
        DefaultAttackProcessor attack = new DefaultAttackProcessor(
                calc, ko, victory, events, passive, mock(CoinFlipper.class));
        DefaultTurnManager turns = new DefaultTurnManager(
                new DefaultStatusEffectManager(mock(CoinFlipper.class)), ko, victory, events);
        DefaultRuleValidator validator = new DefaultRuleValidator(passive);

        engine = new DefaultGameEngine(
                validator, attack, executor,
                new AbilityEffectRegistry(Map.of()),
                turns, victory, events, ko,
                mock(SuddenDeathBoardResetter.class),
                shuffler, passive);
    }

    @Test
    @DisplayName("caso válido: evoluciona el Pokémon y consume Evosoda de la mano (#538)")
    void validPlay_evolvesAndConsumesFromHand() {
        Card evosoda = evosodaCard();
        CardInPlay charmander = settled("Charmander");
        Card charmeleon = evolutionOf("Charmeleon", "Charmander");

        PlayerState ps = playerWith(evosoda, charmander, deck(charmeleon));
        GameState state = stateForTurn(Player.ONE, ps);

        ValidationResult result = engine.play(state,
                new PlayTrainerAction(Player.ONE, evosoda,
                        List.of(TargetRef.active(Player.ONE))));

        assertThat(result.valid()).isTrue();
        assertThat(charmander.getCard().getName()).isEqualTo("Charmeleon");
        assertThat(ps.getHand()).doesNotContain(evosoda);
    }

    @Test
    @DisplayName("sin evolución en mazo: rechazado, Evosoda permanece en la mano (#538)")
    void noEvolutionInDeck_rejected_cardRemainsInHand() {
        Card evosoda = evosodaCard();
        CardInPlay charmander = settled("Charmander");

        PlayerState ps = playerWith(evosoda, charmander, deck());
        GameState state = stateForTurn(Player.ONE, ps);

        ValidationResult result = engine.play(state,
                new PlayTrainerAction(Player.ONE, evosoda,
                        List.of(TargetRef.active(Player.ONE))));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("evolución");
        assertThat(charmander.getCard().getName()).isEqualTo("Charmander");
        assertThat(ps.getHand()).contains(evosoda);
    }

    @Test
    @DisplayName("target entró en juego este turno: rechazado, tablero no cambia (#538)")
    void targetEnteredThisTurn_rejected_boardUnchanged() {
        Card evosoda = evosodaCard();
        CardInPlay charmander = settled("Charmander");
        charmander.setEnteredPlayThisTurn(true);

        PlayerState ps = playerWith(evosoda, charmander, deck(evolutionOf("Charmeleon", "Charmander")));
        GameState state = stateForTurn(Player.ONE, ps);

        ValidationResult result = engine.play(state,
                new PlayTrainerAction(Player.ONE, evosoda,
                        List.of(TargetRef.active(Player.ONE))));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("este turno");
        assertThat(charmander.getCard().getName()).isEqualTo("Charmander");
        assertThat(ps.getHand()).contains(evosoda);
    }

    @Test
    @DisplayName("primer turno del jugador: rechazado, Evosoda permanece en la mano (#538)")
    void firstTurn_rejected_cardRemainsInHand() {
        Card evosoda = evosodaCard();
        CardInPlay charmander = settled("Charmander");

        PlayerState ps = playerWith(evosoda, charmander, deck(evolutionOf("Charmeleon", "Charmander")));
        GameState state = stateForTurn(Player.ONE, ps);
        state.setTurnNumber(1);

        ValidationResult result = engine.play(state,
                new PlayTrainerAction(Player.ONE, evosoda,
                        List.of(TargetRef.active(Player.ONE))));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("primer turno");
        assertThat(ps.getHand()).contains(evosoda);
    }

    // ---- helpers ----

    private static Card evosodaCard() {
        return Card.builder().id(EVOSODA).name("Evosoda").type(CardType.ENTRENADOR_OBJETO).build();
    }

    private static Card evolutionOf(String name, String evolvesFrom) {
        return Card.builder().id(name.toLowerCase()).name(name)
                .type(CardType.POKEMON_FASE_1).evolvesFrom(evolvesFrom).build();
    }

    private static CardInPlay settled(String name) {
        return CardInPlay.builder()
                .card(Card.builder().id(name.toLowerCase()).name(name).type(CardType.POKEMON_BASICO).hp(60).build())
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
    }

    private static Deque<Card> deck(Card... cards) {
        return new ArrayDeque<>(List.of(cards));
    }

    private static PlayerState playerWith(Card evosoda, CardInPlay active, Deque<Card> deckPile) {
        List<Card> prizeCards = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            prizeCards.add(Card.builder().id("prize-" + i).type(CardType.POKEMON_BASICO).build());
        }
        return PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>())
                .hand(new ArrayList<>(List.of(evosoda)))
                .discardPile(new ArrayList<>())
                .deckPile(deckPile)
                .prizeCards(prizeCards)
                .build();
    }

    private static GameState stateForTurn(Player current, PlayerState ps) {
        PlayerState opponent = PlayerState.builder()
                .activePokemon(settled("Pikachu"))
                .bench(new ArrayList<>())
                .hand(new ArrayList<>())
                .discardPile(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .prizeCards(new ArrayList<>())
                .build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(current, ps);
        players.put(current.opponent(), opponent);
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPlayer(current)
                .startingPlayer(Player.ONE)
                .turnNumber(TURN_3)
                .currentPhase(TurnPhase.MAIN)
                .players(players)
                .build();
    }
}
