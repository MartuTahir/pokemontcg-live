package ar.edu.utn.frc.tup.piii.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Drives {@link JwtAuthenticationFilter}: a valid Bearer populates the
 * {@code SecurityContext}; any other input (missing, malformed, expired) leaves
 * the context empty so the authorization stage can produce the 401 itself.
 *
 * <p>Clears the static {@code SecurityContextHolder} after every test to
 * isolate cases from each other.</p>
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private FilterChain chain;

    private JwtAuthenticationFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(jwtService);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Sin Authorization: chain sigue, SecurityContext queda vacío")
    void noHeader_chainContinuesWithEmptyContext() throws ServletException, IOException {
        filter.doFilter(request, response, chain);

        verify(chain, times(1)).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("Header presente pero sin 'Bearer ': se ignora, no rompe la cadena")
    void wrongScheme_isIgnored() throws ServletException, IOException {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Basic dXNlcjpwYXNz");

        filter.doFilter(request, response, chain);

        verify(chain, times(1)).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("Bearer válido: SecurityContext queda autenticado con principal = userId")
    void validBearer_populatesSecurityContext() throws ServletException, IOException {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer good.token.here");
        when(jwtService.isValid("good.token.here")).thenReturn(true);
        when(jwtService.extractUserId("good.token.here")).thenReturn(42L);

        filter.doFilter(request, response, chain);

        verify(chain, times(1)).doFilter(request, response);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getPrincipal()).isEqualTo(42L);
        assertThat(auth.isAuthenticated()).isTrue();
    }

    @Test
    @DisplayName("Bearer inválido (firma/expirado): chain sigue, SecurityContext vacío")
    void invalidBearer_doesNotPopulateContext() throws ServletException, IOException {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer bad.token");
        when(jwtService.isValid("bad.token")).thenReturn(false);

        filter.doFilter(request, response, chain);

        verify(chain, times(1)).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
