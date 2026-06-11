package ar.edu.utn.frc.tup.piii.integration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end test for the importer (#15):
 *
 * <ul>
 *   <li>Real PostgreSQL container (inherited from {@link AbstractIntegrationTest})</li>
 *   <li>Real Flyway-applied schema</li>
 *   <li>WireMock standing in for {@code pokemontcg.io} with 146 synthetic cards</li>
 *   <li>Hits the controller through MockMvc</li>
 * </ul>
 *
 * <p>Asserts the DoD of issue #15: the same import endpoint hit twice does NOT
 * duplicate rows ({@code SELECT count(*) FROM cards} stays at 146).</p>
 */
@AutoConfigureMockMvc(addFilters = false)
class CardImportIT extends AbstractIntegrationTest {

    private static final int CARDS_IN_FIXTURE = 146;
    private static final WireMockServer WIRE_MOCK;

    static {
        WIRE_MOCK = new WireMockServer(wireMockConfig().dynamicPort());
        WIRE_MOCK.start();
    }

    @DynamicPropertySource
    static void overridePokemonTcgConfig(DynamicPropertyRegistry registry) {
        registry.add("pokemontcg.base-url", WIRE_MOCK::baseUrl);
        // Drop retry backoff so failure-path tests don't slow the suite.
        registry.add("pokemontcg.retry.initial-backoff-ms", () -> "0");
    }

    @AfterAll
    static void stopWireMock() {
        WIRE_MOCK.stop();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void cleanState() {
        // Order matters: deck_cards has a FK to cards.
        jdbcTemplate.update("DELETE FROM deck_cards");
        jdbcTemplate.update("DELETE FROM cards");
        WIRE_MOCK.resetAll();
    }

    @Test
    @DisplayName("DoD: importing twice leaves COUNT(*) = 146 in cards")
    void importEndpointIsIdempotent() throws Exception {
        WIRE_MOCK.stubFor(get(urlPathEqualTo("/cards"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(syntheticPage(CARDS_IN_FIXTURE))));

        // First run: every card is new.
        MvcResult first = mockMvc.perform(post("/api/v1/admin/cards/import")
                        .param("set", "xy1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(CARDS_IN_FIXTURE))
                .andExpect(jsonPath("$.skipped").value(0))
                .andExpect(jsonPath("$.durationMs").isNumber())
                .andReturn();
        assertThat(countCards()).isEqualTo(CARDS_IN_FIXTURE);
        assertThat(first.getResponse().getContentAsString()).contains("imported");

        // Second run: every card already exists; counters flip, table stays the same.
        mockMvc.perform(post("/api/v1/admin/cards/import").param("set", "xy1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(0))
                .andExpect(jsonPath("$.skipped").value(CARDS_IN_FIXTURE));
        assertThat(countCards()).isEqualTo(CARDS_IN_FIXTURE);
    }

    @Test
    @DisplayName("Upstream pokemontcg.io failure surfaces as 502 Bad Gateway")
    void upstreamFailureMapsToBadGateway() throws Exception {
        WIRE_MOCK.stubFor(get(urlPathEqualTo("/cards"))
                .willReturn(aResponse().withStatus(503)));

        mockMvc.perform(post("/api/v1/admin/cards/import").param("set", "xy1"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.error").value("Bad Gateway"));
        assertThat(countCards()).isZero();
    }

    private long countCards() {
        Long count = jdbcTemplate.queryForObject("SELECT count(*) FROM cards", Long.class);
        return count == null ? 0L : count;
    }

    /**
     * Returns a JSON page payload matching {@code PokemonTcgListResponseDto}
     * with {@code count} synthetic Basic Pokémon — enough fields for the
     * mapper to produce a valid {@code CardEntity}.
     */
    private static String syntheticPage(int count) {
        String data = IntStream.rangeClosed(1, count)
                .mapToObj(i -> String.format(
                        "{\"id\":\"xy1-%d\",\"name\":\"Card %d\","
                                + "\"supertype\":\"Pok\\u00e9mon\","
                                + "\"subtypes\":[\"Basic\"],"
                                + "\"set\":{\"id\":\"xy1\"},\"number\":\"%d\"}",
                        i, i, i))
                .collect(Collectors.joining(","));
        return String.format(
                "{\"data\":[%s],\"page\":1,\"pageSize\":250,\"count\":%d,\"totalCount\":%d}",
                data, count, count);
    }
}
