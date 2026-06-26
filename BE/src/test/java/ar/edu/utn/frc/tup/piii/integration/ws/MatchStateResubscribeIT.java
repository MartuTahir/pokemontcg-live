package ar.edu.utn.frc.tup.piii.integration.ws;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.auth.JwtService;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import ar.edu.utn.frc.tup.piii.integration.match.MatchITSupport;
import ar.edu.utn.frc.tup.piii.match.MatchStateRegistry;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

/**
 * #222 / RNF-05 — re-subscribing to {@code /user/queue/match/{id}/state}
 * immediately replays the latest perspective-filtered state to that subscriber:
 *
 * <ul>
 *   <li>P1 reconnects after acting → receives the state reflecting its turn,
 *       without losing it.</li>
 *   <li>A simulated server restart (registry evicted) still replays the last
 *       snapshot faithfully, reconstructed from disk.</li>
 *   <li>A non-participant subscribing gets nothing (RNF-03).</li>
 * </ul>
 *
 * <p>{@code RANDOM_PORT} is required: STOMP needs a real servlet container, the
 * same stack {@link MatchActionFlowIT} runs on.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MatchStateResubscribeIT extends AbstractIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired private JwtService jwtService;
    @Autowired private MatchITSupport support;
    @Autowired private MatchRepository matchRepository;
    @Autowired private MatchPlayerRepository matchPlayerRepository;
    @Autowired private MatchStateRegistry stateRegistry;
    @Autowired private MatchStateService matchStateService;
    @Autowired private CardRepository cardRepository;
    @Autowired private ObjectMapper objectMapper;

    private WebSocketStompClient stompClient;
    private Long activeMatchId;

    @BeforeEach
    void setUp() {
        support.resetAll();
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        stompClient.setMessageConverter(converter);
    }

    @AfterEach
    void tearDown() {
        if (activeMatchId != null) {
            stateRegistry.evict(activeMatchId);
        }
    }

    @Test
    @DisplayName("P1 actuó y reconecta → al re-suscribirse recibe su estado sin perder el turno")
    void reconnect_resendsStateReflectingTurn() throws Exception {
        UserEntity p1 = support.registerUser("re-p1");
        UserEntity p2 = support.registerUser("re-p2");
        Long matchId = persistActiveMatch(p1, p2);
        // El engine ya aplicó 2 acciones: turno 3, sigue siendo turno de P1.
        stateRegistry.put(matchId, liveState(Player.ONE, 3));
        // Y dejaron rastro en el log: la reconexión SÍ debe arrastrarlo para que el
        // panel del registro (#387) tenga la historia desde el primer estado. El plan
        // original era servirlo por REST aparte (#126) pero ese fetch nunca se cableó,
        // así que el log viaja embebido en el resend (commit 52fa5ec).
        matchStateService.appendLog(matchId, 3, "TURN_STARTED", "{}");

        StompSession session = connectAs(p1);
        LinkedBlockingQueue<MatchStateDto> states = subscribeToState(session, matchId);

        MatchStateDto state = states.poll(5, TimeUnit.SECONDS);
        assertThat(state).as("re-suscribirse debe reenviar el estado al instante").isNotNull();
        assertThat(state.getMatchId()).isEqualTo(matchId);
        assertThat(state.getState()).isEqualTo("ACTIVE");
        assertThat(state.getCurrentTurn().getPlayer()).isEqualTo(1);
        assertThat(state.getCurrentTurn().getTurnNumber()).isEqualTo(3);
        assertThat(state.getLog())
                .as("#387 — la reconexión reenvía el log para que el panel del registro arranque con la historia")
                .isNotNull()
                .extracting("eventType")
                .containsExactly("TURN_STARTED");
        session.disconnect();
    }

    @Test
    @DisplayName("Reinicio del server (registry vacío) → reconstruye del snapshot y reenvía consistente")
    void reconnectAfterRestart_reconstructsFromSnapshot() throws Exception {
        UserEntity p1 = support.registerUser("rs-p1");
        UserEntity p2 = support.registerUser("rs-p2");
        Long matchId = persistActiveMatch(p1, p2);
        persistCards("xy1-rs-a", "xy1-rs-b", "xy1-rs-c");
        matchStateService.persistSnapshot(matchId, snapshotState());
        // "Apaga + prende": la copia en RAM se pierde, sólo queda el snapshot.
        stateRegistry.evict(matchId);

        StompSession session = connectAs(p1);
        LinkedBlockingQueue<MatchStateDto> states = subscribeToState(session, matchId);

        MatchStateDto state = states.poll(5, TimeUnit.SECONDS);
        assertThat(state).isNotNull();
        assertThat(state.getCurrentTurn().getTurnNumber()).isEqualTo(3);
        assertThat(state.getYou().getActive().getCard().getId())
                .as("el estado reconstruido conserva el activo de P1")
                .isEqualTo("xy1-rs-a");
        session.disconnect();
    }

    @Test
    @DisplayName("No participante se suscribe → no recibe estado (RNF-03)")
    void nonParticipant_receivesNoState() throws Exception {
        UserEntity p1 = support.registerUser("np-p1");
        UserEntity p2 = support.registerUser("np-p2");
        UserEntity outsider = support.registerUser("np-out");
        Long matchId = persistActiveMatch(p1, p2);
        stateRegistry.put(matchId, liveState(Player.ONE, 3));

        StompSession session = connectAs(outsider);
        LinkedBlockingQueue<MatchStateDto> states = subscribeToState(session, matchId);

        MatchStateDto state = states.poll(2, TimeUnit.SECONDS);
        assertThat(state).as("un no participante no debe recibir estado").isNull();
        session.disconnect();
    }

    @Test
    @DisplayName("Partida FINISHED → al reconectar reenvía el estado final con el ganador")
    void reconnectFinishedMatch_resendsFinalStateWithWinner() throws Exception {
        UserEntity p1 = support.registerUser("fin-p1");
        UserEntity p2 = support.registerUser("fin-p2");
        // P2 (slot TWO) ganó; el estado motor quedó en el último turno jugado.
        Long matchId = persistMatch(p1, p2, MatchStatus.FINISHED, p2);
        stateRegistry.put(matchId, liveState(Player.ONE, 5));

        StompSession session = connectAs(p1);
        LinkedBlockingQueue<MatchStateDto> states = subscribeToState(session, matchId);

        MatchStateDto state = states.poll(5, TimeUnit.SECONDS);
        assertThat(state).isNotNull();
        assertThat(state.getState()).as("flag de fin de partida").isEqualTo("FINISHED");
        assertThat(state.getWinner()).as("P2 es el slot 2").isEqualTo(2);
        session.disconnect();
    }

    @Test
    @DisplayName("Sin snapshot (partida recién creada) → reenvía la vista lifecycle-only")
    void reconnectWithoutSnapshot_resendsLifecycleOnlyView() throws Exception {
        UserEntity p1 = support.registerUser("ns-p1");
        UserEntity p2 = support.registerUser("ns-p2");
        // Sin registry ni snapshot: la partida no arrancó ninguna acción de motor.
        Long matchId = persistMatch(p1, p2, MatchStatus.WAITING, null);

        StompSession session = connectAs(p1);
        LinkedBlockingQueue<MatchStateDto> states = subscribeToState(session, matchId);

        MatchStateDto state = states.poll(5, TimeUnit.SECONDS);
        assertThat(state).as("también se reenvía estado aunque no haya snapshot").isNotNull();
        assertThat(state.getState()).isEqualTo("WAITING");
        assertThat(state.getCurrentTurn()).as("sin estado de motor todavía").isNull();
        assertThat(state.getYou()).as("vista propia presente aunque vacía").isNotNull();
        assertThat(state.getYou().getHand()).isEmpty();
        session.disconnect();
    }

    // ---- fixtures ----------------------------------------------------------

    private Long persistActiveMatch(UserEntity p1, UserEntity p2) {
        return persistMatch(p1, p2, MatchStatus.ACTIVE, null);
    }

    private Long persistMatch(UserEntity p1, UserEntity p2, MatchStatus status, UserEntity winner) {
        DeckEntity p1Deck = support.persistValidDeck(p1, "re-p1-deck");
        DeckEntity p2Deck = support.persistValidDeck(p2, "re-p2-deck");
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(status)
                .winner(winner)
                .suddenDeathRounds(0)
                .build());
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(p1).deck(p1Deck).slot(PlayerSlot.ONE).build());
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(p2).deck(p2Deck).slot(PlayerSlot.TWO).build());
        this.activeMatchId = match.getId();
        return match.getId();
    }

    private GameState liveState(Player current, int turnNumber) {
        EnumMap<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().build());
        players.put(Player.TWO, PlayerState.builder().build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(current)
                .startingPlayer(Player.ONE)
                .turnNumber(turnNumber)
                .players(players)
                .build();
    }

    private GameState snapshotState() {
        PlayerState one = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-rs-a")).build())
                .hand(new ArrayList<>(List.of(card("xy1-rs-b"))))
                .deckPile(new ArrayDeque<>(List.of(card("xy1-rs-c"))))
                .build();
        PlayerState two = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-rs-b")).build())
                .build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .players(players)
                .build();
    }

    private Card card(String id) {
        return Card.builder().id(id).name("Card " + id).type(CardType.POKEMON_BASICO).build();
    }

    private void persistCards(String... ids) {
        for (String id : ids) {
            cardRepository.save(CardEntity.builder()
                    .id(id).name("Card " + id).type(CardType.POKEMON_BASICO).setCode("xy1").build());
        }
    }

    private StompSession connectAs(UserEntity user) throws Exception {
        StompHeaders headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + jwtService.generateToken(user.getId()));
        return stompClient
                .connectAsync("ws://localhost:" + port + "/ws/websocket",
                        new WebSocketHttpHeaders(), headers, new StompSessionHandlerAdapter() { })
                .get(5, TimeUnit.SECONDS);
    }

    private LinkedBlockingQueue<MatchStateDto> subscribeToState(StompSession session, Long matchId) {
        LinkedBlockingQueue<MatchStateDto> queue = new LinkedBlockingQueue<>();
        session.subscribe("/user/queue/match/" + matchId + "/state", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders h) {
                return MatchStateDto.class;
            }

            @Override
            public void handleFrame(StompHeaders h, Object payload) {
                queue.offer((MatchStateDto) payload);
            }
        });
        return queue;
    }
}
