package ar.edu.utn.frc.tup.piii.integration.match;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frc.tup.piii.dtos.matches.CreateMatchRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchRequestDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Fase 4 QA — happy path and the four documented error paths of the matchmaking
 * surface (#129). Exercises {@code POST /matches}, {@code GET /matches/open}
 * and {@code POST /matches/{id}/join} against the real Postgres + Flyway stack,
 * with a real JWT routed through the production filter for identity.
 */
@AutoConfigureMockMvc
class MatchmakingFlowIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MatchITSupport support;

    @BeforeEach
    void cleanState() {
        support.resetAll();
    }

    @Test
    @DisplayName("Happy path — P1 crea, P2 ve la partida abierta, P2 se une → SETUP")
    void happyPath_createListJoin() throws Exception {
        UserEntity p1 = support.registerUser("ash");
        UserEntity p2 = support.registerUser("misty");
        DeckEntity p1Deck = support.persistValidDeck(p1, "P1 deck");
        DeckEntity p2Deck = support.persistValidDeck(p2, "P2 deck");

        Long matchId = createMatch(p1, p1Deck.getId());

        // P2 ve la partida que abrió P1.
        mockMvc.perform(get("/api/v1/matches/open")
                        .header(HttpHeaders.AUTHORIZATION, support.bearerFor(p2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].matchId").value(matchId))
                .andExpect(jsonPath("$[0].creatorUsername").value("ash"))
                .andExpect(jsonPath("$[0].deckName").value("P1 deck"));

        // P2 se une → transición a SETUP.
        joinMatch(p2, matchId, p2Deck.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchId").value(matchId));

        // El lobby ya no la lista (no está más WAITING).
        mockMvc.perform(get("/api/v1/matches/open")
                        .header(HttpHeaders.AUTHORIZATION, support.bearerFor(p2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("MATCH_NOT_FOUND — unirse a una partida que no existe → 404")
    void join_unknownMatch_returns404() throws Exception {
        UserEntity p2 = support.registerUser("brock");
        DeckEntity p2Deck = support.persistValidDeck(p2, "Brock deck");

        joinMatch(p2, 999_999L, p2Deck.getId())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("MATCH_FULL — un tercer jugador no puede unirse a una partida en SETUP → 409")
    void join_fullMatch_returns409() throws Exception {
        UserEntity p1 = support.registerUser("erika");
        UserEntity p2 = support.registerUser("sabrina");
        UserEntity p3 = support.registerUser("giovanni");
        DeckEntity p1Deck = support.persistValidDeck(p1, "Erika deck");
        DeckEntity p2Deck = support.persistValidDeck(p2, "Sabrina deck");
        DeckEntity p3Deck = support.persistValidDeck(p3, "Giovanni deck");

        Long matchId = createMatch(p1, p1Deck.getId());
        joinMatch(p2, matchId, p2Deck.getId()).andExpect(status().isOk());

        joinMatch(p3, matchId, p3Deck.getId())
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("CannotJoinOwn — el creador no puede unirse a su propia partida → 409")
    void join_ownMatch_returns409() throws Exception {
        UserEntity p1 = support.registerUser("blaine");
        DeckEntity p1Deck = support.persistValidDeck(p1, "Blaine deck");

        Long matchId = createMatch(p1, p1Deck.getId());

        joinMatch(p1, matchId, p1Deck.getId())
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Deck inválido al join — RF-04 falla → 422 con violations")
    void join_invalidDeck_returns422() throws Exception {
        UserEntity p1 = support.registerUser("koga");
        UserEntity p2 = support.registerUser("bruno");
        DeckEntity p1Deck = support.persistValidDeck(p1, "Koga deck");
        DeckEntity p2Bad = support.persistUndersizedDeck(p2, "Bruno bad deck");

        Long matchId = createMatch(p1, p1Deck.getId());

        joinMatch(p2, matchId, p2Bad.getId())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.violations").isArray())
                .andExpect(jsonPath("$.violations.length()").value(
                        org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    @DisplayName("Crear partida con deck inexistente → 404")
    void create_unknownDeck_returns404() throws Exception {
        UserEntity p1 = support.registerUser("agatha");

        mockMvc.perform(post("/api/v1/matches")
                        .header(HttpHeaders.AUTHORIZATION, support.bearerFor(p1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                CreateMatchRequestDto.builder().deckId(999_999L).build())))
                .andExpect(status().isNotFound());
    }

    // ---- helpers -----------------------------------------------------------

    private Long createMatch(UserEntity actor, Long deckId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/matches")
                        .header(HttpHeaders.AUTHORIZATION, support.bearerFor(actor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                CreateMatchRequestDto.builder().deckId(deckId).build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matchId").isNumber())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("matchId").asLong();
    }

    private org.springframework.test.web.servlet.ResultActions joinMatch(
            UserEntity actor, Long matchId, Long deckId) throws Exception {
        return mockMvc.perform(post("/api/v1/matches/{id}/join", matchId)
                .header(HttpHeaders.AUTHORIZATION, support.bearerFor(actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        JoinMatchRequestDto.builder().deckId(deckId).build())));
    }
}
