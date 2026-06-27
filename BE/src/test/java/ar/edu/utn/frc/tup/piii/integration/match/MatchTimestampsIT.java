package ar.edu.utn.frc.tup.piii.integration.match;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frc.tup.piii.dtos.matches.CreateMatchRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchRequestDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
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
 * Fase 4 QA (#129) — the lifecycle timestamps on {@code MatchEntity}
 * ({@code startedAt}, {@code finishedAt}) must land on the right transitions.
 * Each is tested via the public endpoint that owns the transition.
 *
 * <p>{@code startedAt} was unset before this issue — the column existed and
 * its contract was documented, but no service wrote it. The accompanying
 * one-line fix in {@code MatchServiceImpl#joinMatch} closes that gap; this
 * test pins the behaviour so the regression cannot return silently.</p>
 */
@AutoConfigureMockMvc
class MatchTimestampsIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MatchITSupport support;
    @Autowired private MatchRepository matchRepository;

    @BeforeEach
    void cleanState() {
        support.resetAll();
    }

    @Test
    @DisplayName("startedAt se setea al unirse (WAITING -> SETUP, setup interactivo #349)")
    void startedAt_isSet_onJoin() throws Exception {
        UserEntity p1 = support.registerUser("ash-ts");
        UserEntity p2 = support.registerUser("misty-ts");
        DeckEntity d1 = support.persistValidDeck(p1, "P1 deck");
        DeckEntity d2 = support.persistValidDeck(p2, "P2 deck");

        Long matchId = createMatch(p1, d1.getId());

        // Tras crear, antes del join: WAITING + startedAt null.
        MatchEntity waiting = matchRepository.findById(matchId).orElseThrow();
        assertThat(waiting.getStatus()).isEqualTo(MatchStatus.WAITING);
        assertThat(waiting.getStartedAt()).isNull();

        LocalDateTime beforeJoin = LocalDateTime.now();
        joinMatch(p2, matchId, d2.getId()).andExpect(status().isOk());

        MatchEntity afterJoin = matchRepository.findById(matchId).orElseThrow();
        // #349: el setup ahora es interactivo (coin flip + placement manual), así que
        // tras el join la partida queda en SETUP esperando que los jugadores actúen.
        // startedAt se persiste igual, en la transición WAITING -> SETUP.
        assertThat(afterJoin.getStatus()).isEqualTo(MatchStatus.SETUP);
        assertThat(afterJoin.getStartedAt())
                .as("startedAt debe persistirse al unirse (transición WAITING -> SETUP)")
                .isNotNull()
                .isAfterOrEqualTo(beforeJoin);
    }

    @Test
    @DisplayName("finishedAt se setea cuando la partida transita a FINISHED (surrender)")
    void finishedAt_isSet_onFinishedTransition() throws Exception {
        UserEntity p1 = support.registerUser("brock-ts");
        UserEntity p2 = support.registerUser("erika-ts");
        DeckEntity d1 = support.persistValidDeck(p1, "Brock deck");
        DeckEntity d2 = support.persistValidDeck(p2, "Erika deck");

        Long matchId = createMatch(p1, d1.getId());
        joinMatch(p2, matchId, d2.getId()).andExpect(status().isOk());

        // Antes del surrender: finishedAt null.
        MatchEntity before = matchRepository.findById(matchId).orElseThrow();
        assertThat(before.getFinishedAt()).isNull();

        LocalDateTime beforeSurrender = LocalDateTime.now();
        mockMvc.perform(post("/api/v1/matches/{id}/surrender", matchId)
                        .header(HttpHeaders.AUTHORIZATION, support.bearerFor(p2)))
                .andExpect(status().isOk());

        MatchEntity finished = matchRepository.findById(matchId).orElseThrow();
        assertThat(finished.getStatus()).isEqualTo(MatchStatus.FINISHED);
        assertThat(finished.getFinishedAt())
                .as("finishedAt debe persistirse en la transición * -> FINISHED")
                .isNotNull()
                .isAfterOrEqualTo(beforeSurrender);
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
