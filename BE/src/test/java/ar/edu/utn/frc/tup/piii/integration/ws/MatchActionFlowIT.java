package ar.edu.utn.frc.tup.piii.integration.ws;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.auth.JwtService;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ActionRejectedMessage;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import ar.edu.utn.frc.tup.piii.integration.match.MatchITSupport;
import ar.edu.utn.frc.tup.piii.match.MatchStateRegistry;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Type;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

/**
 * End-to-end contract of {@code /app/match/{id}/action} (#216):
 * the controller dispatches valid actions to the engine and surfaces every
 * rejection — outsider, ruled-out, malformed — on the sender's
 * {@code /user/queue/errors} with the stable {@link ErrorCode} the FE branches
 * on.
 *
 * <p>The {@code @SpringBootTest(RANDOM_PORT)} stack is required because STOMP
 * needs a real servlet container; {@code MockMvc} cannot drive a CONNECT
 * frame. {@code AbstractIntegrationTest} brings the singleton Postgres
 * Testcontainer, so the FK chain has to be cleaned in dependency order
 * between tests — the same pattern {@code WebSocketAuthIT} uses.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MatchActionFlowIT extends AbstractIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired private JwtService jwtService;
    @Autowired private MatchITSupport support;
    @Autowired private MatchRepository matchRepository;
    @Autowired private MatchPlayerRepository matchPlayerRepository;
    @Autowired private MatchStateRegistry stateRegistry;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private ObjectMapper objectMapper;

    private WebSocketStompClient stompClient;

    @BeforeEach
    void setUp() {
        // FK-safe cleanup the matchmaking ITs share; the singleton
        // Testcontainer survives across the whole suite.
        support.resetAll();

        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        stompClient.setMessageConverter(converter);
    }

    @Test
    @DisplayName("P1 manda EndTurn en su turno → engine procesa, no llega ACTION_REJECTED")
    void happyPath_validAction_noRejection() throws Exception {
        UserEntity p1 = persistUser("flow-p1");
        UserEntity p2 = persistUser("flow-p2");
        Long matchId = persistActiveMatch(p1, p2);
        stateRegistry.put(matchId, gameStateOf(Player.ONE, TurnPhase.MAIN));

        StompSession session = connectAs(p1);
        LinkedBlockingQueue<ActionRejectedMessage> errors = subscribeToErrors(session);

        session.send("/app/match/" + matchId + "/action", Map.of("type", "END_TURN"));

        ActionRejectedMessage rejection = errors.poll(2, TimeUnit.SECONDS);
        assertThat(rejection)
                .as("una acción válida no debe disparar ACTION_REJECTED")
                .isNull();
        session.disconnect();
    }

    @Test
    @DisplayName("Outsider envía acción a la partida → ACTION_REJECTED con NOT_PARTICIPANT")
    void outsider_isRejected_withNotParticipant() throws Exception {
        UserEntity p1 = persistUser("flow-p1-out");
        UserEntity p2 = persistUser("flow-p2-out");
        UserEntity outsider = persistUser("flow-outsider");
        Long matchId = persistActiveMatch(p1, p2);
        stateRegistry.put(matchId, gameStateOf(Player.ONE, TurnPhase.MAIN));

        StompSession session = connectAs(outsider);
        LinkedBlockingQueue<ActionRejectedMessage> errors = subscribeToErrors(session);

        session.send("/app/match/" + matchId + "/action", Map.of("type", "END_TURN"));

        ActionRejectedMessage rejection = errors.poll(3, TimeUnit.SECONDS);
        assertThat(rejection).isNotNull();
        assertThat(rejection.errorCode()).isEqualTo(ErrorCode.NOT_PARTICIPANT);
        assertThat(rejection.matchId()).isEqualTo(matchId);
        assertThat(rejection.actionType()).isEqualTo("END_TURN");
        assertThat(rejection.reason()).contains(String.valueOf(matchId));
        session.disconnect();
    }

    @Test
    @DisplayName("P1 actúa cuando es turno de P2 → ACTION_REJECTED con RULE_VIOLATION")
    void actingOutOfTurn_isRejected_withRuleViolation() throws Exception {
        UserEntity p1 = persistUser("flow-p1-rule");
        UserEntity p2 = persistUser("flow-p2-rule");
        Long matchId = persistActiveMatch(p1, p2);
        // Es turno de Player.TWO. El RuleValidator rechaza acciones de Player.ONE.
        stateRegistry.put(matchId, gameStateOf(Player.TWO, TurnPhase.MAIN));

        StompSession session = connectAs(p1);
        LinkedBlockingQueue<ActionRejectedMessage> errors = subscribeToErrors(session);

        session.send("/app/match/" + matchId + "/action", Map.of("type", "END_TURN"));

        ActionRejectedMessage rejection = errors.poll(3, TimeUnit.SECONDS);
        assertThat(rejection).isNotNull();
        assertThat(rejection.errorCode()).isEqualTo(ErrorCode.RULE_VIOLATION);
        assertThat(rejection.reason())
                .as("el reason debe venir del RuleValidator, no del stacktrace")
                .isNotBlank()
                .doesNotContain("Exception");
        session.disconnect();
    }

    // ---- fixtures ----------------------------------------------------------

    private UserEntity persistUser(String username) {
        return support.registerUser(username);
    }

    private Long persistActiveMatch(UserEntity p1, UserEntity p2) {
        // MatchPlayer.deck is NOT NULL — give each side any persisted deck.
        DeckEntity p1Deck = support.persistValidDeck(p1, "flow-p1");
        DeckEntity p2Deck = support.persistValidDeck(p2, "flow-p2");
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(0)
                .build());
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(p1).deck(p1Deck).slot(PlayerSlot.ONE).build());
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(p2).deck(p2Deck).slot(PlayerSlot.TWO).build());
        return match.getId();
    }

    private GameState gameStateOf(Player current, TurnPhase phase) {
        EnumMap<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().build());
        players.put(Player.TWO, PlayerState.builder().build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(phase)
                .currentPlayer(current)
                .startingPlayer(Player.ONE)
                .turnNumber(3) // > 1: salimos del paréntesis de la primera ronda
                .players(players)
                .build();
    }

    private StompSession connectAs(UserEntity user) throws Exception {
        StompHeaders headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + jwtService.generateToken(user.getId()));
        return stompClient
                .connectAsync("ws://localhost:" + port + "/ws/websocket",
                        new WebSocketHttpHeaders(), headers, new StompSessionHandlerAdapter() { })
                .get(5, TimeUnit.SECONDS);
    }

    private LinkedBlockingQueue<ActionRejectedMessage> subscribeToErrors(StompSession session) {
        LinkedBlockingQueue<ActionRejectedMessage> queue = new LinkedBlockingQueue<>();
        session.subscribe("/user/queue/errors", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders h) {
                return ActionRejectedMessage.class;
            }

            @Override
            public void handleFrame(StompHeaders h, Object payload) {
                queue.offer((ActionRejectedMessage) payload);
            }
        });
        return queue;
    }
}
