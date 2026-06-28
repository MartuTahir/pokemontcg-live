package ar.edu.utn.frc.tup.piii.engine.turn;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import java.util.Set;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryReason;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryResult;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/**
 * Drives {@link DefaultTurnManager} through the RF-01b phase machine. Collaborators
 * are mocked so each test pins one behaviour: the State-pattern transitions, the
 * mandatory-draw rules (with the turn-1 exception), and the {@code endTurn}
 * orchestration order (between-turns → victory → pass turn).
 */
class DefaultTurnManagerTest {

    private StatusEffectManager statusEffectManager;
    private KnockoutResolver knockoutResolver;
    private VictoryConditionChecker victoryConditionChecker;
    private DefaultTurnManager turnManager;

    @BeforeEach
    void setUp() {
        statusEffectManager = mock(StatusEffectManager.class);
        knockoutResolver = mock(KnockoutResolver.class);
        when(knockoutResolver.resolve(any()))
                .thenReturn(new KnockoutOutcome(List.of(), Set.of()));
        victoryConditionChecker = mock(VictoryConditionChecker.class);
        turnManager = new DefaultTurnManager(
                statusEffectManager, knockoutResolver, victoryConditionChecker, mock(MatchEventPublisher.class));
    }

    // ----- startTurn -----

