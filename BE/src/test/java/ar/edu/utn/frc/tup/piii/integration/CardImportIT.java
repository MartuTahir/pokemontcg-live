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

    /**
     * S6 / T9: the 9 XY1 ability-bearing cards must have {@code abilities_json} populated
     * (non-null) and an {@code abilityType} field that matches the spec classification table.
     *
     * <p>This test imports a fixture page containing only the 9 ability cards (plus 1 plain
     * card as a control). After the import the JDBC layer reads {@code abilities_json} directly
     * so the assertion is independent of {@code CardRegistry} deserialization (that path is
     * covered by the unit tests in T6).</p>
     */
    @Test
    @DisplayName("S6: 10 ability-bearing XY1 cards have non-null abilities_json after import")
    void abilityBearingCardsHaveAbilitiesJsonAfterImport() throws Exception {
        WIRE_MOCK.stubFor(get(urlPathEqualTo("/cards"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(abilityCardsPage())));

        mockMvc.perform(post("/api/v1/admin/cards/import").param("set", "xy1"))
                .andExpect(status().isOk());

        // All 9 ability cards must have a populated abilities_json column.
        assertAbilitiesJsonNotNull("xy1-14");  // Spiky Shield (PASSIVE)
        assertAbilitiesJsonNotNull("xy1-26");  // Mystical Fire (ACTIVATED)
        assertAbilitiesJsonNotNull("xy1-41");  // Water Shuriken (ACTIVATED)
        assertAbilitiesJsonNotNull("xy1-44");  // Destiny Burst (PASSIVE)
        assertAbilitiesJsonNotNull("xy1-55");  // Forest's Curse (PASSIVE)
        assertAbilitiesJsonNotNull("xy1-74");  // Upside-Down Evolution (ACTIVATED)
        assertAbilitiesJsonNotNull("xy1-85");  // Stance Change (ACTIVATED)
        assertAbilitiesJsonNotNull("xy1-86");  // Stance Change (ACTIVATED)
        assertAbilitiesJsonNotNull("xy1-95");  // Sweet Veil (PASSIVE)
        assertAbilitiesJsonNotNull("xy1-114"); // Fur Coat (PASSIVE)
        assertAbilitiesJsonNotNull("xy1-93");  // Fairy Transfer (ACTIVATED, #545)
        assertAbilitiesJsonNotNull("xy1-103"); // Drive Off (ACTIVATED, #545)

        // Control: a plain Pokémon (no abilities) must stay NULL.
        String plainJson = jdbcTemplate.queryForObject(
                "SELECT abilities_json FROM cards WHERE id = 'xy1-1'", String.class);
        assertThat(plainJson).isNull();

        // Spot-check: xy1-26 Mystical Fire must be classified ACTIVATED.
        String delphoxJson = jdbcTemplate.queryForObject(
                "SELECT abilities_json FROM cards WHERE id = 'xy1-26'", String.class);
        assertThat(delphoxJson).contains("\"abilityType\":\"ACTIVATED\"");
        assertThat(delphoxJson).contains("\"name\":\"Mystical Fire\"");

        // Spot-check: xy1-114 Fur Coat must be classified PASSIVE.
        String bearticJson = jdbcTemplate.queryForObject(
                "SELECT abilities_json FROM cards WHERE id = 'xy1-114'", String.class);
        assertThat(bearticJson).contains("\"abilityType\":\"PASSIVE\"");
    }

    private void assertAbilitiesJsonNotNull(String cardId) {
        String json = jdbcTemplate.queryForObject(
                "SELECT abilities_json FROM cards WHERE id = ?", String.class, cardId);
        assertThat(json).as("abilities_json for %s", cardId).isNotNull().isNotBlank();
    }

    private long countCards() {
        Long count = jdbcTemplate.queryForObject("SELECT count(*) FROM cards", Long.class);
        return count == null ? 0L : count;
    }

    /**
     * Returns a JSON page payload with the 10 ability-bearing XY1 cards plus 1 plain card
     * (xy1-1) as a control. Each ability card carries a single {@code abilities[]} entry
     * whose name and cardId match the {@code ABILITY_TYPE_CLASSIFICATION_TABLE}.
     */
    private static String abilityCardsPage() {
        String[] abilityCards = {
            "{\"id\":\"xy1-14\",\"name\":\"Chesnaught\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Stage 2\"],\"set\":{\"id\":\"xy1\"},\"number\":\"14\","
                + "\"abilities\":[{\"name\":\"Spiky Shield\",\"text\":\"Reduces damage.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-26\",\"name\":\"Delphox\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Stage 2\"],\"set\":{\"id\":\"xy1\"},\"number\":\"26\","
                + "\"abilities\":[{\"name\":\"Mystical Fire\",\"text\":\"Discard a [R] Energy.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-41\",\"name\":\"Greninja\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Stage 2\"],\"set\":{\"id\":\"xy1\"},\"number\":\"41\","
                + "\"abilities\":[{\"name\":\"Water Shuriken\",\"text\":\"Deal 30 damage.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-44\",\"name\":\"Trevenant\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Stage 1\"],\"set\":{\"id\":\"xy1\"},\"number\":\"44\","
                + "\"abilities\":[{\"name\":\"Destiny Burst\",\"text\":\"Discard opponent energy.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-55\",\"name\":\"Phantump\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Basic\"],\"set\":{\"id\":\"xy1\"},\"number\":\"55\","
                + "\"abilities\":[{\"name\":\"Forest's Curse\",\"text\":\"Grass weakness.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-74\",\"name\":\"Wobbuffet\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Basic\"],\"set\":{\"id\":\"xy1\"},\"number\":\"74\","
                + "\"abilities\":[{\"name\":\"Upside-Down Evolution\",\"text\":\"Use on bench.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-85\",\"name\":\"Aegislash\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Stage 2\"],\"set\":{\"id\":\"xy1\"},\"number\":\"85\","
                + "\"abilities\":[{\"name\":\"Stance Change\",\"text\":\"Switch forms.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-86\",\"name\":\"Aegislash-EX\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Basic\",\"EX\"],\"set\":{\"id\":\"xy1\"},\"number\":\"86\","
                + "\"abilities\":[{\"name\":\"Stance Change\",\"text\":\"Switch forms.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-93\",\"name\":\"Aromatisse\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Stage 1\"],\"set\":{\"id\":\"xy1\"},\"number\":\"93\","
                + "\"abilities\":[{\"name\":\"Fairy Transfer\",\"text\":\"Move Fairy Energy.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-103\",\"name\":\"Noivern\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Stage 1\"],\"set\":{\"id\":\"xy1\"},\"number\":\"103\","
                + "\"abilities\":[{\"name\":\"Drive Off\",\"text\":\"Force opponent switch.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-95\",\"name\":\"Sylveon\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Stage 1\"],\"set\":{\"id\":\"xy1\"},\"number\":\"95\","
                + "\"abilities\":[{\"name\":\"Sweet Veil\",\"text\":\"Prevents sleep.\",\"type\":\"Ability\"}]}",
            "{\"id\":\"xy1-114\",\"name\":\"Beartic\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Stage 1\"],\"set\":{\"id\":\"xy1\"},\"number\":\"114\","
                + "\"abilities\":[{\"name\":\"Fur Coat\",\"text\":\"Reduces damage.\",\"type\":\"Ability\"}]}"
        };
        // Control card with no abilities.
        String plainCard = "{\"id\":\"xy1-1\",\"name\":\"Bulbasaur\",\"supertype\":\"Pok\\u00e9mon\","
                + "\"subtypes\":[\"Basic\"],\"set\":{\"id\":\"xy1\"},\"number\":\"1\"}";

        String all = plainCard + "," + String.join(",", abilityCards);
        int total = 13;
        return String.format(
                "{\"data\":[%s],\"page\":1,\"pageSize\":250,\"count\":%d,\"totalCount\":%d}",
                all, total, total);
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
