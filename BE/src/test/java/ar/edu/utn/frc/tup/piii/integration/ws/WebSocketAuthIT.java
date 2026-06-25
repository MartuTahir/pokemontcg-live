package ar.edu.utn.frc.tup.piii.integration.ws;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.fail;

import ar.edu.utn.frc.tup.piii.auth.JwtService;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

/**
 * STOMP CONNECT auth contract (#215): valid Bearer JWT is accepted and the
 * principal is bound to the WebSocket session; missing or invalid Bearer
 * tokens close the connection.
 *
 * <p>{@code RANDOM_PORT} starts a real servlet container so the
 * {@code /ws/websocket} endpoint is reachable — {@code MockMvc} cannot drive
 * a real WebSocket handshake. {@code SimpUserRegistry} is the Spring-provided
 * source of truth for "which authenticated principals have an open session",
 * which lets us assert the interceptor populated the principal without adding
 * a {@code @MessageMapping} just for the test (scope of #215 is wiring only).</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebSocketAuthIT extends AbstractIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;
    @Autowired private SimpUserRegistry simpUserRegistry;
    @Autowired private JdbcTemplate jdbcTemplate;

    private WebSocketStompClient stompClient;

    @BeforeEach
    void setUp() {
        // Singleton Testcontainer is shared with the matchmaking ITs; clear in
        // FK order so a previous suite's decks/matches do not block deleting
        // the users they referenced.
        jdbcTemplate.update("DELETE FROM match_log");
        jdbcTemplate.update("DELETE FROM match_snapshots");
        jdbcTemplate.update("DELETE FROM match_players");
        jdbcTemplate.update("DELETE FROM matches");
        jdbcTemplate.update("DELETE FROM deck_cards");
        jdbcTemplate.update("DELETE FROM decks");
        jdbcTemplate.update("DELETE FROM cards");
        jdbcTemplate.update("DELETE FROM users");

        // Native WebSocket client — SockJS endpoint also exposes /ws/websocket
        // for native upgrades, no fallback handshake needed.
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());
    }

    @Test
    @DisplayName("CONNECT con Bearer válido → session conectada y Principal poblado")
    void connect_withValidJwt_succeedsAndBindsPrincipal() throws Exception {
        UserEntity user = persistUser("ws-good");
        String token = jwtService.generateToken(user.getId());

        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + token);

        StompSession session = stompClient
                .connectAsync(wsUrl(), new WebSocketHttpHeaders(), connectHeaders, sessionHandler())
                .get(5, TimeUnit.SECONDS);

        try {
            assertThat(session.isConnected())
                    .as("la sesión debe quedar conectada tras el CONNECTED frame")
                    .isTrue();
            awaitPrincipalRegistered(user.getId().toString());
        } finally {
            if (session.isConnected()) {
                session.disconnect();
            }
        }
    }

    @Test
    @DisplayName("CONNECT sin Authorization → conexión rechazada")
    void connect_withoutAuthorizationHeader_isRejected() {
        StompHeaders connectHeaders = new StompHeaders(); // no Authorization

        assertThatThrownBy(() -> stompClient
                .connectAsync(wsUrl(), new WebSocketHttpHeaders(), connectHeaders, sessionHandler())
                .get(5, TimeUnit.SECONDS))
                .isInstanceOfAny(ExecutionException.class, TimeoutException.class);
    }

    @Test
    @DisplayName("CONNECT con Bearer inválido → conexión rechazada")
    void connect_withInvalidBearer_isRejected() {
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer not.a.valid.jwt");

        assertThatThrownBy(() -> stompClient
                .connectAsync(wsUrl(), new WebSocketHttpHeaders(), connectHeaders, sessionHandler())
                .get(5, TimeUnit.SECONDS))
                .isInstanceOfAny(ExecutionException.class, TimeoutException.class);
    }

    // ---- helpers -----------------------------------------------------------

    private String wsUrl() {
        return "ws://localhost:" + port + "/ws/websocket";
    }

    private StompSessionHandlerAdapter sessionHandler() {
        return new StompSessionHandlerAdapter() { };
    }

    private UserEntity persistUser(String username) {
        return userRepository.save(UserEntity.builder()
                .username(username + "-" + System.nanoTime())
                .passwordHash("hash-not-used-in-IT")
                .build());
    }

    /**
     * SimpUserRegistry registers the principal asynchronously after CONNECTED;
     * a short bounded poll avoids both flake and adding the Awaitility dep.
     */
    private void awaitPrincipalRegistered(String userId) throws InterruptedException {
        long deadlineMs = System.currentTimeMillis() + 3_000L;
        while (System.currentTimeMillis() < deadlineMs) {
            if (simpUserRegistry.getUser(userId) != null) {
                return;
            }
            Thread.sleep(50L);
        }
        fail("SimpUserRegistry never registered user " + userId
                + " — el interceptor no pobló el Principal del CONNECT");
    }
}
