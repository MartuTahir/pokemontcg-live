package ar.edu.utn.frc.tup.piii.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Reads the {@code Authorization: Bearer ...} header on every request and, if
 * the token is valid, populates the {@link SecurityContextHolder} with an
 * authenticated principal whose name is the user id ({@code sub} claim).
 *
 * <p>This filter never rejects a request: requests without a token, or with a
 * bad/expired token, simply leave the context empty and the chain keeps going.
 * Spring Security's authorization stage then issues the 401 through the
 * configured {@code AuthenticationEntryPoint}. Centralising the 401 there keeps
 * a single JSON shape for unauthenticated responses across the API.</p>
 *
 * <p>Wired as a {@code @Bean} in {@code SecurityConfig} (not {@code @Component})
 * so {@code @WebMvcTest} slice tests do not need to mock {@link JwtService}.</p>
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String token = extractBearer(request);
        if (token != null && jwtService.isValid(token)) {
            Long userId = jwtService.extractUserId(token);
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    userId, null, List.of());
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        chain.doFilter(request, response);
    }

    private String extractBearer(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = header.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }
}
