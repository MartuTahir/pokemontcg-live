package ar.edu.utn.frc.tup.piii.integration.ws;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.auth.JwtService;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ActionRejectedMessage;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchEventMessage;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchLogEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import ar.edu.utn.frc.tup.piii.integration.match.MatchITSupport;
import ar.edu.utn.frc.tup.piii.match.MatchStateRegistry;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchLogRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchSnapshotRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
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
 * #223 — end-to-end integration test of the Phase-5 WebSocket flow: two real
 * STOMP clients connect with distinct JWTs, P1 plays a real action through the
 * engine and P2 observes its effects on the live board. It exercises the whole
 * costura that the unit/slice tests only cover in isolation — handshake,
 * dispatch, broadcast, perspective filtering, latency, persistence and the
 * rejection/security/reconnect paths — over a single Spring context with a real
 * Postgres (Testcontainers) and the real simple broker (no mocks).
 *
 * <p>The driving action is an {@code Attack}, not an {@code EndTurn}: only an
 * attack publishes a {@code MatchEvent} (AttackResolvedEvent), which is what
 * fans out to {@code /topic/match/{id}/events} and triggers snapshot + log
 * persistence. {@code EndTurn} is broadcast-only and would leave those arms
 * untested. The board is injected directly into {@link MatchStateRegistry}
 * (turn 2, phase ATTACK, P1 to act with energy attached and the attack on its
 * active) because the real setup/mulligan flow is out of this slice's scope —
 * the same approach the engine integration test uses.</p>
 *
 * <p>{@code RANDOM_PORT} is required: STOMP needs a real servlet container, the
 * same stack {@link MatchActionFlowIT} and {@link MatchStateResubscribeIT} run
 * on. The singleton Testcontainer is shared across the suite, so each test
 * resets the FK chain via {@link MatchITSupport#resetAll()} and evicts the
 * in-memory state in {@code @AfterEach}.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MatchWsFullFlowIT extends AbstractIntegrationTest {

    /** Name of the attack on P1's active; the WS mapper resolves it by name. */
    private static final String FIRE_SPIN = "Fire Spin";

    /** Fire Spin base damage; ×2 weakness on the Water defender = 80 HP = 8 counters. */
    private static final int FIRE_SPIN_BASE_DAMAGE = 40;

    /** Damage counters left on P2's active after Fire Spin (40 × 2 weakness = 80 HP). */
    private static final int EXPECTED_DAMAGE_COUNTERS = 8;

    /** P1's hand size; P2 must see this as {@code opponent.handCount}, never the cards. */
    private static final int P1_HAND_SIZE = 3;

    /** RNF-05 latency budget: P2 must receive the broadcast in under 200ms. */
    private static final long LATENCY_BUDGET_MS = 200;

    /** Card ids in P1's hand; none may ever appear in the state P2 receives. */
    private static final List<String> P1_HAND_CARD_IDS = List.of("xy1-h1", "xy1-h2", "xy1-h3");

    @LocalServerPort
    private int port;

    @Autowired private JwtService jwtService;
    @Autowired private MatchITSupport support;
    @Autowired private MatchRepository matchRepository;
    @Autowired private MatchPlayerRepository matchPlayerRepository;
    @Autowired private MatchStateRegistry stateRegistry;
    @Autowired private MatchSnapshotRepository matchSnapshotRepository;
    @Autowired private MatchLogRepository matchLogRepository;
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
    @DisplayName("Handshake de 2 clientes + P1 ataca → P2 recibe el estado reflejando el daño")
    void fullFlow_twoClientsConnect_p1Attacks_p2ReceivesUpdatedState() throws Exception {
        UserEntity p1 = support.registerUser("ws-flow-p1");
        UserEntity p2 = support.registerUser("ws-flow-p2");
        Long matchId = persistActiveAttackReadyMatch(p1, p2);

        StompSession p1Session = connectAs(p1);
        StompSession p2Session = connectAs(p2);
        assertThat(p1Session.isConnected()).as("P1 completa el handshake STOMP").isTrue();
        assertThat(p2Session.isConnected()).as("P2 completa el handshake STOMP").isTrue();

        LinkedBlockingQueue<MatchStateDto> p2States = subscribeToState(p2Session, matchId);
        // The resubscribe listener replays the current board on subscribe; drain it
        // so the next poll is unambiguously the post-action broadcast.
        MatchStateDto replay = p2States.poll(5, TimeUnit.SECONDS);
        assertThat(replay).as("al suscribirse, P2 recibe el estado actual").isNotNull();
        assertThat(replay.getYou().getActive().getDamageCounters())
                .as("antes del ataque, el activo de P2 está intacto")
                .isZero();

        LinkedBlockingQueue<ActionRejectedMessage> p1Errors = subscribeToErrors(p1Session);
        sendAttack(p1Session, matchId);

        MatchStateDto afterAttack = p2States.poll(5, TimeUnit.SECONDS);
        assertThat(afterAttack).as("tras la acción de P1, P2 recibe el broadcast").isNotNull();
        assertThat(afterAttack.getMatchId()).isEqualTo(matchId);
        assertThat(afterAttack.getYou().getActive().getDamageCounters())
                .as("Fire Spin 40 × 2 debilidad = 80 HP = 8 contadores sobre el activo de P2")
                .isEqualTo(EXPECTED_DAMAGE_COUNTERS);
        assertThat(p1Errors.poll(1, TimeUnit.SECONDS))
                .as("una acción válida no dispara ACTION_REJECTED")
                .isNull();

        p1Session.disconnect();
        p2Session.disconnect();
    }

    @Test
    @DisplayName("El estado que recibe P2 oculta la mano de P1 pero expone handCount")
    void broadcast_hidesOpponentHandButKeepsCount() throws Exception {
        UserEntity p1 = support.registerUser("ws-filter-p1");
        UserEntity p2 = support.registerUser("ws-filter-p2");
        Long matchId = persistActiveAttackReadyMatch(p1, p2);

        StompSession p1Session = connectAs(p1);
        StompSession p2Session = connectAs(p2);

        LinkedBlockingQueue<String> rawStates = subscribeToRawState(p2Session, matchId);
        String json = rawStates.poll(5, TimeUnit.SECONDS);

        assertThat(json).as("P2 recibe el estado serializado").isNotNull();
        assertThat(json)
                .as("la vista del oponente expone sólo el conteo de cartas en mano")
                .contains("\"handCount\":" + P1_HAND_SIZE);
        assertThat(P1_HAND_CARD_IDS)
                .as("ninguna carta de la mano de P1 puede viajar en el estado de P2")
                .allSatisfy(cardId -> assertThat(json).doesNotContain(cardId));

        p1Session.disconnect();
        p2Session.disconnect();
    }

    @Test
    @DisplayName("Tras la acción de P1, el broadcast llega a P2 en menos de 200ms (RNF-05)")
    void broadcast_reachesOpponentUnderLatencyBudget() throws Exception {
        UserEntity p1 = support.registerUser("ws-lat-p1");
        UserEntity p2 = support.registerUser("ws-lat-p2");
        Long matchId = persistActiveAttackReadyMatch(p1, p2);

        StompSession p1Session = connectAs(p1);
        StompSession p2Session = connectAs(p2);

        LinkedBlockingQueue<MatchStateDto> p2States = subscribeToState(p2Session, matchId);
        // Drain the on-subscribe replay so the measured message is the broadcast.
        assertThat(p2States.poll(5, TimeUnit.SECONDS)).isNotNull();

        long startNanos = System.nanoTime();
        sendAttack(p1Session, matchId);
        MatchStateDto broadcast = p2States.poll(5, TimeUnit.SECONDS);
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

        assertThat(broadcast).as("P2 recibe el broadcast post-acción").isNotNull();
        assertThat(broadcast.getYou().getActive().getDamageCounters())
                .as("es el broadcast que refleja la acción, no el replay")
                .isEqualTo(EXPECTED_DAMAGE_COUNTERS);
        assertThat(elapsedMs)
                .as("RNF-05: el broadcast debe llegar a P2 en menos de %dms", LATENCY_BUDGET_MS)
                .isLessThan(LATENCY_BUDGET_MS);

        p1Session.disconnect();
        p2Session.disconnect();
    }

    @Test
    @DisplayName("P1 ataca → el evento ATTACK_RESOLVED se difunde a /topic/match/{id}/events")
    void attack_broadcastsResolvedEventToTopic() throws Exception {
        UserEntity p1 = support.registerUser("ws-evt-p1");
        UserEntity p2 = support.registerUser("ws-evt-p2");
        Long matchId = persistActiveAttackReadyMatch(p1, p2);

        StompSession p1Session = connectAs(p1);
        StompSession p2Session = connectAs(p2);

        LinkedBlockingQueue<MatchEventMessage> events = subscribeToEvents(p2Session, matchId);
        sendAttack(p1Session, matchId);

        MatchEventMessage event = events.poll(5, TimeUnit.SECONDS);
        assertThat(event).as("el log público del ataque viaja por el topic compartido").isNotNull();
        assertThat(event.type()).isEqualTo("ATTACK_RESOLVED");
        assertThat(event.player()).as("el atacante es P1 (slot ONE)").isEqualTo("ONE");
        assertThat(event.defenderDamage()).as("el evento reporta el daño infligido").isPositive();

        p1Session.disconnect();
        p2Session.disconnect();
    }

    @Test
    @DisplayName("Tras la acción, el snapshot y el log quedan persistidos (RF-05)")
    void attack_persistsSnapshotAndLog() throws Exception {
        UserEntity p1 = support.registerUser("ws-persist-p1");
        UserEntity p2 = support.registerUser("ws-persist-p2");
        Long matchId = persistActiveAttackReadyMatch(p1, p2);

        StompSession p1Session = connectAs(p1);
        StompSession p2Session = connectAs(p2);

        LinkedBlockingQueue<MatchStateDto> p2States = subscribeToState(p2Session, matchId);
        assertThat(p2States.poll(5, TimeUnit.SECONDS)).isNotNull(); // drain replay

        sendAttack(p1Session, matchId);
        // The state broadcast is emitted after play() fully returns, so the
        // persistence listener (which runs inside play()) is guaranteed done.
        assertThat(p2States.poll(5, TimeUnit.SECONDS)).as("broadcast post-acción").isNotNull();

        assertThat(matchSnapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(matchId))
                .as("la acción refresca el snapshot de la partida")
                .isPresent();
        List<MatchLogEntity> log = matchLogRepository.findByMatchIdOrderBySeqAsc(matchId);
        assertThat(log).as("la acción agrega una entrada al log append-only").isNotEmpty();
        assertThat(log).extracting(MatchLogEntity::getEventType)
                .as("el log contiene la entrada del ataque resuelto")
                .contains("ATTACK_RESOLVED");

        p1Session.disconnect();
        p2Session.disconnect();
    }

    @Test
    @DisplayName("P1 actúa fuera de turno → ACTION_REJECTED con reason y el estado no cambia")
    void illegalAction_isRejected_andStateUnchanged() throws Exception {
        UserEntity p1 = support.registerUser("ws-rej-p1");
        UserEntity p2 = support.registerUser("ws-rej-p2");
        // Es turno de P2: el ataque de P1 es ilegal y el RuleValidator lo rechaza.
        Long matchId = persistActiveAttackReadyMatch(p1, p2, Player.TWO);

        StompSession p1Session = connectAs(p1);
        StompSession p2Session = connectAs(p2);

        LinkedBlockingQueue<MatchStateDto> p2States = subscribeToState(p2Session, matchId);
        MatchStateDto replay = p2States.poll(5, TimeUnit.SECONDS);
        assertThat(replay).isNotNull();
        assertThat(replay.getYou().getActive().getDamageCounters()).isZero();

        LinkedBlockingQueue<ActionRejectedMessage> p1Errors = subscribeToErrors(p1Session);
        sendAttack(p1Session, matchId);

        ActionRejectedMessage rejection = p1Errors.poll(5, TimeUnit.SECONDS);
        assertThat(rejection).as("P1 recibe el rechazo en su cola privada").isNotNull();
        assertThat(rejection.errorCode()).isEqualTo(ErrorCode.RULE_VIOLATION);
        assertThat(rejection.reason())
                .as("el reason viene del RuleValidator, no de un stacktrace")
                .isNotBlank()
                .doesNotContain("Exception");
        assertThat(p2States.poll(1, TimeUnit.SECONDS))
                .as("una acción rechazada no difunde un estado nuevo")
                .isNull();

        p1Session.disconnect();
        p2Session.disconnect();
    }

    @Test
    @DisplayName("Un no-participante conectado no puede accionar la partida → NOT_PARTICIPANT")
    void nonParticipant_cannotAct() throws Exception {
        UserEntity p1 = support.registerUser("ws-sec-p1");
        UserEntity p2 = support.registerUser("ws-sec-p2");
        UserEntity outsider = support.registerUser("ws-sec-outsider");
        Long matchId = persistActiveAttackReadyMatch(p1, p2);

        // El outsider tiene un JWT válido y completa el handshake, pero no es jugador.
        StompSession p1Session = connectAs(p1);
        StompSession outsiderSession = connectAs(outsider);
        assertThat(outsiderSession.isConnected()).isTrue();

        LinkedBlockingQueue<MatchStateDto> p1States = subscribeToState(p1Session, matchId);
        assertThat(p1States.poll(5, TimeUnit.SECONDS)).isNotNull(); // drain replay
        LinkedBlockingQueue<ActionRejectedMessage> outsiderErrors = subscribeToErrors(outsiderSession);

        sendAttack(outsiderSession, matchId);

        ActionRejectedMessage rejection = outsiderErrors.poll(5, TimeUnit.SECONDS);
        assertThat(rejection).as("el outsider recibe el rechazo, no la acción aplicada").isNotNull();
        assertThat(rejection.errorCode()).isEqualTo(ErrorCode.NOT_PARTICIPANT);
        assertThat(rejection.reason()).isNotBlank();
        assertThat(p1States.poll(1, TimeUnit.SECONDS))
                .as("la acción de un extraño no muta ni difunde el estado")
                .isNull();

        p1Session.disconnect();
        outsiderSession.disconnect();
    }

    @Test
    @DisplayName("Handshake STOMP sin JWT → CONNECT rechazado")
    void handshakeWithoutJwt_isRejected() {
        StompHeaders noAuth = new StompHeaders(); // sin Authorization

        assertThatThrownBy(() -> stompClient
                .connectAsync("ws://localhost:" + port + "/ws/websocket",
                        new WebSocketHttpHeaders(), noAuth, new StompSessionHandlerAdapter() { })
                .get(5, TimeUnit.SECONDS))
                .as("sin Bearer el interceptor cierra la conexión")
                .isInstanceOfAny(ExecutionException.class, TimeoutException.class);
    }

    @Test
    @DisplayName("P1 cae tras atacar y reconecta → re-recibe el último estado con el turno ya pasado a P2 (#406)")
    void reconnect_resendsLastStateAfterAction() throws Exception {
        UserEntity p1 = support.registerUser("ws-rec-p1");
        UserEntity p2 = support.registerUser("ws-rec-p2");
        Long matchId = persistActiveAttackReadyMatch(p1, p2);

        StompSession p1Session = connectAs(p1);
        StompSession p2Session = connectAs(p2);
        LinkedBlockingQueue<MatchStateDto> p1States = subscribeToState(p1Session, matchId);
        assertThat(p1States.poll(5, TimeUnit.SECONDS)).isNotNull(); // replay before acting

        sendAttack(p1Session, matchId);
        MatchStateDto afterAttack = p1States.poll(5, TimeUnit.SECONDS);
        assertThat(afterAttack).isNotNull();
        assertThat(afterAttack.getOpponent().getActive().getDamageCounters())
                .isEqualTo(EXPECTED_DAMAGE_COUNTERS);

        // P1 pierde la conexión y vuelve con una sesión nueva.
        p1Session.disconnect();
        StompSession p1Reconnected = connectAs(p1);
        LinkedBlockingQueue<MatchStateDto> resumed = subscribeToState(p1Reconnected, matchId);

        MatchStateDto resent = resumed.poll(5, TimeUnit.SECONDS);
        assertThat(resent).as("al reconectar, P1 re-recibe el estado al instante").isNotNull();
        assertThat(resent.getOpponent().getActive().getDamageCounters())
                .as("el estado reenviado conserva el daño de la acción de P1")
                .isEqualTo(EXPECTED_DAMAGE_COUNTERS);
        // Post-#406: atacar cierra el turno automáticamente, así que tras la
        // reconexión el estado refleja que el turno ya pasó a P2.
        assertThat(resent.getCurrentTurn().getPlayer())
                .as("#406: tras un ataque válido el turno pasa al rival, también tras reconexión")
                .isEqualTo(2);
        assertThat(resent.getCurrentTurn().getTurnNumber())
                .as("#406: el contador de turno avanzó del 2 (P1) al 3 (P2)")
                .isEqualTo(3);

        p1Reconnected.disconnect();
        p2Session.disconnect();
    }

    // ---- transport helpers -------------------------------------------------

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

    /**
     * Captures the state frame as a {@link JsonNode} (via the Jackson converter)
     * and exposes its raw JSON text, so a leak — a hidden card slipping into the
     * wire payload — is visible even though the typed DTO has no field for it.
     */
    private LinkedBlockingQueue<String> subscribeToRawState(StompSession session, Long matchId) {
        LinkedBlockingQueue<String> queue = new LinkedBlockingQueue<>();
        session.subscribe("/user/queue/match/" + matchId + "/state", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders h) {
                return JsonNode.class;
            }

            @Override
            public void handleFrame(StompHeaders h, Object payload) {
                queue.offer(payload.toString());
            }
        });
        return queue;
    }

    private LinkedBlockingQueue<MatchEventMessage> subscribeToEvents(StompSession session, Long matchId) {
        LinkedBlockingQueue<MatchEventMessage> queue = new LinkedBlockingQueue<>();
        session.subscribe("/topic/match/" + matchId + "/events", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders h) {
                return MatchEventMessage.class;
            }

            @Override
            public void handleFrame(StompHeaders h, Object payload) {
                queue.offer((MatchEventMessage) payload);
            }
        });
        return queue;
    }

    private void sendAttack(StompSession session, Long matchId) {
        session.send("/app/match/" + matchId + "/action",
                Map.of("type", "ATTACK", "attackName", FIRE_SPIN, "selectedTargets", List.of()));
    }

    // ---- fixtures ----------------------------------------------------------

    /**
     * Persists an ACTIVE match for the two users and injects an attack-ready
     * board: turn 2, phase ATTACK, P1 to act with a Fire attacker (energy
     * attached, attack on its card) facing a Water defender weak to Fire but
     * with enough HP to survive — so the attack lands exactly one
     * {@code AttackResolvedEvent} without a knockout muddying the assertions.
     */
    private Long persistActiveAttackReadyMatch(UserEntity p1, UserEntity p2) {
        return persistActiveAttackReadyMatch(p1, p2, Player.ONE);
    }

    private Long persistActiveAttackReadyMatch(UserEntity p1, UserEntity p2, Player currentPlayer) {
        DeckEntity p1Deck = support.persistValidDeck(p1, "ws-flow-p1-deck");
        DeckEntity p2Deck = support.persistValidDeck(p2, "ws-flow-p2-deck");
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(0)
                .build());
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(p1).deck(p1Deck).slot(PlayerSlot.ONE).build());
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(p2).deck(p2Deck).slot(PlayerSlot.TWO).build());
        Long matchId = match.getId();
        this.activeMatchId = matchId;
        stateRegistry.put(matchId, attackReadyState(currentPlayer));
        return matchId;
    }

    private GameState attackReadyState(Player currentPlayer) {
        PlayerState p1State = PlayerState.builder()
                .activePokemon(fireAttacker())
                .bench(new ArrayList<>())
                .prizeCards(prizes("p1", 3))
                .hand(new ArrayList<>(P1_HAND_CARD_IDS.stream().map(MatchWsFullFlowIT::plainCard).toList()))
                .discardPile(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .build();
        PlayerState p2State = PlayerState.builder()
                .activePokemon(waterDefender())
                .bench(new ArrayList<>(List.of(waterBench())))
                .prizeCards(prizes("p2", 3))
                .hand(new ArrayList<>())
                .discardPile(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .build();

        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, p1State);
        players.put(Player.TWO, p2State);

        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPlayer(currentPlayer)
                .startingPlayer(Player.ONE)
                .turnNumber(2)
                .currentPhase(TurnPhase.ATTACK)
                .players(players)
                .build();
    }

    /** P1's active: Fire Pokémon carrying the Fire Spin attack and one Fire Energy. */
    private static CardInPlay fireAttacker() {
        Card fire = Card.builder()
                .id("xy1-fire-1")
                .name("Charizard")
                .type(CardType.POKEMON_BASICO)
                .elementType(ElementType.FIRE)
                .hp(120)
                .weaknessType(ElementType.WATER)
                .retreatCost(2)
                .attacks(List.of(Attack.builder()
                        .name(FIRE_SPIN)
                        .baseDamage(FIRE_SPIN_BASE_DAMAGE)
                        .energyCost(List.of(ElementType.FIRE))
                        .build()))
                .build();
        Card fireEnergy = Card.builder()
                .id("xy1-fe-1")
                .name("Fire Energy")
                .type(CardType.ENERGIA_BASICA)
                .elementType(ElementType.FIRE)
                .build();
        return CardInPlay.builder()
                .card(fire)
                .attachedEnergies(new ArrayList<>(List.of(fireEnergy)))
                .conditions(new ArrayList<>())
                .build();
    }

    /** P2's active: Water Pokémon weak to Fire but with 200 HP — survives the hit. */
    private static CardInPlay waterDefender() {
        Card water = Card.builder()
                .id("xy1-water-1")
                .name("Blastoise")
                .type(CardType.POKEMON_BASICO)
                .elementType(ElementType.WATER)
                .hp(200)
                .weaknessType(ElementType.FIRE)
                .retreatCost(2)
                .attacks(List.of())
                .build();
        return CardInPlay.builder()
                .card(water)
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
    }

    private static CardInPlay waterBench() {
        Card water = Card.builder()
                .id("xy1-water-bench")
                .name("Squirtle")
                .type(CardType.POKEMON_BASICO)
                .elementType(ElementType.WATER)
                .hp(60)
                .weaknessType(ElementType.FIRE)
                .retreatCost(1)
                .attacks(List.of())
                .build();
        return CardInPlay.builder()
                .card(water)
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
    }

    private static Card plainCard(String id) {
        return Card.builder().id(id).name("Card " + id).type(CardType.POKEMON_BASICO).build();
    }

    private static List<Card> prizes(String prefix, int count) {
        List<Card> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            result.add(Card.builder().id(prefix + "-prize-" + i).name("Prize " + i).build());
        }
        return result;
    }
}
