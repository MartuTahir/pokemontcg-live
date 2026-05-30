package ar.edu.utn.frc.tup.piii.clients.pokemontcg;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.clients.pokemontcg.config.PokemonTcgProperties;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgCardDto;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.web.client.RestClient;

/**
 * Drives {@link PokemonTcgClient} against a WireMock stub of the
 * pokemontcg.io v2 API.
 *
 * <p>The client is rebuilt per test against a {@link PokemonTcgProperties}
 * with {@code initialBackoffMs=0} so retry tests don't slow the suite.</p>
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PokemonTcgClientTest {

    private static final int PAGE_SIZE = 100;
    private static final int MAX_ATTEMPTS = 3;

    private WireMockServer wireMock;

    @BeforeAll
    void startWireMock() {
        wireMock = new WireMockServer(wireMockConfig().dynamicPort());
        wireMock.start();
    }

    @AfterAll
    void stopWireMock() {
        wireMock.stop();
    }

    @BeforeEach
    void resetStubs() {
        wireMock.resetAll();
    }

    @Test
    @DisplayName("single-page response: returns every card without paginating again")
    void fetchesSinglePage() {
        stubPage(1, 50, 50);

        List<PokemonTcgCardDto> cards = newClient().fetchCardsBySet("xy1");

        assertThat(cards).hasSize(50);
        assertThat(cards.get(0).id()).isEqualTo("xy1-1");
        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/cards")));
    }

    @Test
    @DisplayName("multi-page response: aggregates pages in order")
    void aggregatesMultiplePages() {
        stubPage(1, PAGE_SIZE, 146);   // 100 cards, total 146
        stubPage(2, 46, 146);          // 46 cards, last page

        List<PokemonTcgCardDto> cards = newClient().fetchCardsBySet("xy1");

        assertThat(cards).hasSize(146);
        assertThat(cards.get(0).id()).isEqualTo("xy1-1");
        assertThat(cards.get(99).id()).isEqualTo("xy1-100");
        assertThat(cards.get(145).id()).isEqualTo("xy1-146");
        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/cards"))
                .withQueryParam("page", equalTo("1")));
        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/cards"))
                .withQueryParam("page", equalTo("2")));
    }

    @Test
    @DisplayName("query string contains set.id, page, and pageSize")
    void sendsCorrectQueryParams() {
        stubPage(1, 10, 10);

        newClient().fetchCardsBySet("xy1");

        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/cards"))
                .withQueryParam("q", equalTo("set.id:xy1"))
                .withQueryParam("page", equalTo("1"))
                .withQueryParam("pageSize", equalTo(String.valueOf(PAGE_SIZE))));
    }

    @Test
    @DisplayName("retries on 5xx then succeeds")
    void retriesThenSucceeds() {
        // Scenario: first call → 500, second call → 200.
        wireMock.stubFor(get(urlPathEqualTo("/cards"))
                .inScenario("retry")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("recovered"));
        wireMock.stubFor(get(urlPathEqualTo("/cards"))
                .inScenario("retry")
                .whenScenarioStateIs("recovered")
                .willReturn(jsonPage(1, 5, 5)));

        List<PokemonTcgCardDto> cards = newClient().fetchCardsBySet("xy1");

        assertThat(cards).hasSize(5);
        wireMock.verify(2, getRequestedFor(urlPathEqualTo("/cards")));
    }

    @Test
    @DisplayName("exhausts retries: throws PokemonTcgClientException")
    void exhaustsRetries() {
        wireMock.stubFor(get(urlPathEqualTo("/cards"))
                .willReturn(aResponse().withStatus(503)));

        PokemonTcgClient client = newClient();

        assertThatThrownBy(() -> client.fetchCardsBySet("xy1"))
                .isInstanceOf(PokemonTcgClientException.class)
                .hasMessageContaining("exhausted")
                .hasMessageContaining("xy1");
        wireMock.verify(MAX_ATTEMPTS, getRequestedFor(urlPathEqualTo("/cards")));
    }

    @Test
    @DisplayName("4xx errors are surfaced immediately without retry")
    void doesNotRetryOn4xx() {
        wireMock.stubFor(get(urlPathEqualTo("/cards"))
                .willReturn(aResponse().withStatus(400)));

        PokemonTcgClient client = newClient();

        assertThatThrownBy(() -> client.fetchCardsBySet("xy1"))
                .isInstanceOf(PokemonTcgClientException.class)
                .hasMessageContaining("400");
        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/cards")));
    }

    // --- helpers ------------------------------------------------------------

    private PokemonTcgClient newClient() {
        PokemonTcgProperties props = new PokemonTcgProperties(
                wireMock.baseUrl(),
                PAGE_SIZE,
                2000,
                2000,
                new PokemonTcgProperties.Retry(MAX_ATTEMPTS, 0L, 1.0));
        RestClient restClient = RestClient.builder().baseUrl(props.baseUrl()).build();
        return new PokemonTcgClient(restClient, props);
    }

    private void stubPage(int page, int count, int totalCount) {
        wireMock.stubFor(get(urlPathEqualTo("/cards"))
                .withQueryParam("page", equalTo(String.valueOf(page)))
                .willReturn(jsonPage(page, count, totalCount)));
    }

    private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder
            jsonPage(int page, int count, int totalCount) {
        int startIndex = (page - 1) * PAGE_SIZE + 1;
        String dataArray = IntStream.range(0, count)
                .mapToObj(i -> "{\"id\":\"xy1-" + (startIndex + i) + "\"}")
                .collect(Collectors.joining(","));
        String body = String.format(
                "{\"data\":[%s],\"page\":%d,\"pageSize\":%d,\"count\":%d,\"totalCount\":%d}",
                dataArray, page, PAGE_SIZE, count, totalCount);
        return aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody(body);
    }
}
