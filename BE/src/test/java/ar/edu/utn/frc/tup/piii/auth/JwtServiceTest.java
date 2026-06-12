package ar.edu.utn.frc.tup.piii.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit tests for {@link JwtService}: a round-trip on the happy path plus the
 * three failure modes the filter relies on to reject a request (expired token,
 * altered signature, malformed payload).
 */
class JwtServiceTest {

    private static final String SECRET = "test-secret-32-chars-or-more-rotate-me-please";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", SECRET);
        ReflectionTestUtils.setField(jwtService, "expirationMinutes", 60L);
        jwtService.init();
    }

    @Test
    @DisplayName("init() rechaza un secreto de menos de 32 bytes")
    void init_rejectsShortSecret() {
        JwtService weak = new JwtService();
        ReflectionTestUtils.setField(weak, "secret", "too-short");
        ReflectionTestUtils.setField(weak, "expirationMinutes", 60L);

        assertThatThrownBy(weak::init)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    @Test
    @DisplayName("Round-trip: el sub del token generado se recupera intacto")
    void generateAndExtract_roundTrips() {
        String token = jwtService.generateToken(42L);

        assertThat(jwtService.isValid(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
    }

    @Test
    @DisplayName("Token expirado: isValid → false, extractUserId tira ExpiredJwtException")
    void expiredToken_isInvalid() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        long pastMs = System.currentTimeMillis() - Duration.ofMinutes(10).toMillis();
        String expired = Jwts.builder()
                .subject("7")
                .issuedAt(new Date(pastMs - 1000))
                .expiration(new Date(pastMs))
                .signWith(key, Jwts.SIG.HS256)
                .compact();

        assertThat(jwtService.isValid(expired)).isFalse();
        assertThatThrownBy(() -> jwtService.extractUserId(expired))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("Firma alterada: isValid → false")
    void tamperedSignature_isInvalid() {
        String token = jwtService.generateToken(7L);
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertThat(jwtService.isValid(tampered)).isFalse();
        assertThatThrownBy(() -> jwtService.extractUserId(tampered))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Token malformed: isValid → false sin tirar")
    void malformedToken_isInvalid() {
        assertThat(jwtService.isValid("definitely.not.a.jwt")).isFalse();
        assertThat(jwtService.isValid("")).isFalse();
    }
}
