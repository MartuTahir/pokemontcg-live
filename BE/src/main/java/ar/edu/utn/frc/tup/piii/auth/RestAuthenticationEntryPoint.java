package ar.edu.utn.frc.tup.piii.auth;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * Sends a JSON {@link ErrorApi} body whenever Spring Security rejects an
 * unauthenticated request. Keeps the 401 response shape aligned with
 * {@code GlobalExceptionHandler} so the FE handles every error the same way.
 *
 * <p>Wired as a {@code @Bean} in {@code SecurityConfig} (not {@code @Component})
 * so {@code @WebMvcTest} slice tests do not need to mock {@link ObjectMapper}.</p>
 */
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErrorApi body = ErrorApi.builder()
                .timestamp(Instant.now().toString())
                .status(HttpStatus.UNAUTHORIZED.value())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .message("Necesitás iniciar sesión para acceder a este recurso.")
                .build();
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
