package ar.edu.utn.frc.tup.piii.clients.tcgdex;

import ar.edu.utn.frc.tup.piii.clients.tcgdex.dto.TcgDexAttackDto;
import ar.edu.utn.frc.tup.piii.clients.tcgdex.dto.TcgDexCardDto;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * HTTP client for api.tcgdex.net v2.
 *
 * <p>Only used during card import to fetch Spanish attack names and effect text.
 * Failures are non-fatal: a warning is logged and the card is imported without
 * Spanish attack data.</p>
 */
@Component
@Slf4j
public class TcgDexClient {

    private final RestClient restClient;

    public TcgDexClient(@Qualifier("tcgDexRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Fetches the Spanish attacks for the given card ID (e.g. {@code "xy1-1"}).
     * Returns an empty list on 404 or any network error — callers treat missing
     * Spanish data as non-fatal.
     */
    public List<TcgDexAttackDto> fetchAttacks(String cardId) {
        try {
            TcgDexCardDto dto = restClient.get()
                    .uri("/es/cards/{id}", cardId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) ->
                            log.warn("TCGDex {} for card {}; importing without Spanish attacks",
                                    res.getStatusCode(), cardId))
                    .body(TcgDexCardDto.class);
            if (dto == null || dto.attacks() == null) {
                return List.of();
            }
            return dto.attacks();
        } catch (RestClientException ex) {
            log.warn("TCGDex unreachable for card {}: {}; importing without Spanish attacks",
                    cardId, ex.getMessage());
            return List.of();
        }
    }
}
