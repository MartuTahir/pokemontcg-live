package ar.edu.utn.frc.tup.piii.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frc.tup.piii.auth.CurrentUserProvider;
import ar.edu.utn.frc.tup.piii.auth.UnauthorizedException;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckRule;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckRuleViolation;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckDetailResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckRuleViolationDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckValidationResponseDto;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.modelmapper.ModelMapper;

/**
 * Slice tests for {@link DeckController}. The service is mocked; the
 * {@link CurrentUserProvider} is replaced by a stub bean that returns a fixed
 * user id, so the auth detail (header vs JWT in the future) does not leak
 * into controller assertions.
 */
@WebMvcTest(DeckController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({DeckControllerTest.StubAuthConfig.class, DeckMapper.class,
        ar.edu.utn.frc.tup.piii.configs.GlobalExceptionHandler.class})
class DeckControllerTest {

    private static final Long USER_ID = 42L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private DeckService deckService;

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void resetAuthStub() {
        ((StubCurrentUserProvider) currentUserProvider).reset();
    }

    @Test
    void listDecks_returnsArrayOfSummaries() throws Exception {
        when(deckService.listDecks(USER_ID)).thenReturn(List.of(
                DeckResponseDto.builder().id(1L).name("a").cardCount(60).build(),
                DeckResponseDto.builder().id(2L).name("b").cardCount(60).build()));

        mockMvc.perform(get("/api/v1/decks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].name").value("b"));
    }

    @Test
    void getDeck_returnsDetail_andMapsNotFoundTo404() throws Exception {
        when(deckService.getDeck(eq(5L), eq(USER_ID))).thenReturn(
                DeckDetailResponseDto.builder().id(5L).name("ok").lines(List.of()).build());

        mockMvc.perform(get("/api/v1/decks/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));

        when(deckService.getDeck(eq(999L), eq(USER_ID)))
                .thenThrow(new DeckNotFoundException("Mazo 999 no encontrado"));

        mockMvc.perform(get("/api/v1/decks/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Mazo 999 no encontrado"));
    }

    @Test
    void createDeck_returns201_andUsesCurrentUser() throws Exception {
        when(deckService.createDeck(any(), any(UserEntity.class))).thenAnswer(inv ->
                DeckDetailResponseDto.builder()
                        .id(11L)
                        .name("nuevo")
                        .lines(List.of())
                        .createdAt(LocalDateTime.now())
                        .build());

        String body = """
                {
                  "name": "nuevo",
                  "lines": [{"cardId":"xy1-1","quantity":4}]
                }
                """;

        mockMvc.perform(post("/api/v1/decks")
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(11));

        verify(deckService).createDeck(any(), any(UserEntity.class));
    }

    @Test
    void createDeck_validatorFailure_returns422WithViolations() throws Exception {
        DeckRuleViolation v = new DeckRuleViolation(DeckRule.SIZE_60,
                "El mazo debe tener exactamente 60 cartas (tiene 1).");
        when(deckService.createDeck(any(), any(UserEntity.class)))
                .thenThrow(new DeckInvalidException(List.of(v)));

        String body = """
                {
                  "name": "x",
                  "lines": [{"cardId":"xy1-1","quantity":1}]
                }
                """;

        mockMvc.perform(post("/api/v1/decks")
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.violations[0].rule").value("SIZE_60"))
                .andExpect(jsonPath("$.violations[0].message").value(v.message()));
    }

    @Test
    void createDeck_invalidBody_returns400() throws Exception {
        // name blank + empty lines: both @Valid violations
        String body = """
                {
                  "name": "",
                  "lines": []
                }
                """;

        mockMvc.perform(post("/api/v1/decks")
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updateDeck_happy_returnsUpdatedDetail() throws Exception {
        when(deckService.updateDeck(eq(7L), any(), eq(USER_ID))).thenReturn(
                DeckDetailResponseDto.builder().id(7L).name("renamed").lines(List.of()).build());

        String body = """
                {
                  "name": "renamed",
                  "lines": [{"cardId":"xy1-1","quantity":4}]
                }
                """;

        mockMvc.perform(put("/api/v1/decks/7")
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("renamed"));
    }

    @Test
    void deleteDeck_returns204() throws Exception {
        mockMvc.perform(delete("/api/v1/decks/3"))
                .andExpect(status().isNoContent());

        verify(deckService).deleteDeck(3L, USER_ID);
    }

    @Test
    void validateDeck_happy_returns200WithValidTrue() throws Exception {
        when(deckService.validateExistingDeck(7L, USER_ID))
                .thenReturn(DeckValidationResponseDto.builder()
                        .valid(true)
                        .violations(List.of())
                        .build());

        mockMvc.perform(post("/api/v1/decks/7/validate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.violations.length()").value(0));

        verify(deckService).validateExistingDeck(7L, USER_ID);
    }

    @Test
    void validateDeck_invalidDeck_returns200WithViolations() throws Exception {
        when(deckService.validateExistingDeck(7L, USER_ID))
                .thenReturn(DeckValidationResponseDto.builder()
                        .valid(false)
                        .violations(List.of(DeckRuleViolationDto.builder()
                                .rule(DeckRule.SIZE_60)
                                .message("El mazo debe tener exactamente 60 cartas (tiene 1).")
                                .build()))
                        .build());

        mockMvc.perform(post("/api/v1/decks/7/validate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.violations[0].rule").value("SIZE_60"));
    }

    @Test
    void validateDeck_unknownDeck_returns404() throws Exception {
        when(deckService.validateExistingDeck(999L, USER_ID))
                .thenThrow(new DeckNotFoundException("Mazo 999 no encontrado"));

        mockMvc.perform(post("/api/v1/decks/999/validate"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void missingUserHeader_returns401_viaCurrentUserProvider() throws Exception {
        ((StubCurrentUserProvider) currentUserProvider).simulateUnauthenticated();

        mockMvc.perform(get("/api/v1/decks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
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
        private boolean unauthenticated = false;

        void simulateUnauthenticated() {
            this.unauthenticated = true;
        }

        void reset() {
            this.unauthenticated = false;
        }

        @Override
        public Long currentUserId() {
            if (unauthenticated) {
                throw new UnauthorizedException("Falta el header X-User-Id que identifica al usuario.");
            }
            return USER_ID;
        }

        @Override
        public UserEntity currentUser() {
            if (unauthenticated) {
                throw new UnauthorizedException("Falta el header X-User-Id que identifica al usuario.");
            }
            return UserEntity.builder().id(USER_ID).username("jero").build();
        }
    }
}
