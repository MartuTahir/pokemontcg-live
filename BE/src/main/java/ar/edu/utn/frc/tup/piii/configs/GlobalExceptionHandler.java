package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.clients.pokemontcg.PokemonTcgClientException;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Global mapping of cross-cutting exceptions to HTTP responses.
 *
 * <p>Today the only entry translates {@link PokemonTcgClientException} (raised
 * by the importer when pokemontcg.io is unreachable or exhausts retries) to
 * {@link HttpStatus#BAD_GATEWAY}, so the admin sees a clear upstream error
 * instead of a generic 500.</p>
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(PokemonTcgClientException.class)
    public ResponseEntity<ErrorApi> handlePokemonTcgUpstreamFailure(
            PokemonTcgClientException ex) {
        log.error("pokemontcg.io upstream failure: {}", ex.getMessage(), ex);
        ErrorApi body = ErrorApi.builder()
                .timestamp(Instant.now().toString())
                .status(HttpStatus.BAD_GATEWAY.value())
                .error(HttpStatus.BAD_GATEWAY.getReasonPhrase())
                .message("pokemontcg.io unavailable: " + ex.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
    }
}
