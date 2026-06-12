package ar.edu.utn.frc.tup.piii.clients.pokemontcg.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalised configuration for the pokemontcg.io HTTP client (#14).
 *
 * <p>Bound from the {@code pokemontcg.*} block in {@code application.yml}.
 * Tests override the same keys to point at a WireMock server and to drop the
 * backoff delays to zero so retries don't slow the suite.</p>
 *
 * @param baseUrl          root URL of the pokemontcg.io API (no trailing slash).
 * @param pageSize         request page size (max 250 per the API contract).
 * @param connectTimeoutMs TCP connect timeout.
 * @param readTimeoutMs    socket read timeout per request.
 * @param retry            retry policy applied on 5xx / I/O errors.
 */
@ConfigurationProperties(prefix = "pokemontcg")
public record PokemonTcgProperties(
        String baseUrl,
        int pageSize,
        int connectTimeoutMs,
        int readTimeoutMs,
        Retry retry) {

    /**
     * Exponential-backoff retry policy.
     *
     * @param maxAttempts       total attempts including the first call.
     * @param initialBackoffMs  delay before the second attempt.
     * @param multiplier        multiplier applied to the previous delay.
     */
    public record Retry(int maxAttempts, long initialBackoffMs, double multiplier) {
    }
}
