package ar.edu.utn.frc.tup.piii.auth;

import io.jsonwebtoken.JwtException;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

/**
 * Authenticates STOMP {@code CONNECT} frames by reading the bearer JWT the
 * client sends in the {@code Authorization} native header and binding the
 * resolved user id as the session's {@link Principal} (#215).
 *
 * <p>The JWT never travels with the HTTP handshake of {@code /ws} — it lives
 * inside the first STOMP frame that crosses the socket. We therefore validate
 * only the {@code CONNECT} command and let every later frame inherit the
 * {@link Principal} Spring already bound to the session: {@code @MessageMapping}
 * methods see the authenticated user id via the {@code principal.name}, and
 * {@code SimpMessagingTemplate.convertAndSendToUser(userId, ...)} routes
 * per-user destinations to the right socket.</p>
 *
 * <p>Missing or invalid tokens raise an exception from {@code preSend(...)},
 * which Spring translates into an {@code ERROR} frame and closes the
 * connection — the same fail-fast contract the REST API gets through
 * {@code RestAuthenticationEntryPoint}.</p>
 */
@RequiredArgsConstructor
public class JwtChannelInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        // getAccessor (NOT wrap) returns the mutable accessor backing the
        // incoming message — mutating it updates the headers Spring carries
        // forward. wrap(...) creates a read-only copy whose setUser() is lost.
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || !StompCommand.CONNECT.equals(accessor.getCommand())) {
            return message;
        }

        String token = extractBearer(accessor);
        if (token == null) {
            throw new WebSocketAuthenticationException(
                    "Falta el header Authorization Bearer en el CONNECT del WebSocket.");
        }
        if (!jwtService.isValid(token)) {
            throw new WebSocketAuthenticationException(
                    "El token JWT del CONNECT no es válido o está expirado.");
        }

        Long userId = jwtService.extractUserId(token);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                userId, null, List.of());
        accessor.setUser(auth);
        return message;
    }

    private String extractBearer(StompHeaderAccessor accessor) {
        List<String> headers = accessor.getNativeHeader("Authorization");
        if (headers == null || headers.isEmpty()) {
            return null;
        }
        String raw = headers.get(0);
        if (raw == null || !raw.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = raw.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }

    /**
     * Marker exception so the WS auth failure surfaces as a STOMP {@code ERROR}
     * frame to the client. Wraps {@link JwtException} semantics without
     * forcing callers to depend on jjwt types.
     */
    public static class WebSocketAuthenticationException extends RuntimeException {
        public WebSocketAuthenticationException(String message) {
            super(message);
        }
    }
}
