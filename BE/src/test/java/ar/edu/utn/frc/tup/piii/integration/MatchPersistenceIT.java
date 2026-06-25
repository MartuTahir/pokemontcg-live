package ar.edu.utn.frc.tup.piii.integration;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.dtos.matches.CardDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.SurrenderResponseDto;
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
import ar.edu.utn.frc.tup.piii.entities.match.MatchEndReason;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.match.MatchStateRegistry;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * End-to-end persistence test for #126 against a real PostgreSQL + Flyway schema.
 * Exercises the phase DoD: a match survives a server restart by reconstructing
 * its last snapshot, the log is append-only, the state read hides the opponent's
 * hand, and surrender finishes the match for the opponent.
 */
class MatchPersistenceIT extends AbstractIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private DeckRepository deckRepository;
    @Autowired private CardRepository cardRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private MatchPlayerRepository matchPlayerRepository;
    @Autowired private MatchStateService matchStateService;
    @Autowired private MatchStateRegistry registry;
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
        registry.evict(matchId);
    }

    @Test
    @DisplayName("Server restart: state is reconstructed identically from the last snapshot")
    void survivesRestartByReconstructingFromSnapshot() {
        matchStateService.persistSnapshot(matchId, sampleState());

        // The server "restarts": the in-memory copy is gone.
        registry.evict(matchId);

        MatchStateDto dto = matchStateService.getMatchState(matchId, playerOne.getId());
        assertThat(dto.getState()).isEqualTo("ACTIVE");
        assertThat(dto.getYou().getActive().getCard().getId()).isEqualTo("xy1-it-a");
        assertThat(dto.getYou().getHand()).extracting(CardDto::getId)
                .containsExactly("xy1-it-b", "xy1-it-c");
        assertThat(dto.getYou().getDeckCount()).isEqualTo(3);

        // Hidden deck order is preserved exactly through the DB round-trip.
        registry.evict(matchId);
        GameState rebuilt = matchStateService.reconstruct(matchId);
        assertThat(rebuilt.getTurnNumber()).isEqualTo(3);
        assertThat(rebuilt.getPlayers().get(Player.ONE).getDeckPile()).extracting(Card::getId)
                .containsExactly("xy1-it-d", "xy1-it-e", "xy1-it-f");
        assertThat(rebuilt.getPlayers().get(Player.ONE).getActivePokemon().getDamageCounters())
                .isEqualTo(4);
    }

    @Test
    @DisplayName("State read hides the opponent's hand content, exposing only its count")
    void getMatchStateHidesOpponentHand() {
        matchStateService.persistSnapshot(matchId, sampleState());
        registry.evict(matchId);

        MatchStateDto fromPlayerOne = matchStateService.getMatchState(matchId, playerOne.getId());
        assertThat(fromPlayerOne.getYou().getHand()).hasSize(2);
        assertThat(fromPlayerOne.getOpponent().getHandCount()).isEqualTo(2);

        MatchStateDto fromPlayerTwo = matchStateService.getMatchState(matchId, playerTwo.getId());
        assertThat(fromPlayerTwo.getYou().getHand()).extracting(CardDto::getId)
                .containsExactly("xy1-it-i", "xy1-it-j");
    }

    @Test
    @DisplayName("Log is append-only and returned in chronological order")
    void logIsAppendOnlyAndChronological() {
        matchStateService.appendLog(matchId, 1, "TURN_STARTED", "{\"player\":1}");
        matchStateService.appendLog(matchId, 1, "DRAW", "{\"player\":1}");

        List<LogEntryDto> log = matchStateService.getLog(matchId, playerOne.getId(), null);

        assertThat(log).extracting(LogEntryDto::getEventType).containsExactly("TURN_STARTED", "DRAW");
        assertThat(log).extracting(LogEntryDto::getSeq).containsExactly(1L, 2L);
        assertThat(log.get(0).getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Surrender finishes the match with the opponent as winner")
    void surrenderFinishesMatchForOpponent() {
        matchStateService.persistSnapshot(matchId, sampleState());

        SurrenderResponseDto response = matchStateService.surrender(matchId, playerOne.getId());
        assertThat(response.getWinner()).isEqualTo(2);
        assertThat(response.getEndReason()).isEqualTo("SURRENDER");

        MatchEntity reloaded = matchRepository.findById(matchId).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(MatchStatus.FINISHED);
        assertThat(reloaded.getWinner().getId()).isEqualTo(playerTwo.getId());
        assertThat(reloaded.getEndReason()).isEqualTo(MatchEndReason.SURRENDER);
        assertThat(reloaded.getFinishedAt()).isNotNull();

        MatchStateDto dto = matchStateService.getMatchState(matchId, playerOne.getId());
        assertThat(dto.getState()).isEqualTo("FINISHED");
        assertThat(dto.getWinner()).isEqualTo(2);
        assertThat(matchStateService.getLog(matchId, playerOne.getId(), null))
                .extracting(LogEntryDto::getEventType).contains("SURRENDER");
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
