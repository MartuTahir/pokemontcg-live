package ar.edu.utn.frc.tup.piii.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Signs and validates HS256 JWTs (#138).
 *
 * <p>The token carries the user id as the {@code sub} claim — the only thing
 * downstream filters and providers need to identify the caller. Algorithm,
 * secret and expiration are pinned here so the rest of the codebase never
 * touches jjwt directly: when we rotate the algorithm, only this class
 * changes.</p>
 *
 * <p>HS256 requires a 256-bit (32-byte) key minimum. {@link #init()} validates
 * the configured secret at startup so an under-sized key crashes the app
 * immediately instead of failing on the first signed token.</p>
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;

    @Value("${security.jwt.secret}")
    private String secret;

    @Value("${security.jwt.expiration-minutes}")
    private long expirationMinutes;

    private SecretKey key;
    private Duration expiration;

    @PostConstruct
    void init() {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "security.jwt.secret debe tener al menos " + MIN_SECRET_BYTES
                            + " bytes (HS256). Actual: " + bytes.length + ".");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expiration = Duration.ofMinutes(expirationMinutes);
    }

    /**
     * Issues a signed token whose {@code sub} claim is the given user id.
     *
     * @param userId the database id of the authenticated user
     * @return a compact serialized JWT, ready to be sent in {@code Authorization: Bearer}
     */
    public String generateToken(Long userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiration)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Extracts the {@code sub} claim and parses it back to the user id.
     *
     * @param token the compact serialized JWT
     * @return the user id encoded in {@code sub}
     * @throws JwtException when the signature is invalid, the token expired, or
     *         the claims are malformed — callers translate it to 401
     */
    public Long extractUserId(String token) {
        Claims claims = parseClaims(token);
        return Long.valueOf(claims.getSubject());
    }

    /**
     * @return {@code true} when {@code token} is well-formed, has a valid
     *         signature, and is not expired; {@code false} otherwise
     */
    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
