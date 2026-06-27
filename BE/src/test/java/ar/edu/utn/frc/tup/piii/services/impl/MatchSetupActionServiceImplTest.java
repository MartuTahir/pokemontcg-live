package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.PlayerActionMessage;
import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.SetupPhase;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.ActionExecutionResult;
import ar.edu.utn.frc.tup.piii.services.MatchStateNotifier;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.SetupTimeoutScheduler;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("RF-01a — MatchSetupActionService interactivo (#349)")
class MatchSetupActionServiceImplTest {

    private static final long MATCH_ID = 99L;
    private static final long USER_ONE_ID = 1L;
    private static final long USER_TWO_ID = 2L;

    @Mock MatchRepository matchRepository;
    @Mock MatchPlayerRepository matchPlayerRepository;
    @Mock MatchStateService matchStateService;
    @Mock MatchStateNotifier stateNotifier;
    @Mock MatchEventPublisher eventPublisher;
    @Mock CoinFlipper coinFlipper;
    @Mock DeckShuffler deckShuffler;
    @Mock SetupTimeoutScheduler timeoutScheduler;
    @Mock GameEngine gameEngine;

    @InjectMocks MatchSetupActionServiceImpl service;

    @AfterEach
    void clearContext() {
        MatchContext.clear();
    }

    // ---- factory helpers -------------------------------------------------------

    private static Card basic(String id) {
        return Card.builder().id(id).type(CardType.POKEMON_BASICO).build();
    }

    private static Card pokemonEx(String id) {
        return Card.builder().id(id).type(CardType.POKEMON_EX).build();
    }

