package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.auth.UnauthorizedException;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.PokemonTcgClientException;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Global mapping of cross-cutting exceptions to HTTP responses. Domain-specific
 * exceptions (e.g. deck CRUD) live in their own advice next to the feature so
 * unrelated controller slice tests do not pay for their dependencies.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(PokemonTcgClientException.class)
    public ResponseEntity<ErrorApi> handlePokemonTcgUpstreamFailure(
            PokemonTcgClientException ex) {
        log.error("pokemontcg.io upstream failure: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(errorApi(
                HttpStatus.BAD_GATEWAY,
                "pokemontcg.io unavailable: " + ex.getMessage()));
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorApi> handleUnauthorized(UnauthorizedException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorApi(
                HttpStatus.UNAUTHORIZED, ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorApi> handleBeanValidation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.toList());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorApi(
                HttpStatus.BAD_REQUEST,
                "Datos inválidos en la request: " + String.join("; ", details)));
    }

    static ErrorApi errorApi(HttpStatus status, String message) {
        return ErrorApi.builder()
                .timestamp(Instant.now().toString())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .build();
    }
}
