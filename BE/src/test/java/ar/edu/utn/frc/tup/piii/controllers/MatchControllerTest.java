package ar.edu.utn.frc.tup.piii.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frc.tup.piii.auth.CurrentUserProvider;
import ar.edu.utn.frc.tup.piii.auth.UnauthorizedException;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckRule;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckRuleViolation;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchCreatedResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpenMatchResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpponentViewDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.PlayerViewDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.SurrenderResponseDto;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.services.MatchChatService;
import ar.edu.utn.frc.tup.piii.services.MatchService;
import ar.edu.utn.frc.tup.piii.services.MatchStateNotifier;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.dtos.matches.CardDto;
import ar.edu.utn.frc.tup.piii.services.exceptions.CannotJoinOwnMatchException;
import ar.edu.utn.frc.tup.piii.services.exceptions.CardNotInHandException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidTrainerCardIdException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchFullException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotInProgressException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Slice tests for {@link MatchController}. The service is mocked; the
 * {@link CurrentUserProvider} is stubbed to a fixed user so auth detail does not
 * leak into the assertions. {@link DeckMapper} + a real {@link ModelMapper} are
 * imported because the 422 handler maps deck violations through it.
 */
@WebMvcTest(MatchController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({MatchControllerTest.StubAuthConfig.class, DeckMapper.class,
        ar.edu.utn.frc.tup.piii.configs.GlobalExceptionHandler.class})
class MatchControllerTest {

    private static final Long USER_ID = 42L;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MatchService matchService;

    @MockBean
    private MatchStateService matchStateService;

    @MockBean
    private MatchChatService matchChatService;

    @MockBean
    private MatchStateNotifier stateNotifier;

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void resetAuthStub() {
        ((StubCurrentUserProvider) currentUserProvider).reset();
    }

    @Test
    void createMatch_returns201_withMatchId_andUsesCurrentUser() throws Exception {
        when(matchService.createMatch(eq(7L), any(UserEntity.class)))
                .thenReturn(MatchCreatedResponseDto.builder().matchId(100L).build());

        mockMvc.perform(post("/api/v1/matches")
                        .contentType("application/json")
                        .content("{\"deckId\": 7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matchId").value(100));

        verify(matchService).createMatch(eq(7L), any(UserEntity.class));
    }

    @Test
    void createMatch_missingDeckId_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/matches")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void createMatch_foreignOrMissingDeck_returns404() throws Exception {
        when(matchService.createMatch(eq(9L), any(UserEntity.class)))
                .thenThrow(new DeckNotFoundException("Mazo 9 no encontrado para este usuario."));

        mockMvc.perform(post("/api/v1/matches")
                        .contentType("application/json")
                        .content("{\"deckId\": 9}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Mazo 9 no encontrado para este usuario."));
    }

    @Test
    void createMatch_invalidDeck_returns422WithViolations() throws Exception {
        DeckRuleViolation v = new DeckRuleViolation(DeckRule.SIZE_60,
                "El mazo debe tener exactamente 60 cartas (tiene 1).");
        when(matchService.createMatch(eq(7L), any(UserEntity.class)))
                .thenThrow(new DeckInvalidException(List.of(v)));

        mockMvc.perform(post("/api/v1/matches")
                        .contentType("application/json")
                        .content("{\"deckId\": 7}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.violations[0].rule").value("SIZE_60"))
                .andExpect(jsonPath("$.violations[0].message").value(v.message()));
    }

    @Test
    void listOpenMatches_returns200Array() throws Exception {
        when(matchService.listOpenMatches(USER_ID)).thenReturn(List.of(
                OpenMatchResponseDto.builder()
                        .matchId(2L).creatorUsername("juan").deckId(8L).deckName("Agua").build()));

        mockMvc.perform(get("/api/v1/matches/open"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matchId").value(2))
                .andExpect(jsonPath("$[0].creatorUsername").value("juan"));

        verify(matchService).listOpenMatches(USER_ID);
    }

    @Test
    void unauthenticated_returns401_viaCurrentUserProvider() throws Exception {
        ((StubCurrentUserProvider) currentUserProvider).simulateUnauthenticated();

        mockMvc.perform(get("/api/v1/matches/open"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    // -----------------------------------------------------------------
    // POST /{id}/join (#125)
    // -----------------------------------------------------------------

    @Test
    void joinMatch_returns200_withMatchId_andUsesCurrentUser() throws Exception {
        when(matchService.joinMatch(eq(5L), eq(7L), any(UserEntity.class)))
                .thenReturn(JoinMatchResponseDto.builder().matchId(5L).build());

        mockMvc.perform(post("/api/v1/matches/5/join")
                        .contentType("application/json")
                        .content("{\"deckId\": 7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchId").value(5));

        verify(matchService).joinMatch(eq(5L), eq(7L), any(UserEntity.class));
    }

    @Test
    void joinMatch_missingDeckId_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/matches/5/join")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void joinMatch_matchNotFound_returns404() throws Exception {
        when(matchService.joinMatch(eq(404L), eq(7L), any(UserEntity.class)))
                .thenThrow(new MatchNotFoundException("Partida 404 no encontrada."));

        mockMvc.perform(post("/api/v1/matches/404/join")
                        .contentType("application/json")
                        .content("{\"deckId\": 7}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Partida 404 no encontrada."));
    }

    @Test
    void joinMatch_full_returns409() throws Exception {
        when(matchService.joinMatch(eq(5L), eq(7L), any(UserEntity.class)))
                .thenThrow(new MatchFullException("La partida 5 ya no acepta jugadores."));

        mockMvc.perform(post("/api/v1/matches/5/join")
                        .contentType("application/json")
                        .content("{\"deckId\": 7}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("La partida 5 ya no acepta jugadores."));
    }

    @Test
    void joinMatch_ownMatch_returns409() throws Exception {
        when(matchService.joinMatch(eq(5L), eq(7L), any(UserEntity.class)))
                .thenThrow(new CannotJoinOwnMatchException("No podés unirte a tu propia partida."));

        mockMvc.perform(post("/api/v1/matches/5/join")
                        .contentType("application/json")
                        .content("{\"deckId\": 7}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void joinMatch_concurrentRaceLosesOptimisticLock_returns409() throws Exception {
        when(matchService.joinMatch(eq(5L), eq(7L), any(UserEntity.class)))
                .thenThrow(new OptimisticLockingFailureException("version mismatch"));

        mockMvc.perform(post("/api/v1/matches/5/join")
                        .contentType("application/json")
                        .content("{\"deckId\": 7}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void joinMatch_invalidDeck_returns422WithViolations() throws Exception {
        DeckRuleViolation v = new DeckRuleViolation(DeckRule.SIZE_60,
                "El mazo debe tener exactamente 60 cartas (tiene 1).");
        when(matchService.joinMatch(eq(5L), eq(7L), any(UserEntity.class)))
                .thenThrow(new DeckInvalidException(List.of(v)));

        mockMvc.perform(post("/api/v1/matches/5/join")
                        .contentType("application/json")
                        .content("{\"deckId\": 7}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.violations[0].rule").value("SIZE_60"));
    }

    // -----------------------------------------------------------------
    // GET /{id}, GET /{id}/log, POST /{id}/surrender (#126)
    // -----------------------------------------------------------------

    @Test
    void getMatchState_returns200_filteredToCurrentUser() throws Exception {
        when(matchStateService.getMatchState(5L, USER_ID)).thenReturn(MatchStateDto.builder()
                .matchId(5L)
                .state("ACTIVE")
                .you(PlayerViewDto.builder().deckCount(50).build())
                .opponent(OpponentViewDto.builder().handCount(7).build())
                .build());

        mockMvc.perform(get("/api/v1/matches/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchId").value(5))
                .andExpect(jsonPath("$.state").value("ACTIVE"))
                .andExpect(jsonPath("$.opponent.handCount").value(7))
                // The opponent's hand content is structurally absent from the payload.
                .andExpect(jsonPath("$.opponent.hand").doesNotExist());

        verify(matchStateService).getMatchState(5L, USER_ID);
    }

    @Test
    void getMatchState_matchNotFound_returns404() throws Exception {
        when(matchStateService.getMatchState(404L, USER_ID))
                .thenThrow(new MatchNotFoundException("Partida 404 no encontrada."));

        mockMvc.perform(get("/api/v1/matches/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getMatchLog_returns200Array_passingFromTurn() throws Exception {
        when(matchStateService.getLog(5L, USER_ID, 2)).thenReturn(List.of(
                LogEntryDto.builder().seq(3L).turnNumber(2).eventType("ATTACK").build()));

        mockMvc.perform(get("/api/v1/matches/5/log").param("fromTurn", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].seq").value(3))
                .andExpect(jsonPath("$[0].eventType").value("ATTACK"));

        verify(matchStateService).getLog(5L, USER_ID, 2);
    }

    @Test
    void getMatchLog_withoutFromTurn_passesNull() throws Exception {
        when(matchStateService.getLog(5L, USER_ID, null)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/matches/5/log"))
                .andExpect(status().isOk());

        verify(matchStateService).getLog(5L, USER_ID, null);
    }

    @Test
    void getMatchChat_returns200Array() throws Exception {
        when(matchChatService.getHistory(5L, USER_ID)).thenReturn(List.of(
                new MatchChatMessageDto(1L, 5L, USER_ID, "Ash", "Hola", java.time.Instant.parse("2026-06-25T15:00:00Z"))));

        mockMvc.perform(get("/api/v1/matches/5/chat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].seq").value(1))
                .andExpect(jsonPath("$[0].senderUsername").value("Ash"))
                .andExpect(jsonPath("$[0].text").value("Hola"));

        verify(matchChatService).getHistory(5L, USER_ID);
    }

    @Test
    void surrender_returns200_withWinner_andUsesCurrentUser() throws Exception {
        when(matchStateService.surrender(5L, USER_ID)).thenReturn(SurrenderResponseDto.builder()
                .matchId(5L).state("FINISHED").winner(2).endReason("SURRENDER").build());

        mockMvc.perform(post("/api/v1/matches/5/surrender"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("FINISHED"))
                .andExpect(jsonPath("$.winner").value(2))
                .andExpect(jsonPath("$.endReason").value("SURRENDER"));

        verify(matchStateService).surrender(5L, USER_ID);
        verify(stateNotifier).broadcastState(5L);
    }

    @Test
    void surrender_alreadyFinished_returns409() throws Exception {
        when(matchStateService.surrender(5L, USER_ID))
                .thenThrow(new MatchNotInProgressException("La partida 5 ya terminó."));

        mockMvc.perform(post("/api/v1/matches/5/surrender"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // ---- GET /{id}/deck/eligible ----------------------------------------

    @Test
    void getEligibleDeckCards_greatBall_returns200WithList() throws Exception {
        CardDto pikachu = CardDto.builder().id("xy1-5").name("Pikachu").type("POKEMON_BASICO").build();
        when(matchStateService.getEligibleDeckCards(1L, USER_ID, "xy1-118"))
                .thenReturn(List.of(pikachu));

        mockMvc.perform(get("/api/v1/matches/1/deck/eligible")
                        .param("trainerCardId", "xy1-118"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("xy1-5"))
                .andExpect(jsonPath("$[0].name").value("Pikachu"));
    }

    @Test
    void getEligibleDeckCards_noEligible_returns200EmptyList() throws Exception {
        when(matchStateService.getEligibleDeckCards(1L, USER_ID, "xy1-123"))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/matches/1/deck/eligible")
                        .param("trainerCardId", "xy1-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void getEligibleDeckCards_invalidTrainerCard_returns400() throws Exception {
        when(matchStateService.getEligibleDeckCards(1L, USER_ID, "xy1-122"))
                .thenThrow(new InvalidTrainerCardIdException("La carta 'xy1-122' no es de modo deck."));

        mockMvc.perform(get("/api/v1/matches/1/deck/eligible")
                        .param("trainerCardId", "xy1-122"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getEligibleDeckCards_cardNotInHand_returns403() throws Exception {
        when(matchStateService.getEligibleDeckCards(1L, USER_ID, "xy1-118"))
                .thenThrow(new CardNotInHandException("La carta 'xy1-118' no está en tu mano."));

        mockMvc.perform(get("/api/v1/matches/1/deck/eligible")
                        .param("trainerCardId", "xy1-118"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getEligibleDeckCards_matchNotFound_returns404() throws Exception {
        when(matchStateService.getEligibleDeckCards(99L, USER_ID, "xy1-118"))
                .thenThrow(new MatchNotFoundException("Partida 99 no encontrada."));

        mockMvc.perform(get("/api/v1/matches/99/deck/eligible")
                        .param("trainerCardId", "xy1-118"))
                .andExpect(status().isNotFound());
    }

    // -----------------------------------------------------------------
    // Test configuration: stub auth + concrete ModelMapper for DeckMapper
    // -----------------------------------------------------------------

    @TestConfiguration
    static class StubAuthConfig {

        @Bean
        CurrentUserProvider currentUserProvider() {
            return new StubCurrentUserProvider();
        }

        @Bean
        ModelMapper modelMapper() {
            return new ModelMapper();
        }
    }

    /** Stub provider configurable per test (default: returns USER_ID). */
    static class StubCurrentUserProvider implements CurrentUserProvider {
        private boolean unauthenticated;

        void simulateUnauthenticated() {
            this.unauthenticated = true;
        }

        void reset() {
            this.unauthenticated = false;
        }

        @Override
        public Long currentUserId() {
            if (unauthenticated) {
                throw new UnauthorizedException("No hay un usuario autenticado en la petición.");
            }
            return USER_ID;
        }

        @Override
        public UserEntity currentUser() {
            if (unauthenticated) {
                throw new UnauthorizedException("No hay un usuario autenticado en la petición.");
            }
            return UserEntity.builder().id(USER_ID).username("juli").build();
        }
    }
}
