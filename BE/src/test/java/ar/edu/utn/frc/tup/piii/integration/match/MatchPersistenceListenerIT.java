package ar.edu.utn.frc.tup.piii.integration.match;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventType;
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
import ar.edu.utn.frc.tup.piii.entities.match.MatchLogEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.match.MatchStateRegistry;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchLogRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchSnapshotRepository;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * #221 — the {@code MatchPersistenceListener} wired into the engine's real
 * Observer. With a live {@code GameState} bound, publishing events through the
 * actual {@link MatchEventPublisher} must snapshot the state and append the
 * append-only log against a real PostgreSQL, exactly as a played action would.
 *
 * <ul>
 *   <li>Three engine events → one current (reconstructable) snapshot + three log
 *       entries with {@code seq} 1/2/3.</li>
 *   <li>A simulated restart (registry evicted) still reads the last snapshot
 *       faithfully through {@code getMatchState}.</li>
 *   <li>The log order follows real temporal order (by {@code seq}), not PK id.</li>
 * </ul>
 */
class MatchPersistenceListenerIT extends AbstractIntegrationTest {

    @Autowired private MatchEventPublisher publisher;
    @Autowired private MatchStateService matchStateService;
    @Autowired private MatchStateRegistry registry;
    @Autowired private MatchSnapshotRepository snapshotRepository;
    @Autowired private MatchLogRepository logRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private DeckRepository deckRepository;
    @Autowired private CardRepository cardRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private MatchPlayerRepository matchPlayerRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Long matchId;
    private UserEntity playerOne;
    private UserEntity playerTwo;

    @BeforeEach
    void setupMatch() {
        jdbcTemplate.update("DELETE FROM match_log");
        jdbcTemplate.update("DELETE FROM match_snapshots");
        jdbcTemplate.update("DELETE FROM match_players");
        jdbcTemplate.update("DELETE FROM matches");
        jdbcTemplate.update("DELETE FROM deck_cards");
        jdbcTemplate.update("DELETE FROM decks");
        jdbcTemplate.update("DELETE FROM cards");
        jdbcTemplate.update("DELETE FROM users");

        playerOne = persistUser("ash");
        playerTwo = persistUser("gary");
        persistCards("xy1-it-a", "xy1-it-b", "xy1-it-c", "xy1-it-d", "xy1-it-e",
                "xy1-it-f", "xy1-it-g", "xy1-it-h", "xy1-it-i", "xy1-it-j", "xy1-it-k");

        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE).suddenDeathRounds(0).build());
        this.matchId = match.getId();
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(playerOne).deck(persistDeck(playerOne)).slot(PlayerSlot.ONE).build());
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(playerTwo).deck(persistDeck(playerTwo)).slot(PlayerSlot.TWO).build());

        // A live state is in memory (the engine mutated it); the listener reads it.
        registry.put(matchId, sampleState());
    }

    @AfterEach
    void clearState() {
        MatchContext.clear();
        registry.evict(matchId);
    }

    @Test
    @DisplayName("3 eventos del engine → snapshot reconstruible + 3 entries de log con seq 1/2/3")
    void threeEvents_persistCurrentSnapshotAndThreeLogEntries() {
        publishOnMatch(
                event(MatchEventType.TURN_STARTED),
                event(MatchEventType.ATTACK_RESOLVED),
                event(MatchEventType.PRIZE_TAKEN));

        List<MatchLogEntity> log = logRepository.findByMatchIdOrderBySeqAsc(matchId);
        assertThat(log).extracting(MatchLogEntity::getSeq).containsExactly(1L, 2L, 3L);
        assertThat(log).extracting(MatchLogEntity::getEventType)
                .containsExactly("TURN_STARTED", "ATTACK_RESOLVED", "PRIZE_TAKEN");

        // The latest snapshot is the current state: reconstruct it from disk.
        registry.evict(matchId);
        GameState rebuilt = matchStateService.reconstruct(matchId);
        assertThat(rebuilt.getTurnNumber()).isEqualTo(3);
        assertThat(rebuilt.getPlayers().get(Player.ONE).getActivePokemon().getCard().getId())
                .isEqualTo("xy1-it-a");
        assertThat(snapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(matchId))
                .isPresent();
    }

    @Test
    @DisplayName("Restart simulado: GET state devuelve el último snapshot fielmente")
    void survivesRestart_returnsLastSnapshotFaithfully() {
        publishOnMatch(event(MatchEventType.TURN_STARTED));

        // The server "restarts": the in-memory copy is gone, only the DB remains.
        registry.evict(matchId);

        MatchStateDto dto = matchStateService.getMatchState(matchId, playerOne.getId());
        assertThat(dto.getState()).isEqualTo("ACTIVE");
        assertThat(dto.getYou().getActive().getCard().getId()).isEqualTo("xy1-it-a");
        assertThat(dto.getYou().getDeckCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("El orden del log refleja el orden temporal real (por seq, no por PK)")
    void logOrder_isChronological() {
        publishOnMatch(
                event(MatchEventType.TURN_STARTED),
                event(MatchEventType.CONDITION_APPLIED),
                event(MatchEventType.KNOCKOUT));

        List<LogEntryDto> log = matchStateService.getLog(matchId, playerOne.getId(), null);
        assertThat(log).extracting(LogEntryDto::getEventType)
                .containsExactly("TURN_STARTED", "CONDITION_APPLIED", "KNOCKOUT");
        assertThat(log).extracting(LogEntryDto::getSeq).containsExactly(1L, 2L, 3L);
        assertThat(log.get(0).getCreatedAt()).isNotNull();
    }

    // ---- helpers -----------------------------------------------------------

    /** Publishes events with the match bound to the thread, as the action flow does. */
    private void publishOnMatch(MatchEvent... events) {
        MatchContext.set(matchId);
        try {
            for (MatchEvent event : events) {
                publisher.publish(event);
            }
        } finally {
            MatchContext.clear();
        }
    }

    private static MatchEvent event(MatchEventType type) {
        return () -> type;
    }

    // ---- fixtures ----------------------------------------------------------

    private GameState sampleState() {
        PlayerState one = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-it-a")).damageCounters(4).build())
                .hand(new ArrayList<>(List.of(card("xy1-it-b"), card("xy1-it-c"))))
                .deckPile(new ArrayDeque<>(List.of(card("xy1-it-d"), card("xy1-it-e"), card("xy1-it-f"))))
                .prizeCards(new ArrayList<>(List.of(card("xy1-it-g"))))
                .build();
        PlayerState two = PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-it-h")).build())
                .hand(new ArrayList<>(List.of(card("xy1-it-i"), card("xy1-it-j"))))
                .deckPile(new ArrayDeque<>(List.of(card("xy1-it-k"))))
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

    private UserEntity persistUser(String username) {
        return userRepository.save(UserEntity.builder()
                .username(username).passwordHash("hash").build());
    }

    private DeckEntity persistDeck(UserEntity owner) {
        return deckRepository.save(DeckEntity.builder()
                .user(owner).name("Deck of " + owner.getUsername()).build());
    }

    private void persistCards(String... ids) {
        for (String id : ids) {
            cardRepository.save(CardEntity.builder()
                    .id(id).name("Card " + id).type(CardType.POKEMON_BASICO).setCode("xy1").build());
        }
    }
}
