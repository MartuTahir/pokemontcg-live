package ar.edu.utn.frc.tup.piii.clients.pokemontcg;

import ar.edu.utn.frc.tup.piii.clients.pokemontcg.config.PokemonTcgProperties;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgListResponseDto;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;

/**
 * HTTP client for pokemontcg.io v2.
 *
 * <p>Single responsibility: fetch every card of a set and return the raw DTOs.
 * It does NOT touch the database, does NOT map to {@code CardEntity}, and
 * does NOT decide what is "current" — those concerns belong to the importer
 * (#15).</p>
 *
 * <h3>Behaviour</h3>
 * <ul>
 *   <li>Issues {@code GET /cards?q=set.id:{setId}&page=N&pageSize=P}.</li>
 *   <li>Paginates automatically until {@code page * pageSize >= totalCount}
 *       (or the API stops returning data).</li>
 *   <li>Retries 5xx responses and {@link ResourceAccessException} I/O failures
 *       with exponential backoff. 4xx responses are surfaced immediately —
 *       they signal a client bug, not a transient failure.</li>
 * </ul>
 */
@Component
@Slf4j
public class PokemonTcgClient {

    private final RestClient restClient;
    private final PokemonTcgProperties props;

    public PokemonTcgClient(@Qualifier("pokemonTcgRestClient") RestClient restClient,
                            PokemonTcgProperties props) {
        this.restClient = restClient;
        this.props = props;
    }

    /**
     * Fetches every card in the given set, walking all pages in order.
     *
     * @param setId pokemontcg.io set id (e.g. {@code "xy1"}).
     * @return cards in the order returned by the API, across all pages.
     * @throws PokemonTcgClientException if any page exhausts the retry budget
     *     or returns a non-recoverable HTTP error.
     */
    public List<PokemonTcgCardDto> fetchCardsBySet(String setId) {
        List<PokemonTcgCardDto> all = new ArrayList<>();
        int page = 1;
        while (true) {
            PokemonTcgListResponseDto response = fetchPageWithRetry(setId, page);
            if (response == null || response.data() == null || response.data().isEmpty()) {
                break;
            }
            all.addAll(response.data());
            if (all.size() >= response.totalCount()) {
                break;
            }
            page++;
        }
        log.info("Fetched {} cards from pokemontcg.io set {}", all.size(), setId);
        return all;
    }

    private PokemonTcgListResponseDto fetchPageWithRetry(String setId, int page) {
        int maxAttempts = props.retry().maxAttempts();
        long backoff = props.retry().initialBackoffMs();
        Throwable last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return requestPage(setId, page);
            } catch (HttpServerErrorException | ResourceAccessException ex) {
                last = ex;
                log.warn("pokemontcg.io page {} attempt {}/{} failed: {}",
                        page, attempt, maxAttempts, ex.getMessage());
                if (attempt == maxAttempts) {
                    break;
                }
                sleep(backoff);
                backoff = (long) (backoff * props.retry().multiplier());
            } catch (RestClientResponseException ex) {
                // 4xx — non-retryable; surface immediately.
                throw new PokemonTcgClientException(
                        "pokemontcg.io returned " + ex.getStatusCode()
                                + " for set " + setId + " page " + page, ex);
            }
        }
        throw new PokemonTcgClientException(
                "pokemontcg.io exhausted " + maxAttempts + " retries for set "
                        + setId + " page " + page, last);
    }

    private PokemonTcgListResponseDto requestPage(String setId, int page) {
        return restClient.get()
                .uri(uri -> buildCardsUri(uri, setId, page))
                .retrieve()
                .body(PokemonTcgListResponseDto.class);
    }

    private java.net.URI buildCardsUri(UriBuilder uri, String setId, int page) {
        return uri.path("/cards")
                .queryParam("q", "set.id:" + setId)
                .queryParam("page", page)
                .queryParam("pageSize", props.pageSize())
                .build();
    }

    private static void sleep(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new PokemonTcgClientException("Interrupted while backing off", ex);
        }
    }
}