    private static Card nonBasic(String id) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).build();
    }

    private static PlayerState psWithDeck(int basics, int nonBasics) {
        Deque<Card> deck = new ArrayDeque<>();
        for (int i = 0; i < basics; i++) deck.add(basic("b-" + i));
        for (int i = 0; i < nonBasics; i++) deck.add(nonBasic("n-" + i));
        return PlayerState.builder().deckPile(deck).build();
    }

    private static PlayerState psWithHand(Card... cards) {
        return PlayerState.builder().hand(new ArrayList<>(Arrays.asList(cards))).build();
    }

    private static void drawNForTest(PlayerState ps, int cards) {
        for (int i = 0; i < cards && !ps.getDeckPile().isEmpty(); i++) {
            ps.getHand().add(ps.getDeckPile().poll());
        }
    }

    private static GameState coinFlipState(Player chooser) {
        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, PlayerState.builder().build());
        ps.put(Player.TWO, PlayerState.builder().build());
        return GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.COIN_FLIP_PENDING)
                .coinFlipChooser(chooser)
                .players(ps)
                .build();
    }

    private static GameState chooseStarterState(Player winner) {
        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        // 13 cards each: 1 basic (in first draw) + 12 more → enough for 7 hand + 6 prizes
        ps.put(Player.ONE, psWithDeck(1, 12));
        ps.put(Player.TWO, psWithDeck(1, 12));
        return GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.CHOOSE_STARTER_PENDING)
                .coinFlipWinner(winner)
                .players(ps)
                .build();
    }

    private static GameState placementState() {
        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, psWithHand(basic("p1-b1")));
        ps.put(Player.TWO, psWithHand(basic("p2-b1")));
        return GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.PLACEMENT_PENDING)
                .startingPlayer(Player.ONE)
                .players(ps)
                .build();
    }

    private static MatchEntity setupMatch() {
        return MatchEntity.builder().id(MATCH_ID).status(MatchStatus.SETUP).build();
    }

    private void givenMatchSetup(GameState state) {
        MatchPlayerEntity p1 = playerEntity(USER_ONE_ID, PlayerSlot.ONE);
        MatchPlayerEntity p2 = playerEntity(USER_TWO_ID, PlayerSlot.TWO);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(setupMatch()));
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(p1, p2));
    }

    private static MatchPlayerEntity playerEntity(long userId, PlayerSlot slot) {
        ar.edu.utn.frc.tup.piii.entities.UserEntity user =
                ar.edu.utn.frc.tup.piii.entities.UserEntity.builder().id(userId).build();
        return MatchPlayerEntity.builder().user(user).slot(slot).build();
    }

    private static void assertRejected(ActionExecutionResult result, ErrorCode expected) {
        assertThat(result).isInstanceOf(ActionExecutionResult.Rejected.class);
        assertThat(((ActionExecutionResult.Rejected) result).errorCode()).isEqualTo(expected);
    }

    // ---- handle() guards -------------------------------------------------------

    @Test
    @DisplayName("match no existe → MATCH_NOT_FOUND")
    void handle_matchNotFound() {
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.empty());

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ChooseSide("HEADS"));

        assertRejected(result, ErrorCode.MATCH_NOT_FOUND);
    }

    @Test
    @DisplayName("match no está en SETUP → MATCH_NOT_ACTIVE")
    void handle_matchNotSetup() {
        // Service rejects before calling getLiveState or findByMatchId
        MatchEntity match = MatchEntity.builder().id(MATCH_ID).status(MatchStatus.ACTIVE).build();
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ChooseSide("HEADS"));

        assertRejected(result, ErrorCode.MATCH_NOT_ACTIVE);
    }

    @Test
    @DisplayName("usuario no es participante → NOT_PARTICIPANT")
    void handle_notParticipant() {
        MatchPlayerEntity stranger = playerEntity(999L, PlayerSlot.ONE);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(setupMatch()));
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(GameState.builder().build());
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(stranger));

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ChooseSide("HEADS"));

        assertRejected(result, ErrorCode.NOT_PARTICIPANT);
    }

    // ---- CHOOSE_SIDE -----------------------------------------------------------

    @Test
    @DisplayName("elegir HEADS, moneda cae HEADS → ganador = actor, fase → CHOOSE_STARTER_PENDING")
    void chooseSide_headsMatchesHeads_winnerIsActor() {
        GameState state = coinFlipState(Player.ONE);
        givenMatchSetup(state);
        when(coinFlipper.flip()).thenReturn(true);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ChooseSide("HEADS"));

        assertThat(result).isInstanceOf(ActionExecutionResult.Accepted.class);
        assertThat(state.getCoinFlipWinner()).isEqualTo(Player.ONE);
        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.CHOOSE_STARTER_PENDING);
    }

    @Test
    @DisplayName("elegir HEADS, moneda cae TAILS → ganador = oponente")
    void chooseSide_headsMissesTails_winnerIsOpponent() {
        GameState state = coinFlipState(Player.ONE);
        givenMatchSetup(state);
        when(coinFlipper.flip()).thenReturn(false);

        service.handle(MATCH_ID, USER_ONE_ID, new PlayerActionMessage.ChooseSide("HEADS"));

        assertThat(state.getCoinFlipWinner()).isEqualTo(Player.TWO);
    }

    @Test
    @DisplayName("elegir TAILS, moneda cae TAILS → ganador = actor")
    void chooseSide_tailsMatchesTails_winnerIsActor() {
        GameState state = coinFlipState(Player.TWO);
        givenMatchSetup(state);
        when(coinFlipper.flip()).thenReturn(false);

        service.handle(MATCH_ID, USER_TWO_ID, new PlayerActionMessage.ChooseSide("TAILS"));

        assertThat(state.getCoinFlipWinner()).isEqualTo(Player.TWO);
    }

    @Test
    @DisplayName("CHOOSE_SIDE en fase incorrecta → RULE_VIOLATION")
    void chooseSide_wrongPhase() {
        GameState state = chooseStarterState(Player.ONE);
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ChooseSide("HEADS"));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    @Test
    @DisplayName("CHOOSE_SIDE por quien no es el chooser → RULE_VIOLATION")
    void chooseSide_wrongActor() {
        GameState state = coinFlipState(Player.ONE); // ONE es el chooser
        givenMatchSetup(state);

        // TWO intenta elegir
        ActionExecutionResult result = service.handle(MATCH_ID, USER_TWO_ID,
                new PlayerActionMessage.ChooseSide("HEADS"));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    @Test
    @DisplayName("CHOOSE_SIDE con valor inválido → MALFORMED_PAYLOAD")
    void chooseSide_invalidSideValue() {
        GameState state = coinFlipState(Player.ONE);
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ChooseSide("NORTE"));

        assertRejected(result, ErrorCode.MALFORMED_PAYLOAD);
    }

    @Test
    @DisplayName("CHOOSE_SIDE exitoso → cancela timeout anterior y programa el siguiente")
    void chooseSide_cancelsAndReschedulesTimeout() {
        GameState state = coinFlipState(Player.ONE);
        givenMatchSetup(state);
        when(coinFlipper.flip()).thenReturn(true);

        service.handle(MATCH_ID, USER_ONE_ID, new PlayerActionMessage.ChooseSide("HEADS"));

        verify(timeoutScheduler).cancel(MATCH_ID);
        verify(timeoutScheduler).schedule(eq(MATCH_ID),
                eq(MatchSetupActionServiceImpl.COIN_FLIP_TIMEOUT_S), any());
    }

    // ---- CHOOSE_STARTER --------------------------------------------------------

    @Test
    @DisplayName("elegir SELF → starting player = winner (ONE)")
    void chooseStarter_self_starterIsWinner() {
        GameState state = chooseStarterState(Player.ONE);
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ChooseStarter("SELF"));

        assertThat(result).isInstanceOf(ActionExecutionResult.Accepted.class);
        assertThat(state.getStartingPlayer()).isEqualTo(Player.ONE);
    }

    @Test
    @DisplayName("elegir OPPONENT → starting player = TWO")
    void chooseStarter_opponent_starterIsOpponent() {
        GameState state = chooseStarterState(Player.ONE);
        givenMatchSetup(state);

        service.handle(MATCH_ID, USER_ONE_ID, new PlayerActionMessage.ChooseStarter("OPPONENT"));

        assertThat(state.getStartingPlayer()).isEqualTo(Player.TWO);
    }

    @Test
    @DisplayName("CHOOSE_STARTER transiciona a PLACEMENT_PENDING y reparte 7 cartas + 6 premios")
    void chooseStarter_setsPlacementPhaseAndDeals() {
        GameState state = chooseStarterState(Player.ONE);
        givenMatchSetup(state);

        service.handle(MATCH_ID, USER_ONE_ID, new PlayerActionMessage.ChooseStarter("SELF"));

        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.PLACEMENT_PENDING);
        assertThat(state.getPlayers().get(Player.ONE).getHand()).hasSize(7);
        assertThat(state.getPlayers().get(Player.TWO).getHand()).hasSize(7);
        assertThat(state.getPlayers().get(Player.ONE).getPrizeCards()).hasSize(6);
        assertThat(state.getPlayers().get(Player.TWO).getPrizeCards()).hasSize(6);
    }

    @Test
    @DisplayName("CHOOSE_STARTER en fase incorrecta → RULE_VIOLATION")
    void chooseStarter_wrongPhase() {
        GameState state = coinFlipState(Player.ONE);
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ChooseStarter("SELF"));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    @Test
    @DisplayName("CHOOSE_STARTER por quien no es el winner → RULE_VIOLATION")
    void chooseStarter_wrongActor() {
        GameState state = chooseStarterState(Player.ONE); // ONE es el winner
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_TWO_ID,
                new PlayerActionMessage.ChooseStarter("SELF"));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    // ---- PLACE_ACTIVE_SETUP ----------------------------------------------------

    @Test
    @DisplayName("colocar Básico válido como Activo → sale de la mano, entra al slot activo")
    void placeActive_validBasic_setsActive() {
        GameState state = placementState();
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceActiveSetup("p1-b1"));

        assertThat(result).isInstanceOf(ActionExecutionResult.Accepted.class);
        PlayerState ps1 = state.getPlayers().get(Player.ONE);
        assertThat(ps1.getActivePokemon()).isNotNull();
        assertThat(ps1.getActivePokemon().getCard().getId()).isEqualTo("p1-b1");
        assertThat(ps1.getHand()).isEmpty();
    }

    @Test
    @DisplayName("colocar Pokemon-EX como Activo -> cuenta como Basico")
    void placeActive_pokemonEx_setsActive() {
        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, psWithHand(pokemonEx("ex-0")));
        ps.put(Player.TWO, psWithHand(basic("p2-b1")));
        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.PLACEMENT_PENDING)
                .players(ps)
                .build();
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceActiveSetup("ex-0"));

        assertThat(result).isInstanceOf(ActionExecutionResult.Accepted.class);
        assertThat(state.getPlayers().get(Player.ONE).getActivePokemon()).isNotNull();
        assertThat(state.getPlayers().get(Player.ONE).getActivePokemon().getCard().getId())
                .isEqualTo("ex-0");
    }

    @Test
    @DisplayName("colocar Activo cuando el rival ya tiene el suyo → NO activa la partida (espera CONFIRM_PLACEMENT)")
    void placeActive_bothHaveActive_doesNotAutoActivate() {
        GameState state = placementState();
        state.getPlayers().get(Player.TWO).setActivePokemon(
                CardInPlay.builder().card(basic("p2-b1")).build());
        state.getPlayers().get(Player.TWO).getHand().clear();
        givenMatchSetup(state);

        service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceActiveSetup("p1-b1"));

        assertThat(state.getMatchState()).isEqualTo(MatchState.SETUP);
        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.PLACEMENT_PENDING);
    }

    @Test
    @DisplayName("solo un jugador tiene Activo → sigue en PLACEMENT_PENDING")
    void placeActive_onlyOnePlaced_staysPlacement() {
        GameState state = placementState();
        givenMatchSetup(state);

        service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceActiveSetup("p1-b1"));

        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.PLACEMENT_PENDING);
        assertThat(state.getMatchState()).isEqualTo(MatchState.SETUP);
    }

    @Test
    @DisplayName("ya tiene Activo → RULE_VIOLATION")
    void placeActive_alreadyHasActive() {
        GameState state = placementState();
        state.getPlayers().get(Player.ONE).setActivePokemon(
                CardInPlay.builder().card(basic("already")).build());
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceActiveSetup("p1-b1"));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    @Test
    @DisplayName("carta no está en la mano → RULE_VIOLATION")
    void placeActive_cardNotInHand() {
        GameState state = placementState();
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceActiveSetup("inexistente"));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    @Test
    @DisplayName("carta no es Pokémon Básico → RULE_VIOLATION")
    void placeActive_cardNotBasic() {
        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, psWithHand(nonBasic("energy1")));
        ps.put(Player.TWO, PlayerState.builder().build());
        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.PLACEMENT_PENDING)
                .players(ps)
                .build();
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceActiveSetup("energy1"));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    @Test
    @DisplayName("PLACE_ACTIVE en fase incorrecta → RULE_VIOLATION")
    void placeActive_wrongPhase() {
        GameState state = coinFlipState(Player.ONE);
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceActiveSetup("p1-b1"));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    // ---- CONFIRM_PLACEMENT -----------------------------------------------------

    @Test
    @DisplayName("CONFIRM_PLACEMENT ambos activos y rival ya confirmó → activa la partida")
    void confirmPlacement_bothReady_activatesMatch() {
        GameState state = placementState();
        // Pre-coloco ambos activos; P2 ya confirmó su listo
        state.getPlayers().get(Player.ONE).setActivePokemon(
                CardInPlay.builder().card(basic("p1-b1")).build());
        state.getPlayers().get(Player.ONE).getHand().clear();
        state.getPlayers().get(Player.TWO).setActivePokemon(
                CardInPlay.builder().card(basic("p2-b1")).build());
        state.getPlayers().get(Player.TWO).getHand().clear();
        state.getPlayers().get(Player.TWO).setSetupConfirmed(true);
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ConfirmPlacement());

        assertThat(result).isInstanceOf(ActionExecutionResult.Accepted.class);
        assertThat(state.getMatchState()).isEqualTo(MatchState.ACTIVE);
        assertThat(state.getTurnNumber()).isEqualTo(1);
        assertThat(state.getSetupPhase()).isNull();
        verify(gameEngine).startTurn(state);
    }

    @Test
    @DisplayName("CONFIRM_PLACEMENT propio OK pero rival aún no confirmó → queda en PLACEMENT_PENDING y broadcastea")
    void confirmPlacement_onlyOneReady_staysPlacement() {
        GameState state = placementState();
        state.getPlayers().get(Player.ONE).setActivePokemon(
                CardInPlay.builder().card(basic("p1-b1")).build());
        state.getPlayers().get(Player.ONE).getHand().clear();
        state.getPlayers().get(Player.TWO).setActivePokemon(
                CardInPlay.builder().card(basic("p2-b1")).build());
        state.getPlayers().get(Player.TWO).getHand().clear();
        // P2 NO ha confirmado aún → bothPlayersConfirmed = false
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ConfirmPlacement());

        assertThat(result).isInstanceOf(ActionExecutionResult.Accepted.class);
        assertThat(state.getMatchState()).isEqualTo(MatchState.SETUP);
        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.PLACEMENT_PENDING);
        assertThat(state.getPlayers().get(Player.ONE).isSetupConfirmed()).isTrue();
        verify(stateNotifier).broadcastState(MATCH_ID);
    }

    @Test
    @DisplayName("CONFIRM_PLACEMENT sin Activo colocado → RULE_VIOLATION")
    void confirmPlacement_noActiveYet_rejected() {
        GameState state = placementState();
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ConfirmPlacement());

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    @Test
    @DisplayName("CONFIRM_PLACEMENT en fase incorrecta → RULE_VIOLATION")
    void confirmPlacement_wrongPhase() {
        GameState state = coinFlipState(Player.ONE);
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.ConfirmPlacement());

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    @Test
    @DisplayName("CONFIRM_PLACEMENT ambos confirmados → cancela timeout del scheduler")
    void confirmPlacement_bothReady_cancelsTimeout() {
        GameState state = placementState();
        state.getPlayers().get(Player.ONE).setActivePokemon(
                CardInPlay.builder().card(basic("p1-b1")).build());
        state.getPlayers().get(Player.ONE).getHand().clear();
        state.getPlayers().get(Player.TWO).setActivePokemon(
                CardInPlay.builder().card(basic("p2-b1")).build());
        state.getPlayers().get(Player.TWO).getHand().clear();
        state.getPlayers().get(Player.TWO).setSetupConfirmed(true);
        givenMatchSetup(state);

        service.handle(MATCH_ID, USER_ONE_ID, new PlayerActionMessage.ConfirmPlacement());

        verify(timeoutScheduler).cancel(MATCH_ID);
    }

    // ---- PLACE_BENCH_SETUP -----------------------------------------------------

    @Test
    @DisplayName("colocar Básico en Banca → sale de la mano, entra a la banca")
    void placeBench_validBasic_addsToBench() {
        Card basicCard = basic("bench-b1");
        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, psWithHand(basicCard));
        ps.put(Player.TWO, PlayerState.builder().build());
        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.PLACEMENT_PENDING)
                .players(ps)
                .build();
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceBenchSetup("bench-b1", 0));

        assertThat(result).isInstanceOf(ActionExecutionResult.Accepted.class);
        assertThat(state.getPlayers().get(Player.ONE).getBench()).hasSize(1);
        assertThat(state.getPlayers().get(Player.ONE).getHand()).isEmpty();
    }

    @Test
    @DisplayName("banca llena (5 Pokémon) → RULE_VIOLATION")
    void placeBench_benchFull() {
        List<CardInPlay> fullBench = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            fullBench.add(CardInPlay.builder().card(basic("bench-" + i)).build());
        }
        PlayerState ps1 = PlayerState.builder()
                .hand(new ArrayList<>(List.of(basic("extra"))))
                .bench(fullBench)
                .build();
        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, ps1);
        ps.put(Player.TWO, PlayerState.builder().build());
        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.PLACEMENT_PENDING)
                .players(ps)
                .build();
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceBenchSetup("extra", 0));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    @Test
    @DisplayName("PLACE_BENCH en fase incorrecta → RULE_VIOLATION")
    void placeBench_wrongPhase() {
        GameState state = coinFlipState(Player.ONE);
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_ONE_ID,
                new PlayerActionMessage.PlaceBenchSetup("x", 0));

        assertRejected(result, ErrorCode.RULE_VIOLATION);
    }

    // ---- handleCoinFlipTimeout -------------------------------------------------

    @Test
    @DisplayName("timeout de coin flip → resuelve y transiciona a CHOOSE_STARTER_PENDING")
    void coinFlipTimeout_resolvesAndTransitions() {
        GameState state = coinFlipState(Player.ONE);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);
        when(coinFlipper.flip()).thenReturn(true);

        service.handleCoinFlipTimeout(MATCH_ID);

        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.CHOOSE_STARTER_PENDING);
        assertThat(state.getCoinFlipWinner()).isNotNull();
        verify(timeoutScheduler).schedule(eq(MATCH_ID),
                eq(MatchSetupActionServiceImpl.COIN_FLIP_TIMEOUT_S), any());
    }

    @Test
    @DisplayName("timeout en fase incorrecta → no-op (no se llama al coinFlipper)")
    void coinFlipTimeout_wrongPhase_noOp() {
        GameState state = chooseStarterState(Player.ONE);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);

        service.handleCoinFlipTimeout(MATCH_ID);

        verify(coinFlipper, never()).flip();
    }

    @Test
    @DisplayName("timeout sin estado de juego → no-op")
    void coinFlipTimeout_nullState_noOp() {
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(null);

        service.handleCoinFlipTimeout(MATCH_ID);

        verify(coinFlipper, never()).flip();
    }

    // ---- autoChooseStarter -----------------------------------------------------

    @Test
    @DisplayName("autoChooseStarter en CHOOSE_STARTER_PENDING → transiciona a PLACEMENT_PENDING")
    void autoChooseStarter_triggersDealing() {
        GameState state = chooseStarterState(Player.ONE);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);
        when(coinFlipper.flip()).thenReturn(true);

        service.autoChooseStarter(MATCH_ID);

        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.PLACEMENT_PENDING);
    }

    @Test
    @DisplayName("autoChooseStarter en fase incorrecta → no-op")
    void autoChooseStarter_wrongPhase_noOp() {
        GameState state = coinFlipState(Player.ONE);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);

        service.autoChooseStarter(MATCH_ID);

        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.COIN_FLIP_PENDING);
    }

    // ---- autoPlaceActive -------------------------------------------------------

    @Test
    @DisplayName("autoPlaceActive → coloca básico para ambos y activa la partida")
    void autoPlaceActive_placesAndActivates() {
        GameState state = placementState();
        MatchEntity match = setupMatch();
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));

        service.autoPlaceActive(MATCH_ID);

        assertThat(state.getPlayers().get(Player.ONE).getActivePokemon()).isNotNull();
        assertThat(state.getPlayers().get(Player.TWO).getActivePokemon()).isNotNull();
        assertThat(state.getMatchState()).isEqualTo(MatchState.ACTIVE);
    }

    @Test
    @DisplayName("autoPlaceActive en fase incorrecta → no-op")
    void autoPlaceActive_wrongPhase_noOp() {
        GameState state = coinFlipState(Player.ONE);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);

        service.autoPlaceActive(MATCH_ID);

        assertThat(state.getMatchState()).isEqualTo(MatchState.SETUP);
    }

    // ---- dealAndStartPlacement -------------------------------------------------

    @Test
    @DisplayName("dealAndStartPlacement → 7 cartas en mano y 6 premios por jugador")
    void dealAndStartPlacement_dealsHandAndPrizes() {
        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, psWithDeck(2, 18)); // básico en las 2 primeras → sin mulligan
        ps.put(Player.TWO, psWithDeck(2, 18));
        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.CHOOSE_STARTER_PENDING)
                .players(ps)
                .build();

        service.dealAndStartPlacement(MATCH_ID, state, Player.ONE);

        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.PLACEMENT_PENDING);
        assertThat(state.getStartingPlayer()).isEqualTo(Player.ONE);
        assertThat(state.getPlayers().get(Player.ONE).getHand()).hasSize(7);
        assertThat(state.getPlayers().get(Player.TWO).getHand()).hasSize(7);
        assertThat(state.getPlayers().get(Player.ONE).getPrizeCards()).hasSize(6);
        assertThat(state.getPlayers().get(Player.TWO).getPrizeCards()).hasSize(6);
    }

    @Test
    @DisplayName("dealAndStartPlacement con 1 mulligan -> espera eleccion de bonus")
    void dealAndStartPlacement_mulligan_waitsForBonusChoice() {
        // P1: primeras 7 cartas no-básicas → mulligan, luego 1 básico
        Deque<Card> p1Deck = new ArrayDeque<>();
        for (int i = 0; i < 7; i++) p1Deck.add(nonBasic("n-" + i));
        p1Deck.add(basic("b0"));
        for (int i = 0; i < 12; i++) p1Deck.add(nonBasic("m-" + i));

        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, PlayerState.builder().deckPile(p1Deck).build());
        ps.put(Player.TWO, psWithDeck(2, 18)); // P2 sin mulligan

        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.CHOOSE_STARTER_PENDING)
                .players(ps)
                .build();

        service.dealAndStartPlacement(MATCH_ID, state, Player.ONE);

        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.MULLIGAN_BONUS_PENDING);
        assertThat(state.getSetupMulligans()).containsEntry(Player.ONE, 1);
        assertThat(state.getPlayers().get(Player.TWO).getHand()).hasSize(7);
        assertThat(state.getPlayers().get(Player.ONE).getPrizeCards()).isEmpty();
        assertThat(state.getPlayers().get(Player.TWO).getPrizeCards()).isEmpty();
    }

    @Test
    @DisplayName("MULLIGAN_BONUS roba lo elegido y avanza a placement")
    void mulliganBonus_validChoice_drawsAndStartsPlacement() {
        Map<Player, Integer> mulligans = new EnumMap<>(Player.class);
        mulligans.put(Player.ONE, 1);
        mulligans.put(Player.TWO, 0);

        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, psWithDeck(2, 18));
        ps.put(Player.TWO, psWithDeck(2, 18));
        drawNForTest(ps.get(Player.ONE), 7);
        drawNForTest(ps.get(Player.TWO), 7);

        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.MULLIGAN_BONUS_PENDING)
                .setupMulligans(mulligans)
                .players(ps)
                .build();
        givenMatchSetup(state);

        ActionExecutionResult result = service.handle(MATCH_ID, USER_TWO_ID,
                new PlayerActionMessage.MulliganBonus(1));

        assertThat(result).isInstanceOf(ActionExecutionResult.Accepted.class);
        assertThat(state.getPlayers().get(Player.TWO).getHand()).hasSize(8);
        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.PLACEMENT_PENDING);
        assertThat(state.getPlayers().get(Player.ONE).getPrizeCards()).hasSize(6);
        assertThat(state.getPlayers().get(Player.TWO).getPrizeCards()).hasSize(6);
    }

    @Test
    @DisplayName("dealAndStartPlacement con POKEMON_EX en mano inicial -> no declara mulligan")
    void dealAndStartPlacement_pokemonExInOpeningHand_doesNotMulligan() {
        Deque<Card> p1Deck = new ArrayDeque<>();
        p1Deck.add(pokemonEx("ex-0"));
        for (int i = 0; i < 19; i++) p1Deck.add(nonBasic("n-" + i));

        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, PlayerState.builder().deckPile(p1Deck).build());
        ps.put(Player.TWO, psWithDeck(2, 18));

        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.CHOOSE_STARTER_PENDING)
                .players(ps)
                .build();

        service.dealAndStartPlacement(MATCH_ID, state, Player.ONE);

        assertThat(state.getPlayers().get(Player.ONE).getHand())
                .extracting(Card::getId)
                .contains("ex-0");
        assertThat(state.getPlayers().get(Player.TWO).getHand()).hasSize(7);
    }

    @Test
    @DisplayName("dealAndStartPlacement redealea hasta encontrar POKEMON_EX")
    void dealAndStartPlacement_mulliganUntilPokemonEx() {
        Deque<Card> p1Deck = new ArrayDeque<>();
        for (int i = 0; i < 7; i++) p1Deck.add(nonBasic("n-" + i));
        p1Deck.add(pokemonEx("ex-0"));
        for (int i = 0; i < 12; i++) p1Deck.add(nonBasic("m-" + i));

        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, PlayerState.builder().deckPile(p1Deck).build());
        ps.put(Player.TWO, psWithDeck(2, 18));

        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.CHOOSE_STARTER_PENDING)
                .players(ps)
                .build();

        service.dealAndStartPlacement(MATCH_ID, state, Player.ONE);

        assertThat(state.getPlayers().get(Player.ONE).getHand())
                .extracting(Card::getId)
                .contains("ex-0");
        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.MULLIGAN_BONUS_PENDING);
        assertThat(state.getSetupMulligans()).containsEntry(Player.ONE, 1);
        assertThat(state.getPlayers().get(Player.TWO).getHand()).hasSize(7);
    }

    @Test
    @DisplayName("dealAndStartPlacement → programa timeout de 30s")
    void dealAndStartPlacement_schedulesPlacementTimeout() {
        Map<Player, PlayerState> ps = new EnumMap<>(Player.class);
        ps.put(Player.ONE, psWithDeck(2, 18));
        ps.put(Player.TWO, psWithDeck(2, 18));
        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.CHOOSE_STARTER_PENDING)
                .players(ps)
                .build();

        service.dealAndStartPlacement(MATCH_ID, state, Player.ONE);

        verify(timeoutScheduler).schedule(eq(MATCH_ID),
                eq(MatchSetupActionServiceImpl.PLACEMENT_TIMEOUT_S), any());
    }
}