    @Test
    @DisplayName("RF-01b — startTurn entra en DRAW y roba 1 carta del tope del mazo")
    void startTurn_drawsOneCardIntoHand() {
        PlayerState current = healthyPlayer();
        current.setDeckPile(new ArrayDeque<>(List.of(card("xy1-9"))));
        current.setHand(new ArrayList<>());
        GameState state = gameWith(current, healthyPlayer());
        state.setTurnNumber(3); // turno normal: roba

        turnManager.startTurn(state);

        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.DRAW);
        assertThat(current.getHand()).extracting(Card::getId).containsExactly("xy1-9");
        assertThat(current.getDeckPile()).isEmpty();
        verify(victoryConditionChecker, never()).check(state);
    }

    @Test
    @DisplayName("RF-01b — el jugador que empieza NO roba en su primer turno")
    void startTurn_starterFirstTurn_doesNotDraw() {
        PlayerState starter = healthyPlayer();
        starter.setDeckPile(new ArrayDeque<>(List.of(card("xy1-9"))));
        starter.setHand(new ArrayList<>());
        GameState state = gameWith(starter, healthyPlayer());
        state.setCurrentPlayer(Player.ONE);
        state.setStartingPlayer(Player.ONE);
        state.setTurnNumber(1);

        turnManager.startTurn(state);

        assertThat(starter.getHand()).isEmpty();
        assertThat(starter.getDeckPile()).hasSize(1);
    }

    @Test
    @DisplayName("RF-01f — robar obligatorio con el mazo vacío termina la partida (DECK_OUT)")
    void startTurn_mandatoryDrawWithEmptyDeck_finishesMatch() {
        PlayerState current = healthyPlayer();
        current.setDeckPile(new ArrayDeque<>()); // mazo vacío
        GameState state = gameWith(current, healthyPlayer());
        state.setTurnNumber(5); // no es el primer turno → debe robar
        when(victoryConditionChecker.check(state))
                .thenReturn(Optional.of(new VictoryResult(Player.TWO, VictoryReason.DECK_OUT)));

        turnManager.startTurn(state);

        assertThat(state.getMatchState()).isEqualTo(MatchState.FINISHED);
        verify(victoryConditionChecker).check(state);
    }

    @Test
    @DisplayName("RF-01b — startTurn limpia los flags por turno y la marca enteredPlayThisTurn")
    void startTurn_resetsPerTurnFlags() {
        CardInPlay active = CardInPlay.builder().card(card("xy1-1")).enteredPlayThisTurn(true).build();
        active.getAbilitiesUsedThisTurn().add("Mystical Fire");
        CardInPlay benched = CardInPlay.builder().card(card("xy1-2")).enteredPlayThisTurn(true).build();
        benched.getAbilitiesUsedThisTurn().add("Stance Change");
        PlayerState current = healthyPlayer();
        current.setActivePokemon(active);
        current.setBench(new ArrayList<>(List.of(benched)));
        current.setEnergyAttachedThisTurn(true);
        current.setRetreatedThisTurn(true);
        current.setSupporterPlayedThisTurn(true);
        current.setStadiumPlayedThisTurn(true);
        GameState state = gameWith(current, healthyPlayer());
        state.setTurnNumber(3);

        turnManager.startTurn(state);

        assertThat(current.isEnergyAttachedThisTurn()).isFalse();
        assertThat(current.isRetreatedThisTurn()).isFalse();
        assertThat(current.isSupporterPlayedThisTurn()).isFalse();
        assertThat(current.isStadiumPlayedThisTurn()).isFalse();
        assertThat(active.isEnteredPlayThisTurn()).isFalse();
        assertThat(benched.isEnteredPlayThisTurn()).isFalse();
        assertThat(active.getAbilitiesUsedThisTurn()).isEmpty();
        assertThat(benched.getAbilitiesUsedThisTurn()).isEmpty();
    }

    // ----- advancePhase (State pattern) -----

    @Test
    @DisplayName("RF-01b — advancePhase avanza DRAW → MAIN → ATTACK")
    void advancePhase_walksDrawToMainToAttack() {
        GameState state = gameWith(healthyPlayer(), healthyPlayer());
        state.setCurrentPhase(TurnPhase.DRAW);

        turnManager.advancePhase(state);
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.MAIN);

        turnManager.advancePhase(state);
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.ATTACK);
    }

    @Test
    @DisplayName("State pattern — advancePhase desde ATTACK es una transición inválida")
    void advancePhase_fromAttack_isRejected() {
        GameState state = gameWith(healthyPlayer(), healthyPlayer());
        state.setCurrentPhase(TurnPhase.ATTACK);

        assertThatThrownBy(() -> turnManager.advancePhase(state))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("State pattern — advancePhase desde BETWEEN_TURNS es una transición inválida")
    void advancePhase_fromBetweenTurns_isRejected() {
        GameState state = gameWith(healthyPlayer(), healthyPlayer());
        state.setCurrentPhase(TurnPhase.BETWEEN_TURNS);

        assertThatThrownBy(() -> turnManager.advancePhase(state))
                .isInstanceOf(IllegalStateException.class);
    }

    // ----- endTurn -----

    @Test
    @DisplayName("RF-01b — endTurn procesa condiciones, resuelve KO, chequea victoria y pasa el turno en ese orden")
    void endTurn_processesConditionsThenResolvesKnockoutsThenChecksVictoryThenPassesTurn() {
        GameState state = gameWith(healthyPlayer(), healthyPlayer());
        state.setCurrentPlayer(Player.ONE);
        state.setCurrentPhase(TurnPhase.ATTACK);
        state.setTurnNumber(3);

        turnManager.endTurn(state);

        InOrder order = inOrder(statusEffectManager, knockoutResolver, victoryConditionChecker);
        order.verify(statusEffectManager).processBetweenTurns(state);
        order.verify(knockoutResolver).resolve(state);
        order.verify(victoryConditionChecker).check(state);
        assertThat(state.getCurrentPlayer()).isEqualTo(Player.TWO);
        assertThat(state.getTurnNumber()).isEqualTo(4);
        assertThat(state.getMatchState()).isEqualTo(MatchState.ACTIVE);
    }

    @Test
    @DisplayName("RF-01f — si endTurn detecta victoria, marca FINISHED y NO pasa el turno")
    void endTurn_whenVictoryDetected_finishesAndKeepsTurn() {
        GameState state = gameWith(healthyPlayer(), healthyPlayer());
        state.setCurrentPlayer(Player.ONE);
        state.setCurrentPhase(TurnPhase.ATTACK);
        state.setTurnNumber(3);
        when(victoryConditionChecker.check(state))
                .thenReturn(Optional.of(new VictoryResult(Player.ONE, VictoryReason.PRIZES_DEPLETED)));

        turnManager.endTurn(state);

        assertThat(state.getMatchState()).isEqualTo(MatchState.FINISHED);
        assertThat(state.getCurrentPlayer()).isEqualTo(Player.ONE);
        assertThat(state.getTurnNumber()).isEqualTo(3);
    }

    @Test
    @DisplayName("RF-01d — endTurn delega la resolución del KO en el KnockoutResolver")
    void endTurn_delegatesKnockoutResolution() {
        GameState state = gameWith(healthyPlayer(), healthyPlayer());
        state.setCurrentPhase(TurnPhase.ATTACK);

        turnManager.endTurn(state);

        verify(knockoutResolver).resolve(state);
    }

    // ----- helpers -----

    private PlayerState healthyPlayer() {
        return PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-1")).build())
                .bench(new ArrayList<>())
                .hand(new ArrayList<>())
                .prizeCards(new ArrayList<>(List.of(card("xy1-2"))))
                .deckPile(new ArrayDeque<>(List.of(card("xy1-3"))))
                .discardPile(new ArrayList<>())
                .build();
    }

    private GameState gameWith(PlayerState one, PlayerState two) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        return GameState.builder()
                .players(players)
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.TWO)
                .turnNumber(3)
                .build();
    }

    private Card card(String id) {
        return Card.builder().id(id).build();
    }
}
